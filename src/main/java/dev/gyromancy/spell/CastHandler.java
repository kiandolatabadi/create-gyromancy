package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.item.CarouselItem;
import dev.gyromancy.net.Payloads.Circle;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.net.Payloads.Ink;
import dev.gyromancy.net.Payloads.Spin;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.world.Breath;
import dev.gyromancy.world.Current;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server side of casting, with a wand or a spell wheel. */
public final class CastHandler {
    private static final int BETWEEN_SPELLS = 4;
    private static final int RECHARGE = 20;
    private static final float BALANCED = 0.85F, STAR = 0.2F;
    /** What a perfect circle adds. */
    public static final float PERFECT = 0.15F;

    // ------------------------------------------------------------------ messages from the client

    public static void onCircle(Circle payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player)
            cast(player, payload.sunwise(), Mth.clamp(payload.round(), 0, 1));
    }

    public static void onInk(Ink payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !payload.glyph().sleeps() && Knowledge.unlocked(player, payload.glyph()))
            player.setData(Gyromancy.KNOWLEDGE, Knowledge.of(player).ink(payload.glyph()));
    }

    public static void onSpin(Spin payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof CarouselItem) {
            CarouselItem.turn(player.getMainHandItem(), payload.forward());
            play(player, net.minecraft.sounds.SoundEvents.CROSSBOW_LOADING_END.value(), 1.6F);
        }
    }

    public static void onBreathe(dev.gyromancy.net.Payloads.Breathe payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof SpectralDragon dragon)
            dragon.breathe(player);
    }

    /** Lets a spell go that something other than a wand has paid for: gear, spirits, rituals and ships. */
    public static void release(Source src, List<Glyph> ring, Spell spell, Vec3 at, float circle) {
        if (spell.isLegendary()) {
            src.show(FxKind.FAIL, at, src.dir(), circle, 0x8A8494, Ring.Problem.STRAIN.ordinal(), 26, ring);
            return;
        }
        List<Glyph> effects = spell.allEffects();
        src.show(FxKind.CAST, at, src.dir(), circle, Strike.color(effects), Strike.second(effects), 14, ring.subList(spell.from(), Math.min(ring.size(), spell.to())));
        src.level().playSound(null, at.x, at.y, at.z, src.sunwise() ? Gyromancy.CAST_SOUND.get() : Gyromancy.CAST_WIDDERSHINS_SOUND.get(), SoundSource.PLAYERS, 0.35F, 1.2F);
        Later.safely(() -> Spells.fire(src, spell));
    }

    /** Spells that start from Self: a helm gives those to everyone aboard. */
    public static boolean isForCaster(Spell spell) {
        return spell.first().target() == Glyph.SELF;
    }

    // ------------------------------------------------------------------ spell wheels

    /** A wheel casts through an invisible hand that stands in front of its reader. */
    public static void wheelCasts(ServerPlayer hand, List<Glyph> ring, boolean sunwise, Spell spell) {
        // Legends only listen to a hand.
        if (spell.isLegendary()) {
            wheelFails(hand, ring, sunwise, new Reading(List.of(), Ring.Problem.STRAIN, spell.from(), List.of()));
            return;
        }
        Source src = Source.fromWand(hand, sunwise);
        List<Glyph> effects = spell.allEffects();
        src.show(FxKind.CAST, src.pos().add(src.dir().scale(0.15)), src.dir(), 0.55F, Strike.color(effects), Strike.second(effects), 14,
                ring.subList(spell.from(), Math.min(ring.size(), spell.to())));
        hand.serverLevel().playSound(null, hand.getX(), hand.getEyeY(), hand.getZ(),
                sunwise ? Gyromancy.CAST_SOUND.get() : Gyromancy.CAST_WIDDERSHINS_SOUND.get(), SoundSource.BLOCKS, 0.3F, 1.1F);
        Later.safely(() -> Spells.fire(src, spell));
    }

    public static void wheelFails(ServerPlayer hand, List<Glyph> ring, boolean sunwise, Reading reading) {
        Source src = Source.fromWand(hand, sunwise);
        src.show(FxKind.FAIL, src.pos().add(src.dir().scale(0.15)), src.dir(), 0.55F, sunwise ? 0xFFB347 : 0x7FB8FF, look(reading), 26, ring);
        hand.serverLevel().playSound(null, hand.getX(), hand.getEyeY(), hand.getZ(), Gyromancy.FIZZLE_SOUND.get(), SoundSource.BLOCKS, 0.3F, 1);
    }

    /** Every glyph multiplies: a plain spell costs 10. */
    public static int cost(Spell spell) {
        return Math.max(1, Math.round(Glyph.BASE_PRICE * spell.price()));
    }

    /** The same through a Balance gear, which saves a little with every circle. */
    public static int cost(Spell spell, Gear gear) {
        return Math.max(1, Math.round(Glyph.BASE_PRICE * spell.price() * (gear == Gear.TURNING ? BALANCED : 1)));
    }

    // ------------------------------------------------------------------ casting

    /** Room on each ring. */
    public static int slots(ItemStack wand) {
        return WandItem.parts(wand).jewel().slots;
    }

    public static boolean cast(ServerPlayer player, boolean sunwise) {
        return cast(player, sunwise, 0);
    }

    /** Returns true when a spell left the wand. The rounder the circle, the stronger the spell, and a clumsy one loses nothing. */
    public static boolean cast(ServerPlayer player, boolean sunwise, float round) {
        ItemStack wand = heldWand(player);
        if (wand.isEmpty() || player.isSpectator() || player.getCooldowns().isOnCooldown(wand.getItem()))
            return false;
        List<Glyph> ring = WandItem.rings(wand).get(sunwise);
        Reading reading = Ring.read(ring);
        if (!reading.works()) {
            player.getCooldowns().addCooldown(wand.getItem(), BETWEEN_SPELLS);
            return fizzle(player, sunwise, ring, reading.problem() == Ring.Problem.NO_LEGEND ? nearly(player, reading) : reading.clue(), look(reading));
        }
        Gear gear = WandItem.parts(wand).gear();
        int casts = gear == Gear.TWIN ? 2 : 1, next = WandItem.next(wand, sunwise) % reading.turns().size();
        boolean fired = false;
        for (int i = 0; i < casts; i++) {
            Spell spell = reading.turns().get(next);
            Source src = Source.fromWand(player, sunwise).times(1 + PERFECT * round);
            if (!Spells.hasAim(src, spell)) {
                if (!fired)
                    fizzle(player, sunwise, ring, Component.translatable("gyromancy.clue.nobody"), Ring.Problem.NOTHING.ordinal());
                break;
            }
            Component why = refusal(player, spell);
            if (why != null) {
                if (!fired)
                    fizzle(player, sunwise, ring, why, Ring.Problem.STRAIN.ordinal());
                break;
            }
            int cost = priced(player, spell, gear, src);
            if (!player.hasInfiniteMaterials()) {
                if (WandItem.charge(wand) < cost) {
                    if (!fired)
                        fizzle(player, sunwise, ring, Component.translatable("gyromancy.clue.charge", cost), Ring.Problem.STRAIN.ordinal());
                    break;
                }
                WandItem.setCharge(wand, WandItem.charge(wand) - cost);
            }
            fired = true;
            List<Glyph> glyphs = ring.subList(spell.from(), Math.min(ring.size(), spell.to()));
            List<Glyph> effects = spell.allEffects();
            src.show(FxKind.CAST, src.tip().add(src.dir().scale(0.75)), src.dir(), 0.46F, Strike.color(effects), Strike.second(effects), 11, glyphs);
            Later.safely(() -> Spells.fire(src, spell));
            discover(player, spell);
            if (round > 0.8F)
                player.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.2F + round * 0.6F);
            next++;
            if (next >= reading.turns().size()) {
                next = 0;
                player.getCooldowns().addCooldown(wand.getItem(), gear == Gear.STEADY ? BETWEEN_SPELLS : RECHARGE);
                break;
            }
            player.getCooldowns().addCooldown(wand.getItem(), BETWEEN_SPELLS);
        }
        WandItem.setNext(wand, sunwise, next);
        if (fired)
            play(player, sunwise ? Gyromancy.CAST_SOUND.get() : Gyromancy.CAST_WIDDERSHINS_SOUND.get(), 0.9F + ring.size() * 0.02F);
        return fired;
    }

    /** A Legend only answers to whoever has earned it. */
    @org.jetbrains.annotations.Nullable
    private static Component refusal(ServerPlayer player, Spell spell) {
        List<Legend> legends = new java.util.ArrayList<>();
        spell.collectNames(new java.util.ArrayList<>(), legends);
        return legends.stream().allMatch(l -> dev.gyromancy.glyph.Journal.knows(player, l.earned())) ? null : Component.translatable("gyromancy.clue.unworthy");
    }

    /** Spells are written down in the grimoire the first time they are cast. */
    private static void discover(ServerPlayer player, Spell spell) {
        List<Reaction> spells = new java.util.ArrayList<>();
        List<Legend> legends = new java.util.ArrayList<>();
        spell.collectNames(spells, legends);
        List<String> found = new java.util.ArrayList<>();
        spells.forEach(r -> found.add(r.known()));
        legends.forEach(l -> found.add(l.known()));
        dev.gyromancy.glyph.Journal.learn(player, found);
    }

    /** Three effects that aren't a Legend: says which of them belong to one that this player has earned and is still looking for. */
    private static Component nearly(ServerPlayer player, Reading reading) {
        Legend best = null;
        List<Glyph> right = List.of();
        for (Legend l : Legend.values()) {
            List<Glyph> some = l.glyphs.stream().filter(reading.names()::contains).toList();
            if (some.size() > right.size() && dev.gyromancy.glyph.Journal.knows(player, l.earned()) && (player.isCreative() || !dev.gyromancy.glyph.Journal.knows(player, l.known()))) {
                best = l;
                right = some;
            }
        }
        if (best == null)
            return reading.clue();
        net.minecraft.network.chat.MutableComponent names = Component.empty();
        for (Glyph g : right)
            names.append(names.getSiblings().isEmpty() ? "" : ", ").append(g.title().withColor(g.lightColor()));
        return Component.translatable("gyromancy.clue.nearly", best.title().withColor(best.color), names);
    }

    /** What this player really pays, with everything that makes spells cheaper here. In a Star, one in five is free. */
    private static int priced(ServerPlayer player, Spell spell, Gear gear, Source src) {
        if (src.gifts().price() <= 0 || Breath.felt(player).contains(Current.STAR) && player.getRandom().nextFloat() < STAR)
            return 0;
        return Math.max(1, Math.round(cost(spell, gear) * src.gifts().price()));
    }

    /** Tells the client which mistake to draw, and which glyph falls out. */
    private static int look(Reading reading) {
        return reading.problem().ordinal() + 100 * (reading.at() + 1);
    }

    /** A failed spell is free, but it shows and says what went wrong. */
    private static boolean fizzle(ServerPlayer player, boolean sunwise, List<Glyph> ring, Component why, int look) {
        Source src = Source.fromWand(player, sunwise);
        src.show(FxKind.FAIL, src.tip().add(src.dir().scale(0.75)), src.dir(), 0.5F, sunwise ? 0xFFB347 : 0x7FB8FF, look, 26, ring);
        play(player, Gyromancy.FIZZLE_SOUND.get(), 1);
        player.displayClientMessage(why, true);
        return false;
    }

    public static ItemStack heldWand(net.minecraft.world.entity.player.Player player) {
        for (InteractionHand hand : InteractionHand.values())
            if (player.getItemInHand(hand).getItem() instanceof WandItem)
                return player.getItemInHand(hand);
        return ItemStack.EMPTY;
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        Vec3 at = player.getEyePosition();
        player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    private CastHandler() {}
}
