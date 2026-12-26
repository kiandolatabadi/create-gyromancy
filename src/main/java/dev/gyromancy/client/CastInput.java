package dev.gyromancy.client;

import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.client.gui.GuiGlyph;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.net.Payloads.Circle;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.CircleTracker;
import dev.gyromancy.spell.Strike;
import dev.gyromancy.wand.WandItem;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Reads the circle drawn with the mouse, and shows it around the crosshair with the next spell. */
public final class CastInput {
    /** With this value, Minecraft's own formula gives a turn speed of exactly zero. */
    private static final double FROZEN_SENSITIVITY = -1.0 / 3.0;
    private static final int DOTS = 36, RADIUS = 27;

    private static final CircleTracker TRACKER = new CircleTracker();
    private static boolean drawing;
    private static double lastX, lastY;
    private static float gear, gearSpeed, shown;
    private static long lastFrame, rounded;
    /** How round the last circle was. */
    private static float round;

    static void onFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        boolean wasDrawing = drawing;
        drawing = canDraw(mc);
        double x = mc.mouseHandler.xpos(), y = mc.mouseHandler.ypos();
        if (drawing && wasDrawing)
            feed(x - lastX, y - lastY);
        else if (drawing)
            TRACKER.reset();
        lastX = x;
        lastY = y;
        long now = System.nanoTime();
        float seconds = Math.min(0.1F, (now - lastFrame) / 1.0E9F);
        lastFrame = now;
        gearSpeed += (12 - gearSpeed) * Math.min(1, seconds * (Math.abs(gearSpeed) > 40 ? 1.6F : 3));
        gear += gearSpeed * seconds;
        shown = Mth.clamp(shown + (drawing ? seconds * 7 : -seconds * 5), 0, 1);
    }

    static void onTurn(CalculatePlayerTurnEvent event) {
        if (drawing)
            event.setMouseSensitivity(FROZEN_SENSITIVITY);
    }

    /** One mouse movement. Each finished circle casts, so the player can keep circling. */
    public static void feed(double dx, double dy) {
        int circle = TRACKER.move(dx, dy);
        if (circle == 0)
            return;
        gearSpeed = circle * 900;
        round = TRACKER.round();
        rounded = System.nanoTime();
        PacketDistributor.sendToServer(new Circle(circle > 0, round));
    }

    public static float progress() {
        return drawing ? (float) TRACKER.progress() : 0;
    }

    public static float gearAngle() {
        return gear + progress() * 360;
    }

    private static boolean canDraw(Minecraft mc) {
        return mc.player != null && mc.screen == null && !mc.isPaused() && mc.options.keyUse.isDown() && !mc.player.isSpectator()
                && !mc.player.isShiftKeyDown() && !CastHandler.heldWand(mc.player).isEmpty();
    }

    // ------------------------------------------------------------------ the circle on screen

    static void drawHud(GuiGraphics gui, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (shown <= 0.01F || mc.options.hideGui || mc.player == null)
            return;
        ItemStack wand = CastHandler.heldWand(mc.player);
        if (wand.isEmpty())
            return;
        float progress = progress(), cx = gui.guiWidth() / 2F, cy = gui.guiHeight() / 2F;
        boolean sunwise = progress >= 0;
        List<Glyph> ring = WandItem.rings(wand).get(sunwise);
        Ring.Reading reading = Ring.read(ring);
        Spell next = reading.works() ? reading.turns().get(WandItem.next(wand, sunwise) % reading.turns().size()) : null;
        int color = next != null ? Strike.color(next.allEffects()) : 0x9A94A6;
        int light = Glyph.mix(color, 0xFFFFFF, 0.45F);

        var pose = gui.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(progress * 360));
        Glow.square(Glow.ink(gui.bufferSource(), Glow.SMALL_CIRCLE), pose, RADIUS * 1.42F, 0x140A20, 0.35F * shown);
        Glow.square(Glow.ink(gui.bufferSource(), Glow.SMALL_CIRCLE), pose, RADIUS * 1.38F, light, 0.40F * shown);
        pose.popPose();
        for (int i = 0; i < DOTS; i++) {
            boolean lit = (i + 1F) / DOTS <= Math.abs(progress);
            double a = Math.PI * 2 * i / DOTS * (sunwise ? 1 : -1) - Math.PI / 2;
            float x = (float) Math.cos(a) * RADIUS, y = (float) Math.sin(a) * RADIUS;
            pose.pushPose();
            pose.translate(x, y, 0);
            if (lit) {
                Glow.square(Glow.add(gui.bufferSource(), Glow.GLOW), pose, 5, color, 0.8F * shown);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 2.2F, 0xFFFFFF, shown);
            } else
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 1.6F, 0xFFFFFF, 0.5F * shown);
            pose.popPose();
        }
        if (next != null) {
            // The next spell, below the circle.
            List<Glyph> glyphs = ring.subList(next.from(), Math.min(ring.size(), next.to()));
            float step = 15, x = -(glyphs.size() - 1) * step / 2;
            for (Glyph g : glyphs) {
                pose.pushPose();
                pose.translate(x, RADIUS * 1.38F + 14, 0);
                Glow.square(Glow.ink(gui.bufferSource(), Glow.GLOW), pose, 13, 0x120A1C, 0.75F * shown);
                pose.popPose();
                GuiGlyph.light(gui, g, x, RADIUS * 1.38F + 14, 5, shown);
                x += step;
            }
        }
        // How round the last circle was, for a moment: the ring lights up in gold when it was nearly perfect.
        float since = (System.nanoTime() - rounded) / 1.0E9F;
        if (since < 1.2F && round > 0.25F) {
            float fade = (1 - since / 1.2F) * shown;
            Glow.square(Glow.add(gui.bufferSource(), Glow.SMALL_CIRCLE), pose, RADIUS * (1.4F + since * 0.5F), 0xFFD27A, fade * round);
            net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.literal("+" + Math.round(CastHandler.PERFECT * 100 * round) + " %");
            gui.drawString(mc.font, text, -mc.font.width(text) / 2, -RADIUS - 24, 0xFFD27A | Math.max(8, (int) (fade * 255)) << 24);
        }
        pose.popPose();
        gui.flush();
    }

    private CastInput() {}
}
