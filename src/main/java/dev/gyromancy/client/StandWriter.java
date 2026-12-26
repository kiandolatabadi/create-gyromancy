package dev.gyromancy.client;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.client.gui.GrimoireScreen;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Tracing;
import dev.gyromancy.net.Payloads.Write;
import dev.gyromancy.wand.RuneItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Writing in the air above a singing stand. The ring always faces the player.
 * A rune pressed on a slot leaves its glyph there; with a chisel, glyphs are traced in the middle with the gaze.
 */
public final class StandWriter {
    public static final float RADIUS = 0.86F, STEP = 0.19F, HEIGHT = 1.98F, FORWARD = 0.42F;
    private static final double REACH = 5;

    /** The stand whose ring is looked at, the slot under the crosshair, and the slot that the next stroke fills. */
    static BlockPos target;
    static int hover = -1, chosen = -1;
    static final Tracing STROKE = new Tracing();
    static boolean tracing;
    static Glyph lastWritten;
    static float lastWrittenAt = -100, failedAt = -100;
    /** The gaze on the plane of the ring, x to the right and y up. */
    static float gazeX, gazeY;
    private static boolean onRing, held;

    /** Direction from the ring to the eye, flat. */
    static Vec3 facing(BlockPos pos, Vec3 eye) {
        Vec3 to = new Vec3(eye.x - pos.getX() - 0.5, 0, eye.z - pos.getZ() - 0.5);
        return to.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : to.normalize();
    }

