package dev.gyromancy.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

/** Glyphs on the screen: glowing on dark slots, or in ink on paper. */
public final class GuiGlyph {
    private static final Vec3 VIEWER = new Vec3(0, 0, 1000);

    static int color(Glyph g) {
        return g.isEffect() ? g.color : g.kind.color;
    }

    public static void light(GuiGraphics gui, Glyph g, float x, float y, float size, float alpha) {
        PoseStack pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(1, -1, 1);
        Glow.glyph(gui.bufferSource(), pose, g, size, color(g), alpha, 1);
        pose.popPose();
    }

    static void ink(GuiGraphics gui, Glyph g, float x, float y, float size, int color, float alpha) {
        path(gui, g.stroke, x, y, size, color, alpha, Math.max(0.9F, size * 0.13F), 1);
    }

    /** A line through points given as x, y pairs. */
    static void path(GuiGraphics gui, float[] p, float x, float y, float scale, int color, float alpha, float width, float drawn) {
        PoseStack pose = gui.pose();
        int segments = p.length / 2 - 1;
        float left = drawn * segments;
        for (int i = 0; i < segments && left > 0; i++, left--) {
            float t = Math.min(1, left);
            float x0 = x + p[i * 2] * scale, y0 = y + p[i * 2 + 1] * scale;
            float x1 = x0 + (p[i * 2 + 2] - p[i * 2]) * scale * t, y1 = y0 + (p[i * 2 + 3] - p[i * 2 + 1]) * scale * t;
            Vec3 a = new Vec3(x0, y0, 0), b = new Vec3(x1, y1, 0), more = b.subtract(a).normalize().scale(width * 0.4);
            Glow.ribbon(Glow.ink(gui.bufferSource(), Glow.LINE), pose, a.subtract(more), b.add(more), VIEWER, width * 1.7F, width * 1.7F, color, alpha, alpha, 0.5F, 0.5F);
            Glow.ribbon(Glow.ink(gui.bufferSource(), Glow.LINE), pose, a.subtract(more), b.add(more), VIEWER, width * 1.1F, width * 1.1F, color, alpha, alpha, 0.5F, 0.5F);
        }
    }

    private GuiGlyph() {}
}
