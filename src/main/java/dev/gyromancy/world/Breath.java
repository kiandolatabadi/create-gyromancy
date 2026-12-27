package dev.gyromancy.world;

import dev.gyromancy.Stuff;
import dev.gyromancy.block.NexusBlock;
import dev.gyromancy.glyph.Unlocks;
import dev.gyromancy.item.HaloItem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads.Felt;
import dev.gyromancy.net.Payloads.Fx;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.net.Payloads.Reveal;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Gifts;
import dev.gyromancy.spell.Targets;
import dev.gyromancy.wand.WandItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What the currents do to whoever stands in one, or lives near a nexus that spreads them. All of it is good.
 * In the wild the six gifts are gentle; around a nexus they are stronger.
 */
public final class Breath {
    private static final int EVERY = 20, LASTS = 70, NIGHT_VISION = 270, SPARED = 1200, VEIN = 32;
    private static final float FELT = 0.2F;

    private record State(Set<Current> felt, boolean home) {
        static final State NONE = new State(EnumSet.noneOf(Current.class), false);
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    /** Where a Sirocco runner has just been, and when Abyss saved someone last. */
    private static final Map<UUID, Deque<Vec3>> STEPS = new HashMap<>();
    private static final Map<UUID, Long> SAVED = new HashMap<>();
    private static boolean digging;

    public static void forget() {
        STATES.clear();
        STEPS.clear();
        SAVED.clear();
    }

    // ------------------------------------------------------------------ what is felt where

    /** Everything that flows through a place, from lines and from a nexus. */
    public static Set<Current> at(ServerLevel level, BlockPos pos) {
        Flow flow = Flows.at(level, pos, Flows.REACH);
        Set<Current> all = flow != null && flow.strength() > FELT ? flow.braid().all() : EnumSet.noneOf(Current.class);
        all.addAll(NexusBlock.felt(level, pos).all());
        return all;
    }

    /** What a player has felt during the last second. */
    public static Set<Current> felt(Player player) {
        return STATES.getOrDefault(player.getUUID(), State.NONE).felt;
    }

    private static boolean feels(Player player, Current c) {
        return !(player instanceof FakePlayer) && felt(player).contains(c);
    }

    /** What the currents, the jewel of the wand and the halo lend to the spells of a player. */
    public static Gifts gifts(ServerPlayer player) {
        Gifts g = Gifts.of(felt(player));
        ItemStack wand = CastHandler.heldWand(player);
        if (wand.has(Stuff.TINT.get()))
            g = g.with(wand.get(Stuff.TINT.get()), 0.5F);
        if (player.hasEffect(dev.gyromancy.Gyromancy.APOTHEOSIS))
            g = new Gifts(g.swift(), g.care(), g.lasting(), g.harm(), g.price(), g.power() * 3);
        return HaloItem.isWorn(player) ? new Gifts(g.swift(), g.care(), g.lasting(), g.harm(), g.price() * 0.75F, g.power() * 1.2F) : g;
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || !player.isAlive() || player.isSpectator())
            return;
        if (player.tickCount % EVERY == 0) {
            State before = STATES.get(player.getUUID()), now = new State(at(player.serverLevel(), player.blockPosition()), !NexusBlock.felt(player.serverLevel(), player.blockPosition()).isEmpty());
            STATES.put(player.getUUID(), now);
            if (!now.equals(before)) {
                PacketDistributor.sendToPlayer(player, new Felt(now.felt.stream().mapToInt(c -> 1 << c.ordinal()).sum()));
                dev.gyromancy.glyph.Journal.learn(player, now.felt.stream().map(c -> "current." + c.getSerializedName()).toList());
                for (Current c : now.felt)
                    if (c.isPure())
                        Unlocks.award(player, "feel_" + c.getSerializedName());
                if (NexusBlock.felt(player.serverLevel(), player.blockPosition()).has(Current.UNISON))
                    Unlocks.award(player, "unison");
            }
            for (Current c : now.felt)
                give(player, c, now.home ? 1 : 0);
        }
        State state = STATES.getOrDefault(player.getUUID(), State.NONE);
        for (Current c : state.felt)
            always(player, c);
    }

    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
        STEPS.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ once a second

    private static void give(ServerPlayer p, Current c, int more) {
        switch (c) {
            case WIND -> effect(p, MobEffects.MOVEMENT_SPEED, LASTS, more);
            case TIDE -> {
                p.heal(more > 0 ? 1 : 0.5F);
                effect(p, MobEffects.WATER_BREATHING, LASTS, 0);
                effect(p, MobEffects.DOLPHINS_GRACE, LASTS, 0);
            }
            case DEEP -> effect(p, MobEffects.DIG_SPEED, LASTS, more);
            case SKY -> effect(p, MobEffects.JUMP, LASTS, 1 + more);
            case EMBER -> effect(p, MobEffects.FIRE_RESISTANCE, LASTS, 0);
            case VOID -> effect(p, MobEffects.NIGHT_VISION, NIGHT_VISION, 0);
            case FORGE -> {
                for (ItemStack s : p.getAllSlots())
                    if (s.isDamaged())
                        s.setDamageValue(s.getDamageValue() - 2);
            }
            case PRISM -> {
                if (p.tickCount % 100 == 0)
                    ores(p);
            }
            case SUN -> {
                for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12), e -> e.isAlive() && e.isInvertedHealAndHarm() && !e.fireImmune()))
                    e.igniteForSeconds(3);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ all the time