    static Vec3 centre(BlockPos pos, Vec3 facing) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + HEIGHT, pos.getZ() + 0.5).add(facing.scale(FORWARD));
    }

    static float slotAngle(int i, int slots, boolean sunwise) {
        return (i + 0.5F) / slots * Mth.TWO_PI * (sunwise ? 1 : -1);
    }

    static SingingStandBlockEntity stand() {
        Minecraft mc = Minecraft.getInstance();
        return target != null && mc.level != null && mc.level.getBlockEntity(target) instanceof SingingStandBlockEntity s && s.slots() > 0 ? s : null;
    }

    static boolean holdsChisel(LocalPlayer player) {
        return player.getMainHandItem().is(Gyromancy.RUNE_CHISEL.get());
    }

    private static boolean holdsRune(LocalPlayer player) {
        return player.getMainHandItem().is(Gyromancy.RUNE.get());
    }

    /** Looks for the ring under the crosshair. */
    static void onFrame(RenderFrameEvent.Pre event) {
        look(event.getPartialTick().getGameTimeDeltaPartialTick(true));
    }

    private static void look(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || mc.isPaused()) {
            onRing = tracing = false;
            hover = -1;
            return;
        }
        Vec3 eye = player.getEyePosition(partial);
        Vec3 look = player.getViewVector(partial);
        if (!tracing)
            find(mc, eye, look);
        SingingStandBlockEntity stand = stand();
        if (stand == null) {
            target = null;
            onRing = tracing = false;
            hover = chosen = -1;
            return;
        }
        onRing = aim(target, eye, look);
        int slots = stand.slots(), size = stand.ring().size();
        hover = -1;
        if (onRing && !tracing) {
            for (int i = 0; i < slots; i++) {
                float a = slotAngle(i, slots, stand.sunwise);
                if (Mth.square(Mth.sin(a) * RADIUS - gazeX) + Mth.square(Mth.cos(a) * RADIUS - gazeY) < Mth.square(Math.min(0.2F, 2.6F / slots)))
                    hover = Math.min(i, size);
            }
        }
        if (chosen < 0 || chosen >= slots)
            chosen = Math.min(size, slots - 1);
        if (!tracing)
            return;
        if (!mc.options.keyUse.isDown() || !holdsChisel(player))
            finish(mc, player);
        else if (STROKE.move(gazeX / STEP, -gazeY / STEP))
            play(player, Gyromancy.DOT_SOUND.get(), 0.8F + STROKE.points().size() * 0.09F, 0.5F);
    }

    private static void find(Minecraft mc, Vec3 eye, Vec3 look) {
        BlockPos before = target, best = null;
        double nearest = REACH * REACH;
        BlockPos from = BlockPos.containing(eye);
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-4, -4, -4), from.offset(4, 2, 4))) {
            double d = p.getCenter().distanceToSqr(eye);
            if (d < nearest && mc.level.getBlockState(p).is(Gyromancy.SINGING_STAND.get()) && mc.level.getBlockEntity(p) instanceof SingingStandBlockEntity s && s.slots() > 0
                    && aim(p, eye, look)) {
                nearest = d;
                best = p.immutable();
            }
        }
        if (best != null && !best.equals(before))
            chosen = -1;
        if (best != null)
            target = best;
    }

    /** Puts the gaze on the plane of a ring. Returns true when it is inside. */
    private static boolean aim(BlockPos pos, Vec3 eye, Vec3 look) {
        Vec3 n = facing(pos, eye), c = centre(pos, n), right = new Vec3(n.z, 0, -n.x);
        double along = look.dot(n);
        if (along > -0.05)
            return false;
        double t = c.subtract(eye).dot(n) / along;
        if (t < 0 || t > REACH)
            return false;
        Vec3 hit = eye.add(look.scale(t)).subtract(c);
        gazeX = (float) hit.dot(right);
        gazeY = (float) hit.y;
        return gazeX * gazeX + gazeY * gazeY < 1.25;
    }

    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        look(1);
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        SingingStandBlockEntity stand = stand();
        if (stand == null || !onRing || player == null)
            return;
        // The game repeats a click for as long as the button is held. Only the first one counts here.
        if (tracing || held && event.isUseItem()) {
            taken(event, false);
            return;
        }
        if (event.isAttack()) {
            if (hover >= 0 && hover < stand.ring().size() && (holdsChisel(player) || player.getMainHandItem().isEmpty())) {
                PacketDistributor.sendToServer(new Write(target, hover, -1, false));
                chosen = -1;
                taken(event, true);
            }
            return;
        }
        if (!event.isUseItem())
            return;
        if (holdsRune(player) && hover >= 0) {
            write(stand, hover, RuneItem.glyph(player.getMainHandItem()), false, player.isShiftKeyDown());
            taken(event, true);
        } else if (holdsChisel(player)) {
            if (hover >= 0) {
                chosen = hover;
                play(player, Gyromancy.DOT_SOUND.get(), 1.2F, 0.5F);
                taken(event, false);
            } else if (STROKE.start(gazeX / STEP, -gazeY / STEP)) {
                tracing = true;
                play(player, Gyromancy.DOT_SOUND.get(), 0.8F, 0.5F);
                taken(event, false);
            }
        }
    }

    private static void taken(InputEvent.InteractionKeyMappingTriggered event, boolean swing) {
        event.setCanceled(true);
        event.setSwingHand(swing);
        held = held || event.isUseItem();
    }

    /** The stroke so far, for tests. */
    public static String stroke() {
        StringBuilder s = new StringBuilder(tracing ? "drawing " : "idle ");
        STROKE.points().forEach(p -> s.append(p[0]).append(',').append(p[1]).append(' '));
        return s + "at " + gazeX / STEP + ", " + -gazeY / STEP;
    }

    private static void finish(Minecraft mc, LocalPlayer player) {
        tracing = false;
        SingingStandBlockEntity stand = stand();
        if (stand == null || STROKE.points().size() < 2) {
            STROKE.clear();
            return;
        }
        Glyph g = STROKE.match(x -> Knowledge.unlocked(player, x));
        if (g == null) {
            failedAt = now();
            boolean known = STROKE.match(x -> true) != null;
            player.displayClientMessage(Component.translatable(known ? "gyromancy.stand.locked" : "gyromancy.stand.unknown"), true);
            play(player, Gyromancy.FIZZLE_SOUND.get(), 1.3F, 0.4F);
            return;
        }
        write(stand, chosen, g, true, player.isShiftKeyDown());
        STROKE.clear();
    }

    private static void write(SingingStandBlockEntity stand, int slot, Glyph g, boolean traced, boolean insert) {
        int size = stand.ring().size();
        slot = Math.min(slot, size);
        PacketDistributor.sendToServer(new Write(target, slot, g.ordinal(), traced));
        lastWritten = g;
        lastWrittenAt = now();
        int after = slot == size || insert ? size + 1 : size;
        chosen = Math.min(after, stand.slots() - 1);
    }

    static float now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true);
    }

    /** What the notebook suggests for a slot: its draft page is copied in pale ghosts on the stand. */
    static Glyph ghost(LocalPlayer player, int slot, boolean sunwise) {
        return player.getInventory().contains(s -> s.is(Gyromancy.GRIMOIRE.get())) ? GrimoireScreen.draft(sunwise, slot) : null;
    }

    static void onTick(ClientTickEvent.Post event) {
        held &= Minecraft.getInstance().options.keyUse.isDown();
        look(1); // a slow computer draws fewer frames than there are ticks
        if (!tracing && !STROKE.isEmpty() && now() - failedAt > 14)
            STROKE.clear();
    }

    private static void play(LocalPlayer player, SoundEvent sound, float pitch, float volume) {
        player.playSound(sound, volume, pitch);
    }

    private StandWriter() {}
}
