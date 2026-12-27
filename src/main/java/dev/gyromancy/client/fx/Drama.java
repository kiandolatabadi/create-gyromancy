package dev.gyromancy.client.fx;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.net.Payloads.Breathe;
import dev.gyromancy.spell.HeldBreath;
import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.LegendEntity;
import dev.gyromancy.spell.Legends;
import dev.gyromancy.spell.SpectralDragon;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What Legends do to the eyes and ears of whoever is close: the ground shakes, the light changes, sounds die. Also what the caster steers on their own screen. */
public final class Drama {
    private static final ResourceLocation GREY = Gyromancy.id("shaders/post/held_breath.json");
    private static final double SPEED = 3.3;

    private static float shake, tint, flash;
    private static int color = 0xFFFFFF, flashColor = 0xFFFFFF;
    private static boolean mute, grey;
    private static int crashed;

    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (mc.level == null || me == null) {
            shake = tint = flash = 0;
            mute = false;
            if (grey)
                grey(mc, false);
            return;
        }
        if (mc.isPaused())
            return;
        float shaken = 0, tinted = 0;
        boolean silent = false, held = false;
        flash *= 0.8F;
        for (Entity one : mc.level.entitiesForRendering()) {
            if (!(one instanceof LegendEntity e))
                continue;
            int t = e.tickCount, left = e.life() - t;
            double far = e.position().distanceTo(me.position());
            float near = (float) Mth.clamp(1 - far / 90, 0, 1);
            switch (e.legend()) {
                case SKYFALL -> {
                    boolean down = t >= Legends.METEOR_LANDS;
                    shaken = Math.max(shaken, near * (down ? 5 * Math.max(0, 1 - (t - Legends.METEOR_LANDS) / 34F) : 0.9F * t / Legends.METEOR_LANDS));
                    tinted = tint(tinted, near * (down ? 0.35F * Math.max(0, left / 60F) : 0.32F * t / Legends.METEOR_LANDS), 0xFF5A14);
                    if (t == Legends.METEOR_LANDS)
                        flash(near, 0xFFE8C0);
                }
                case BLACK_HOLE -> {
                    float grown = Math.min(1, t / 40F) * near;
                    shaken = Math.max(shaken, 0.7F * grown);
                    tinted = tint(tinted, 0.5F * grown, 0x05010C);
                    if (far < 70 && left > 4) {
                        silent = true;
                        if (!mute)
                            mc.getSoundManager().stop();
                    }
                    if (left == 3)
                        flash(near, 0xE0C8FF);
                }
                case GREAT_WHEEL -> {
                    boolean on = t > Legends.WHEEL_OPENS && left > 14;
                    shaken = Math.max(shaken, near * (on ? 1.8F : 0.4F));
                    tinted = tint(tinted, near * 0.18F, 0xFFF0C0);
                    if (t == Legends.WHEEL_OPENS)
                        flash(near, 0xFFFFFF);
                }
                case TEMPEST -> {
                    shaken = Math.max(shaken, 0.6F * near * near);
                    tinted = tint(tinted, 0.28F * near * Math.min(1, t / 30F), 0x1A2232);
                }
                case LAST_WORD -> {
                    tinted = tint(tinted, 0.42F * near * Math.min(1, t / 20F) * Mth.clamp(left / 14F, 0, 1), 0x14020A);
                    if (t == Legends.SCYTHE_FALLS) {
                        flash(near * 0.8F, 0xFF90A8);
                        shaken = 3 * near;
                    }
                }
                case HELD_BREATH -> {
                    HeldBreath.run(e);
                    held |= far < e.size() && left > 6;
                    if (t == 1)
                        flash(0.7F * near, 0xFFFFFF);
                }
                case REWIND -> tinted = tint(tinted, 0.22F * near, 0x5FB8A8);
                case APOTHEOSIS -> {
                    if (t == 2)
                        flash(near * 0.8F, 0xFFF0C0);
                    if (e.getOwner() == me)
                        tinted = tint(tinted, 0.07F, 0xFFE28A);
                }
                case COLOSSUS -> {
                    if (t < 40 && e.getOwner() == me)
                        shaken = Math.max(shaken, 1.2F);
                }
                case GENESIS -> tinted = tint(tinted, 0.08F * near, 0x9BFF7A);
                case SONIC_FLIGHT -> {
                    if (e.getOwner() == me)
                        steer(me, t);
                }
                default -> {}
            }
        }
        shake = Mth.lerp(shaken > shake ? 0.7F : 0.2F, shake, shaken);
        tint = Mth.lerp(0.25F, tint, tinted);
        mute = silent;
        if (held != grey)
            grey(mc, held);
        if (me.getVehicle() instanceof SpectralDragon && mc.screen == null && mc.options.keyAttack.isDown() && me.tickCount % 2 == 0)
            PacketDistributor.sendToServer(new Breathe());
    }

    private static float tint(float now, float more, int what) {
        if (more <= now)
            return now;
        color = what;
        return more;
    }

    private static void flash(float strong, int what) {
        flash = Math.max(flash, strong);
        flashColor = what;
    }

    /** Sonic Flight is flown on the screen of whoever flies, or it would stutter. */
    private static void steer(LocalPlayer me, int t) {
        if (t <= 1)
            crashed = 0;
        if (t < Legends.FLIGHT_WAITS) {
            me.setDeltaMovement(me.getDeltaMovement().scale(0.6).add(0, 0.045, 0));
            return;
        }
        if (t > Legends.FLIGHT_WAITS + 18 && (me.horizontalCollision || me.verticalCollision || me.isInLava()))
            crashed++;
        if (crashed > 1)
            return;
        me.getAbilities().flying = false;
        Vec3 look = me.getLookAngle();
        // It always takes off upwards first.
        if (t < Legends.FLIGHT_WAITS + 14)
            look = new Vec3(look.x, Math.max(look.y, 0.45), look.z).normalize();
        me.setDeltaMovement(look.scale(SPEED * Math.min(1, 0.4 + (t - Legends.FLIGHT_WAITS) * 0.12)));
        me.resetFallDistance();
    }

    private static void grey(Minecraft mc, boolean on) {
        grey = on;
        if (on && mc.gameRenderer.currentEffect() == null)
            mc.gameRenderer.loadEffect(GREY);
        else if (!on && mc.gameRenderer.currentEffect() != null && mc.gameRenderer.currentEffect().getName().equals(GREY.toString()))
            mc.gameRenderer.shutdownEffect();
    }

    // ------------------------------------------------------------------ eyes and ears

    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (shake < 0.02F)
            return;
        double t = (Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount + event.getPartialTick()) * 1.7;
        event.setYaw((float) (event.getYaw() + Math.sin(t * 1.31) * shake * 0.55 + Math.sin(t * 2.9) * shake * 0.3));
        event.setPitch((float) (event.getPitch() + Math.sin(t * 1.73 + 2) * shake * 0.55 + Math.sin(t * 3.3) * shake * 0.3));
        event.setRoll((float) (event.getRoll() + Math.sin(t * 1.1 + 4) * shake * 0.6));
    }

    public static void onFog(ViewportEvent.ComputeFogColor event) {
        float a = Math.min(0.9F, tint * 2);
        if (a < 0.01F)
            return;
        event.setRed(Mth.lerp(a, event.getRed(), (color >> 16 & 255) / 255F));
        event.setGreen(Mth.lerp(a, event.getGreen(), (color >> 8 & 255) / 255F));
        event.setBlue(Mth.lerp(a, event.getBlue(), (color & 255) / 255F));
    }

    public static void drawHud(GuiGraphics gui, DeltaTracker delta) {
        if (tint > 0.01F)
            gui.fill(0, 0, gui.guiWidth(), gui.guiHeight(), (int) (Math.min(0.6F, tint) * 255) << 24 | color);
        if (flash > 0.02F)
            gui.fill(0, 0, gui.guiWidth(), gui.guiHeight(), (int) (Math.min(1, flash) * 235) << 24 | flashColor);
    }

    /** From further away, whoever rides sees the whole dragon. */
    public static void onDistance(net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent event) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me != null && me.getVehicle() instanceof SpectralDragon)
            event.setDistance(Math.max(event.getDistance(), 13));
    }

    /** Near a Black Hole nothing is heard, not even yourself. */
    public static void onSound(PlaySoundEvent event) {
        if (mute)
            event.setSound(null);
    }

    /** On a dragon the button breathes fire, and doesn't swing the arm. */
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (event.isAttack() && me != null && me.getVehicle() instanceof SpectralDragon) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private Drama() {}
}
