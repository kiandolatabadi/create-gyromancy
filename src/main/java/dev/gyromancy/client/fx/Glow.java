package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The brushes every magic effect is painted with. Light adds up (ADD), ink covers (INK) so shapes stay readable in daylight. */
public final class Glow extends RenderType {
    private static final Function<ResourceLocation, RenderType> ADD = Util.memoize(t -> make("add", t, LIGHTNING_TRANSPARENCY, true));
    private static final Function<ResourceLocation, RenderType> INK = Util.memoize(t -> make("ink", t, TRANSLUCENT_TRANSPARENCY, true));
    private static final Function<ResourceLocation, RenderType> XRAY = Util.memoize(t -> make("xray", t, LIGHTNING_TRANSPARENCY, false));

    public static final ResourceLocation GLOW = fx("glow"), FLASH = fx("flash"), LINE = fx("line"), SHOCK = fx("shock"), STREAKS = fx("streaks"),
            HEX = fx("hex"), CIRCLE = fx("circle_128"), SMALL_CIRCLE = fx("circle_48"), STAR = fx("star_80"), SMALL_STAR = fx("star_32");

    private static ResourceLocation fx(String name) {
        return Gyromancy.id("textures/fx/" + name + ".png");
    }

    private static RenderType make(String name, ResourceLocation texture, TransparencyStateShard blend, boolean depth) {
        return create("gyromancy_" + name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(texture, false, false)).setTransparencyState(blend).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).setDepthTestState(depth ? LEQUAL_DEPTH_TEST : NO_DEPTH_TEST).createCompositeState(false));
    }

    /** Solid models wait in their own buffers until the end of the frame. Light must come after them, or they would cover it. */
    private static void settle(MultiBufferSource buffers) {
        if (buffers instanceof MultiBufferSource.BufferSource b) {
            b.endBatch(Sheets.cutoutBlockSheet());
            b.endBatch(Sheets.translucentCullBlockSheet());
            b.endBatch(RenderType.solid());
        }
    }

    public static VertexConsumer add(MultiBufferSource buffers, ResourceLocation texture) {
        settle(buffers);
        return buffers.getBuffer(ADD.apply(texture));
    }

    public static VertexConsumer ink(MultiBufferSource buffers, ResourceLocation texture) {
        settle(buffers);
        return buffers.getBuffer(INK.apply(texture));
    }

    public static VertexConsumer xray(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(XRAY.apply(texture));
    }

    // ------------------------------------------------------------------ primitives

    public static void vertex(VertexConsumer vc, PoseStack pose, float x, float y, float z, float u, float v, int color, float alpha) {
        vc.addVertex(pose.last(), x, y, z).setUv(u, v).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Mth.clamp((int) (alpha * 255), 0, 255));
    }

    /** A square centred on the origin, facing +Z. */
    public static void square(VertexConsumer vc, PoseStack pose, float r, int color, float alpha) {
        if (alpha <= 0.004F)
            return;
        vertex(vc, pose, -r, -r, 0, 0, 1, color, alpha);
        vertex(vc, pose, r, -r, 0, 1, 1, color, alpha);
        vertex(vc, pose, r, r, 0, 1, 0, color, alpha);
        vertex(vc, pose, -r, r, 0, 0, 0, color, alpha);
    }

    /** Where a Ponder scene is seen from, more or less. */
    public static final Vec3 PONDER_VIEW = new Vec3(-1, 0.85, -1).normalize();

    /** Turns a square towards whoever looks, in the world or at a Ponder scene. */
    public static Quaternionf camera() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.screen instanceof net.createmod.ponder.foundation.ui.PonderUI) {
            float yaw = (float) Mth.atan2(PONDER_VIEW.x, PONDER_VIEW.z), pitch = (float) Math.asin(PONDER_VIEW.y);
            return new Quaternionf().rotationY(yaw).rotateX(-pitch);
        }
        return mc.gameRenderer.getMainCamera().rotation();
    }

    /** A square that always faces the camera. */
    public static void sprite(VertexConsumer vc, PoseStack pose, Vec3 at, Quaternionf camera, float r, int color, float alpha) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera);
        square(vc, pose, r, color, alpha);
        pose.popPose();
    }

    /** A ribbon from a to b that turns towards the eye. Positions are relative to the current pose, and so is the eye. */
    public static void ribbon(VertexConsumer vc, PoseStack pose, Vec3 a, Vec3 b, Vec3 eye, float widthA, float widthB, int color, float alphaA, float alphaB,
                              float v0, float v1) {
        Vec3 along = b.subtract(a);
        Vec3 side = along.cross(eye.subtract(a.add(along.scale(0.5))));
        if (side.lengthSqr() < 1.0E-8)
            return;
        side = side.normalize();
        Vec3 sa = side.scale(widthA), sb = side.scale(widthB);
        vertex(vc, pose, (float) (a.x - sa.x), (float) (a.y - sa.y), (float) (a.z - sa.z), 0, v0, color, alphaA);
        vertex(vc, pose, (float) (a.x + sa.x), (float) (a.y + sa.y), (float) (a.z + sa.z), 1, v0, color, alphaA);
        vertex(vc, pose, (float) (b.x + sb.x), (float) (b.y + sb.y), (float) (b.z + sb.z), 1, v1, color, alphaB);
        vertex(vc, pose, (float) (b.x - sb.x), (float) (b.y - sb.y), (float) (b.z - sb.z), 0, v1, color, alphaB);
    }

    /** Turns the pose so that +Z points along a direction. */
    public static void face(PoseStack pose, Vec3 dir) {
        Vector3f d = dir.toVector3f();
        if (d.lengthSquared() < 1.0E-6F)
            d.set(0, 1, 0);
        d.normalize();
        // Keep "up" up, so glyphs aren't tilted.
        float yaw = (float) Mth.atan2(d.x, d.z), pitch = (float) Math.asin(Mth.clamp(d.y, -1, 1));
        pose.mulPose(new Quaternionf().rotationY(yaw).rotateX(-pitch));
    }

    /**
     * Draws a glyph in the plane facing +Z, as a bright stroke with a soft halo.
     * @param drawn how much of the stroke is visible, from 0 to 1
     */
    public static void glyph(MultiBufferSource buffers, PoseStack pose, Glyph glyph, float size, int color, float alpha, float drawn) {
        if (alpha <= 0.01F || drawn <= 0)
            return;
        stroke(ink(buffers, LINE), pose, glyph, size, 0.17F, Glyph.mix(color, 0x100818, 0.62F), alpha * 0.75F, drawn);
        stroke(add(buffers, LINE), pose, glyph, size, 0.30F, color, alpha * 0.6F, drawn);
        stroke(add(buffers, LINE), pose, glyph, size, 0.10F, Glyph.mix(color, 0xFFFFFF, 0.7F), alpha, drawn);
    }

    private static void stroke(VertexConsumer vc, PoseStack pose, Glyph glyph, float size, float width, int color, float alpha, float drawn) {
        float[] p = glyph.stroke;
        int segments = p.length / 2 - 1;
        float w = width * size, left = drawn * segments;
        for (int i = 0; i < segments && left > 0; i++, left--) {
            float t = Math.min(1, left), x0 = p[i * 2] * size, y0 = -p[i * 2 + 1] * size;
            float x1 = Mth.lerp(t, x0, p[i * 2 + 2] * size), y1 = Mth.lerp(t, y0, -p[i * 2 + 3] * size);
            float dx = x1 - x0, dy = y1 - y0, l = Mth.sqrt(dx * dx + dy * dy);
            if (l < 1.0E-5F)
                continue;
            float ex = dx / l * w * 0.3F, ey = dy / l * w * 0.3F, nx = -dy / l * w, ny = dx / l * w;
            vertex(vc, pose, x0 - ex - nx, y0 - ey - ny, 0, 0, 0.5F, color, alpha);
            vertex(vc, pose, x0 - ex + nx, y0 - ey + ny, 0, 1, 0.5F, color, alpha);
            vertex(vc, pose, x1 + ex + nx, y1 + ey + ny, 0, 1, 0.5F, color, alpha);
            vertex(vc, pose, x1 + ex - nx, y1 + ey - ny, 0, 0, 0.5F, color, alpha);
        }
    }

    /** A sphere made of hexagons, brighter at the edge like a soap bubble. */
    public static void bubble(VertexConsumer vc, PoseStack pose, float r, Vec3 eye, float turn, int color, float alpha, boolean half, float scroll) {
        int rings = half ? 9 : 16, sides = 28;
        float from = half ? 0 : -Mth.HALF_PI;
        for (int i = 0; i < rings; i++) {
            float a0 = from + (Mth.HALF_PI - from) * i / rings, a1 = from + (Mth.HALF_PI - from) * (i + 1) / rings;
            for (int j = 0; j < sides; j++) {
                float b0 = Mth.TWO_PI * j / sides + turn, b1 = Mth.TWO_PI * (j + 1) / sides + turn;
                float u0 = j * 6F / sides, u1 = (j + 1) * 6F / sides, v0 = a0 * 2.1F + scroll, v1 = a1 * 2.1F + scroll;
                bubbleVertex(vc, pose, r, a0, b0, u0, v0, eye, color, alpha);
                bubbleVertex(vc, pose, r, a0, b1, u1, v0, eye, color, alpha);
                bubbleVertex(vc, pose, r, a1, b1, u1, v1, eye, color, alpha);
                bubbleVertex(vc, pose, r, a1, b0, u0, v1, eye, color, alpha);
            }
        }
    }

    private static void bubbleVertex(VertexConsumer vc, PoseStack pose, float r, float up, float around, float u, float v, Vec3 eye, int color, float alpha) {
        float x = Mth.cos(up) * Mth.cos(around), y = Mth.sin(up), z = Mth.cos(up) * Mth.sin(around);
        double ex = eye.x - x * r, ey = eye.y - y * r, ez = eye.z - z * r;
        double facing = Math.abs(ex * x + ey * y + ez * z) / Math.max(1.0E-4, Math.sqrt(ex * ex + ey * ey + ez * ez));
        float edge = (float) Math.pow(1 - facing, 1.6);
        vertex(vc, pose, x * r, y * r, z * r, u, v, color, alpha * (0.22F + 0.95F * edge));
    }

    /** An upright tube of rising light around the Y axis, fading towards the top. */
    public static void tube(VertexConsumer vc, PoseStack pose, float r0, float r1, float height, float scroll, float turn, int color, float bottom, float top) {
        int sides = 24;
        for (int j = 0; j < sides; j++) {
            float b0 = Mth.TWO_PI * j / sides + turn, b1 = Mth.TWO_PI * (j + 1) / sides + turn;
            float u0 = j * 4F / sides, u1 = (j + 1) * 4F / sides, v = height / 3;
            vertex(vc, pose, Mth.cos(b0) * r0, 0, Mth.sin(b0) * r0, u0, scroll + v, color, bottom);
            vertex(vc, pose, Mth.cos(b1) * r0, 0, Mth.sin(b1) * r0, u1, scroll + v, color, bottom);
            vertex(vc, pose, Mth.cos(b1) * r1, height, Mth.sin(b1) * r1, u1, scroll, color, top);
            vertex(vc, pose, Mth.cos(b0) * r1, height, Mth.sin(b0) * r1, u0, scroll, color, top);
        }
    }

    public static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static final RenderType SOLID = create("gyromancy_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader)).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));

    /** A ball that no light leaves. */
    public static void ball(MultiBufferSource buffers, PoseStack pose, float r, int color) {
        VertexConsumer vc = buffers.getBuffer(SOLID);
        int rings = 20, sides = 32;
        for (int i = 0; i < rings; i++)
            for (int j = 0; j < sides; j++)
                for (int k = 0; k < 4; k++) {
                    float a = Mth.PI * (i + (k == 1 || k == 2 ? 1 : 0)) / rings - Mth.HALF_PI, b = Mth.TWO_PI * (j + (k > 1 ? 1 : 0)) / sides;
                    vc.addVertex(pose.last(), Mth.cos(a) * Mth.cos(b) * r, Mth.sin(a) * r, Mth.cos(a) * Mth.sin(b) * r).setColor(0xFF000000 | color);
                }
    }

    /** A flat ring facing +Z, with its texture running around. */
    public static void ring(VertexConsumer vc, PoseStack pose, float inner, float outer, float turn, int inside, int outside, float alpha) {
        int sides = 48;
        for (int i = 0; i < sides; i++) {
            float a = Mth.TWO_PI * i / sides, b = Mth.TWO_PI * (i + 1) / sides, u = i * 8F / sides + turn, v = (i + 1) * 8F / sides + turn;
            vertex(vc, pose, Mth.cos(a) * inner, Mth.sin(a) * inner, 0, u, 0.9F, inside, alpha);
            vertex(vc, pose, Mth.cos(b) * inner, Mth.sin(b) * inner, 0, v, 0.9F, inside, alpha);
            vertex(vc, pose, Mth.cos(b) * outer, Mth.sin(b) * outer, 0, v, 0.1F, outside, 0);
            vertex(vc, pose, Mth.cos(a) * outer, Mth.sin(a) * outer, 0, u, 0.1F, outside, 0);
        }
    }

    private Glow() {
        super("", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {});
        throw new AssertionError();
    }
}
