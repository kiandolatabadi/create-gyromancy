package dev.gyromancy.block;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.item.ColoredAmethyst;
import dev.gyromancy.item.CrystalItem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads.Write;
import dev.gyromancy.wand.PartItem;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.wand.Writing;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Holds the three parts of a wand, or something else to write on. {@code tight} goes from 0 (loose) to 1 (one single wand).
 * The gear is the heart of the wand: it keeps the spells and the charge when the rest is taken off.
 * A whole wand unfolds its ring around itself: the way the stand turns decides which of its two rings.
 */
public class SingingStandBlockEntity extends KineticBlockEntity {
    public ItemStack handle = ItemStack.EMPTY, jewel = ItemStack.EMPTY, gear = ItemStack.EMPTY;
    /** Anything else that can be written on or sung to: runes, plates, crystals. */
    public ItemStack other = ItemStack.EMPTY;
    public float tight, tightBefore;
    /** Which ring is unfolded. */
    public boolean sunwise = true;
    /** Set by a sneaking player, so that a wand doesn't fall apart by itself. */
    private boolean unscrew;
    /** Which note of its song the crystal is at, how long it has been held, and the current it hears. */
    public int note, sung;
    @Nullable
    public Braid heard = Braid.NONE;

    public SingingStandBlockEntity(BlockPos pos, BlockState state) {
        super(Gyromancy.SINGING_STAND_ENTITY.get(), pos, state);
    }

    public boolean isWand() {
        return tight >= 1 && !handle.isEmpty() && !jewel.isEmpty() && !gear.isEmpty();
    }

    /** Seen from above, a negative speed turns clockwise. */
    public boolean turnsClockwise() {
        return getSpeed() < 0;
    }