    private static void always(ServerPlayer p, Current c) {
        switch (c) {
            case SKY, ZEPHYR -> p.resetFallDistance();
            case MIRAGE -> {
                if (p.isCrouching())
                    effect(p, MobEffects.INVISIBILITY, 12, 0);
            }
            case GRAVITY -> {
                if (p.tickCount % 3 == 0)
                    for (ItemEntity e : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(16), e -> !e.hasPickUpDelay())) {
                        Vec3 way = p.position().add(0, 0.8, 0).subtract(e.position());
                        e.setDeltaMovement(way.normalize().scale(Math.min(0.6, 0.12 + way.length() * 0.1)));
                        e.hurtMarked = true;
                    }
            }
            case SIROCCO -> sirocco(p);
            default -> {}
        }
    }

    /** Running leaves a wake of hot wind that only burns enemies. */
    private static void sirocco(ServerPlayer p) {
        Deque<Vec3> steps = STEPS.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
        if (p.tickCount % 4 != 0)
            return;
        if (p.isSprinting())
            steps.addLast(p.position());
        if (steps.size() > 14 || !p.isSprinting() && !steps.isEmpty())
            steps.removeFirst();
        for (Vec3 at : steps) {
            p.serverLevel().sendParticles(new GlowOptions(GlowOptions.Look.EMBER, Current.EMBER.color, 0.14F, 16), at.x, at.y + 0.3, at.z, 2, 0.25, 0.2, 0.25, 0.02);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.1), e -> Targets.isEnemy(p, e)))
                e.igniteForSeconds(4);
        }
    }

    private static void ores(ServerPlayer p) {
        List<BlockPos> blocks = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (BlockPos q : BlockPos.withinManhattan(p.blockPosition(), 9, 7, 9)) {
            BlockState s = p.serverLevel().getBlockState(q);
            if (blocks.size() < 120 && s.is(Tags.Blocks.ORES)) {
                blocks.add(q.immutable());
                colors.add(dev.gyromancy.spell.Effects.oreColor(s));
            }
        }
        if (!blocks.isEmpty())
            PacketDistributor.sendToPlayer(p, new Reveal(blocks, colors, 110));
    }

    private static void effect(ServerPlayer p, Holder<MobEffect> effect, int ticks, int level) {
        p.addEffect(new MobEffectInstance(effect, ticks, level, true, false, true));
    }

    // ------------------------------------------------------------------ when something happens

    /** In the Void, monsters notice you from half as far. */
    public static void onSeen(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && feels(player, Current.VOID))
            event.modifyVisibility(0.5);
    }

    /** In a Storm, lightning answers every blow. */
    public static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !feels(player, Current.STORM) || event.getNewDamage() <= 0)
            return;
        if (!(event.getSource().getEntity() instanceof LivingEntity who) || who == player || event.getSource().is(DamageTypeTags.IS_LIGHTNING))
            return;
        who.invulnerableTime = 0;
        who.hurt(player.damageSources().source(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT, player), 4);
        Vec3 at = who.getBoundingBox().getCenter();
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null, at.x, at.y, at.z, 48, new Fx(FxKind.ARC, at.add(0, 9, 0), at, 0.14F, Current.WIND.color, Current.TIDE.color, 10, true, List.of()));
        player.level().playSound(null, who.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5F, 1.7F);
    }

    /** The Abyss gives one heart back, once a minute. Ruin fills your wands with every enemy you defeat. */
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && feels(player, Current.ABYSS) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            long now = player.level().getGameTime();
            if (now - SAVED.getOrDefault(player.getUUID(), -SPARED - 1L) > SPARED) {
                SAVED.put(player.getUUID(), now);
                event.setCanceled(true);
                player.setHealth(2);
                player.invulnerableTime = 40;
                player.level().playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1, 0.7F);
                return;
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && feels(player, Current.RUIN))
            for (ItemStack s : player.getInventory().items)
                if (s.getItem() instanceof WandItem)
                    WandItem.setCharge(s, WandItem.maxCharge(s));
    }

    /** In an Echo, breaking an ore breaks the whole vein. */
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (digging || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || !feels(player, Current.ECHO) || !event.getState().is(Tags.Blocks.ORES) || player.isCrouching())
            return;
        Block ore = event.getState().getBlock();
        BlockPos start = event.getPos().immutable();
        dev.gyromancy.spell.Later.in(player.serverLevel(), 1, () -> {
            digging = true;
            try {
                Set<BlockPos> seen = new java.util.HashSet<>(List.of(start));
                Deque<BlockPos> open = new ArrayDeque<>(List.of(start));
                int dug = 0;
                while (!open.isEmpty() && dug < VEIN) {
                    BlockPos p = open.poll();
                    for (BlockPos n : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1)))
                        if (dug < VEIN && seen.add(n.immutable()) && player.level().getBlockState(n).is(ore)) {
                            open.add(n.immutable());
                            if (player.gameMode.destroyBlock(n.immutable()))
                                dug++;
                        }
                }
            } finally {
                digging = false;
            }
        });
    }

    /** On Verdant land, crops give twice as much. */
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Targets.isCrop(event.getState()) || !Targets.isRipe(event.getState()))
            return;
        boolean near = event.getBreaker() instanceof Player p && feels(p, Current.VERDANT);
        if (near || at(level, event.getPos()).contains(Current.VERDANT))
            for (ItemEntity e : event.getDrops())
                e.getItem().setCount(Math.min(e.getItem().getMaxStackSize(), e.getItem().getCount() * 2));
    }

    private Breath() {}
}
