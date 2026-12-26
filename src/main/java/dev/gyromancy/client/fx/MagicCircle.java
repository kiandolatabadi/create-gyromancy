package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** The signature of the mod: a toothed ring that turns like a gear, with the glyphs of the spell inside. Drawn facing +Z. */
public final class MagicCircle {

    /**
     * @param spin   angle in degrees; positive turns clockwise for someone looking at the front
     * @param drawn  from 0 to 1, glyphs appear one after the other
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, float radius, int color, int second, float alpha, float spin, List<Glyph> glyphs, float drawn) {
        if (alpha <= 0.01F || radius <= 0.01F)
            return;
        boolean big = radius > 1.4F;
        var ring = big ? Glow.CIRCLE : Glow.SMALL_CIRCLE;
        var star = big ? Glow.STAR : Glow.SMALL_STAR;
        int light = Glyph.mix(color, 0xFFFFFF, 0.45F), dark = Glyph.mix(color, 0x140A20, 0.55F);

        Glow.square(Glow.add(buffers, Glow.GLOW), pose, radius * 1.5F, color, alpha * 0.30F);

        pose.pushPose();
        pose.mulPose(Axis.ZN.rotationDegrees(spin));
        Glow.square(Glow.ink(buffers, ring), pose, radius * 1.03F, dark, alpha * 0.55F);
        Glow.square(Glow.ink(buffers, ring), pose, radius, light, alpha * 0.85F);
        Glow.square(Glow.add(buffers, ring), pose, radius, color, alpha * 0.8F);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 0, radius * 0.03F);
        pose.mulPose(Axis.ZP.rotationDegrees(spin * 0.7F));
        Glow.square(Glow.ink(buffers, star), pose, radius * 0.42F, Glyph.mix(second, 0xFFFFFF, 0.35F), alpha * 0.55F);
        Glow.square(Glow.add(buffers, star), pose, radius * 0.42F, second, alpha * 0.7F);
        pose.popPose();

        int n = glyphs.size();
        if (n == 0)
            return;
        float size = Math.min(radius * 0.14F, radius * 1.7F / Math.max(6, n) * 0.55F);
        for (int i = 0; i < n; i++) {
            float shown = Mth.clamp(drawn * n - i, 0, 1);
            Glyph g = glyphs.get(i);
            pose.pushPose();
            pose.translate(0, 0, radius * 0.05F);
            pose.mulPose(Axis.ZN.rotationDegrees(spin + 360F * (i + 0.5F) / n));
            pose.translate(0, radius * 0.735F, 0);
            Glow.glyph(buffers, pose, g, size, g.isEffect() ? g.color : g.kind.color, alpha, shown);
            pose.popPose();
        }
    }

    private MagicCircle() {}
}