    @Override
    public void tick() {
        super.tick();
        tightBefore = tight;
        if (getSpeed() != 0 && sunwise != turnsClockwise() && !(isWand() && unscrew)) {
            sunwise = turnsClockwise();
            if (!level.isClientSide && slots() > 0)
                level.playSound(null, worldPosition, Gyromancy.PAGE_SOUND.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        if (!other.isEmpty() && Song.takes(other))
            sing();
        if (getSpeed() == 0 || gear.isEmpty() || handle.isEmpty() && jewel.isEmpty())
            return;
        boolean whole = !handle.isEmpty() && !jewel.isEmpty();
        if (turnsClockwise())
            unscrew = false;
        float goal = turnsClockwise() ? whole ? 1 : 0.5F : tight >= 1 && !unscrew ? 1 : 0;
        if (tight == goal)
            return;
        float step = Math.min(0.04F, 0.008F + Math.abs(getSpeed()) / 3000F);
        tight = tight < goal ? Math.min(goal, tight + step) : Math.max(goal, tight - step);
        if (level.isClientSide) {
            if (level.random.nextInt(3) == 0)
                level.addParticle(new GlowOptions(GlowOptions.Look.SPARK, 0xD9B8FF, 0.09F, 16), worldPosition.getX() + 0.5, worldPosition.getY() + 1.35,
                        worldPosition.getZ() + 0.5, level.random.nextGaussian() * 0.05, 0.02, level.random.nextGaussian() * 0.05);
            return;
        }
        if (level.getGameTime() % 6 == 0)
            level.playSound(null, worldPosition, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.4F, 0.9F + tight * 0.7F);
        if (tight == goal) {
            if (tight == 1) {
                level.playSound(null, worldPosition, Gyromancy.LEARN_SOUND.get(), SoundSource.BLOCKS, 0.8F, 1);
                ((ServerLevel) level).sendParticles(new GlowOptions(GlowOptions.Look.SPARK, 0xD9B8FF, 0.16F, 30), worldPosition.getX() + 0.5,
                        worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, 30, 0.1, 0.3, 0.1, 0.12);
            }
            notifyUpdate();
        }
    }

    /** True while the stand turns at the speed the crystal is waiting for. */
    public boolean inTune() {
        Song song = Song.of(other);
        return song != null && note < song.notes().length && Math.abs(Math.abs(getSpeed()) - song.notes()[note]) < 1 && (song.needs() == null || heard.has(song.needs()));
    }

    /** A crystal that spins at its own note above a line climbs a tier. At any speed, the line fills it again. */
    private void sing() {
        boolean tuned = inTune() && !heard.isEmpty();
        if (level.isClientSide) {
            if (!heard.isEmpty() && getSpeed() != 0 && level.random.nextInt(tuned ? 1 : 4) == 0)
                level.addParticle(new GlowOptions(tuned ? GlowOptions.Look.SPARK : GlowOptions.Look.MOTE, tuned ? 0xF3DCFF : heard.color(level.random.nextInt(6)), tuned ? 0.12F : 0.07F, 22),
                        worldPosition.getX() + 0.5 + level.random.nextGaussian() * 0.25, worldPosition.getY() + 1.4 + level.random.nextDouble() * 0.4,
                        worldPosition.getZ() + 0.5 + level.random.nextGaussian() * 0.25, 0, 0.03, 0);
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            Flow flow = Flows.at((ServerLevel) level, worldPosition, 6);
            Braid now = flow == null ? Braid.NONE : flow.braid();
            if (flow != null && getSpeed() != 0 && other.getItem() instanceof CrystalItem c && c.charge(other) < c.capacity) {
                c.setCharge(other, c.charge(other) + Math.round(c.capacity * 0.04F * flow.strength()));
                notifyUpdate();
            }
            if (!now.equals(heard)) {
                heard = now;
                notifyUpdate();
            }
        }
        if (!tuned)
            return;
        if (sung % 40 == 0)
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2F, 0.7F + note * 0.25F + sung / 400F);
        if (++sung < Song.HOLD)
            return;
        sung = 0;
        note++;
        Song song = Song.of(other);
        if (note >= song.notes().length) {
            other = new ItemStack(song.result(), other.getCount());
            note = 0;
            sing(Gyromancy.LEARN_SOUND.get(), 1, 0xF3DCFF);
        }
        notifyUpdate();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        Song song = Song.of(other);
        if (song == null)
            return true;
        tooltip.add(Component.literal("    ").append(heard.isEmpty() ? Component.translatable("gyromancy.goggles.no_line").withStyle(ChatFormatting.RED) : heard.title()));
        tooltip.add(Component.literal("    ").append(Component.translatable(inTune() ? "gyromancy.song.sings" : "gyromancy.song.waits", song.notes()[Math.min(note, song.notes().length - 1)],
                note + 1, song.notes().length)).withStyle(inTune() ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        if (song.needs() != null && (!heard.has(song.needs())))
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.song.needs", song.needs().title())).withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** Puts a part or a whole wand on the stand. */
    boolean offer(Player player, ItemStack stack) {
        if (stack.getItem() instanceof ColoredAmethyst gem && isWand() && gear.get(Stuff.TINT.get()) != gem.kind) {
            if (!level.isClientSide) {
                gear.set(Stuff.TINT.get(), gem.kind);
                stack.consume(1, player);
                placed();
            }
            return true;
        }
        if ((Writing.takes(stack) || Song.takes(stack)) && isEmpty()) {
            if (!level.isClientSide) {
                other = stack.split(Song.takes(stack) ? Song.AT_ONCE : stack.getMaxStackSize());
                note = sung = 0;
                placed();
            }
            return true;
        }
        if (!other.isEmpty())
            return false;
        if (stack.is(Gyromancy.WAND.get()) && gear.isEmpty() && handle.isEmpty() && jewel.isEmpty()) {
            if (!level.isClientSide) {
                WandParts parts = WandItem.parts(stack);
                handle = new ItemStack(Gyromancy.HANDLES.get(parts.handle()).get());
                jewel = new ItemStack(Gyromancy.JEWELS.get(parts.jewel()).get());
                gear = new ItemStack(Gyromancy.GEARS.get(parts.gear()).get());
                gear.set(Gyromancy.RINGS.get(), WandItem.rings(stack));
                gear.set(Gyromancy.CHARGE.get(), WandItem.charge(stack));
                if (stack.has(Stuff.TINT.get()))
                    gear.set(Stuff.TINT.get(), stack.get(Stuff.TINT.get()));
                tight = tightBefore = 1;
                stack.shrink(1);
                placed();
            }
            return true;
        }
        if (!(stack.getItem() instanceof PartItem item) || tight >= 1)
            return false;
        ItemStack there = switch (item.part) {
            case Handle h -> handle;
            case Jewel j -> jewel;
            default -> gear;
        };
        if (!there.isEmpty() || !(item.part instanceof Gear) && gear.isEmpty())
            return false;
        if (!level.isClientSide) {
            ItemStack one = stack.split(1);
            switch (item.part) {
                case Handle h -> handle = one;
                case Jewel j -> jewel = one;
                default -> gear = one;
            }
            tight = 0;
            placed();
        }
        return true;
    }

    private void placed() {
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1, 1);
        notifyUpdate();
    }

    /** Gives back the finished wand, or the last loose part. */
    boolean take(Player player) {
        if (isEmpty())
            return false;
        if (level.isClientSide)
            return true;
        ItemStack out;
        if (isWand() && player.isShiftKeyDown()) {
            unscrew = true;
            player.displayClientMessage(Component.translatable(getSpeed() > 0 ? "gyromancy.stand.unscrewing" : "gyromancy.stand.unscrew"), true);
            notifyUpdate();
            return true;
        }
        if (!other.isEmpty()) {
            out = other;
            other = ItemStack.EMPTY;
        } else if (isWand()) {
            out = wand();
            handle = jewel = gear = ItemStack.EMPTY;
        } else if (!jewel.isEmpty()) {
            out = jewel;
            jewel = ItemStack.EMPTY;
        } else if (!handle.isEmpty()) {
            out = handle;
            handle = ItemStack.EMPTY;
        } else {
            out = gear;
            gear = ItemStack.EMPTY;
        }
        tight = 0;
        unscrew = false;
        ItemHandlerHelper.giveItemToPlayer(player, out);
        notifyUpdate();
        return true;
    }

    public boolean isEmpty() {
        return gear.isEmpty() && other.isEmpty();
    }

    // ------------------------------------------------------------------ writing

    /** Room on the ring that is unfolded, or 0 when there is nothing to write on. */
    public int slots() {
        return isWand() ? part(jewel, WandParts.FIRST.jewel()).slots : Writing.slots(other);
    }

    public List<Glyph> ring() {
        return isWand() ? gear.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY).get(sunwise) : Writing.ring(other, sunwise);
    }

    private void setRing(List<Glyph> ring) {
        if (isWand())
            gear.set(Gyromancy.RINGS.get(), gear.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY).with(sunwise, ring));
        else
            other = Writing.write(other, sunwise, ring);
        notifyUpdate();
    }

    /** Someone wrote on a stand. Only what they could really do from where they are is accepted. */
    public static void onWrite(Write w, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.mayBuild()
                || player.distanceToSqr(w.pos().getCenter()) > 64 || !(player.level().getBlockEntity(w.pos()) instanceof SingingStandBlockEntity stand)
                || w.slot() < 0 || w.slot() >= stand.slots())
            return;
        List<Glyph> ring = new ArrayList<>(stand.ring());
        if (w.glyph() < 0) {
            if (w.slot() >= ring.size())
                return;
            ring.remove(w.slot());
            stand.sing(Gyromancy.DOT_SOUND.get(), 0.6F, 0x9A94A6);
        } else {
            Glyph g = Glyph.values()[Math.min(w.glyph(), Glyph.values().length - 1)];
            ItemStack tool = player.getMainHandItem();
            if (w.traced() ? !tool.is(Gyromancy.RUNE_CHISEL.get()) || !Knowledge.unlocked(player, g) : !tool.is(Gyromancy.RUNE.get()) || RuneItem.glyph(tool) != g)
                return;
            if (w.traced()) {
                tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                if (!Knowledge.of(player).inked().contains(g))
                    player.setData(Gyromancy.KNOWLEDGE, Knowledge.of(player).ink(g));
            }
            if (w.slot() >= ring.size())
                ring.add(g);
            else if (player.isShiftKeyDown() && ring.size() < stand.slots())
                ring.add(w.slot(), g);
            else
                ring.set(w.slot(), g);
            stand.sing(Gyromancy.INK_SOUND.get(), 0.9F + ring.size() * 0.05F, g.lightColor());
        }
        stand.setRing(ring);
    }

    private void sing(SoundEvent sound, float pitch, int color) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.8F, pitch);
        ((ServerLevel) level).sendParticles(new GlowOptions(GlowOptions.Look.SPARK, color, 0.1F, 20), worldPosition.getX() + 0.5,
                worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 10, 0.12, 0.2, 0.12, 0.05);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(1.5).expandTowards(0, 1.5, 0);
    }

    public ItemStack wand() {
        ItemStack wand = WandItem.assemble(new WandParts(part(handle, WandParts.FIRST.handle()), part(jewel, WandParts.FIRST.jewel()),
                part(gear, WandParts.FIRST.gear())));
        if (gear.has(Gyromancy.RINGS.get())) {
            var rings = gear.get(Gyromancy.RINGS.get());
            int room = WandItem.parts(wand).jewel().slots;
            // A smaller jewel only holds the start of a ring.
            wand.set(Gyromancy.RINGS.get(), rings.with(true, rings.sunwise().stream().limit(room).toList())
                    .with(false, rings.widdershins().stream().limit(room).toList()));
        }
        WandItem.setCharge(wand, gear.getOrDefault(Gyromancy.CHARGE.get(), 0));
        if (gear.has(Stuff.TINT.get()))
            wand.set(Stuff.TINT.get(), gear.get(Stuff.TINT.get()));
        return wand;
    }

    @SuppressWarnings("unchecked")
    private static <T> T part(ItemStack stack, T otherwise) {
        return stack.getItem() instanceof PartItem p && otherwise.getClass().isInstance(p.part) ? (T) p.part : otherwise;
    }

    @Override
    public void destroy() {
        super.destroy();
        for (ItemStack s : isWand() ? new ItemStack[] {wand()} : new ItemStack[] {handle, jewel, gear, other})
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("handle", handle.saveOptional(registries));
        tag.put("jewel", jewel.saveOptional(registries));
        tag.put("gear", gear.saveOptional(registries));
        tag.put("other", other.saveOptional(registries));
        tag.putFloat("tight", tight);
        tag.putBoolean("sunwise", sunwise);
        tag.putBoolean("unscrew", unscrew);
        tag.putInt("note", note);
        tag.putInt("sung", sung);
        tag.putInt("heard_braid", heard.bits());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        handle = ItemStack.parseOptional(registries, tag.getCompound("handle"));
        jewel = ItemStack.parseOptional(registries, tag.getCompound("jewel"));
        gear = ItemStack.parseOptional(registries, tag.getCompound("gear"));
        other = ItemStack.parseOptional(registries, tag.getCompound("other"));
        tight = tag.getFloat("tight");
        sunwise = !tag.contains("sunwise") || tag.getBoolean("sunwise");
        unscrew = tag.getBoolean("unscrew");
        note = tag.getInt("note");
        sung = tag.getInt("sung");
        heard = new Braid(tag.getInt("heard_braid"));
    }
}
