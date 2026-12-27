package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.spell.SpellBolt;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A bright core with two small gears around it, and a tapering ribbon behind. */
public class BoltRenderer extends EntityRenderer<SpellBolt> {
    public BoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpellBolt bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 here = bolt.getPosition(partial), eye = entityRenderDispatcher.camera.getPosition().subtract(here), move = bolt.getDeltaMovement();
        int color = bolt.color(), second = bolt.second();
        float time = bolt.tickCount + partial, size = 0.17F * (0.6F + 0.4F * bolt.size()) * Math.min(1, 0.4F + time * 0.3F), turn = bolt.sunwise() ? 1 : -1;
        var camera = entityRenderDispatcher.cameraOrientation();
        pose.pushPose();
        pose.translate(0, bolt.getBbHeight() / 2, 0);

        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        Vec3 last = Vec3.ZERO;
        List<Vec3> trail = bolt.trail;
        for (int i = 0; i < trail.size(); i++) {
            Vec3 p = trail.get(i).subtract(here);
            float a = 1 - i / 12F, b = 1 - (i + 1) / 12F;
            Glow.ribbon(line, pose, last, p, eye, size * 2.1F * a, size * 2.1F * b, color, 0.75F * a, 0.75F * b, 0, 1);
            Glow.ribbon(line, pose, last, p, eye, size * 0.85F * a, size * 0.85F * b, Glyph.mix(second, 0xFFFFFF, 0.5F), a, b, 0, 1);
            last = p;
        }
        Glyph inside = bolt.glyphs().size() == 1 ? bolt.glyphs().getFirst() : null;
        if (inside == Glyph.PULL && bolt.getOwner() != null) {
            // A chain, back to whoever threw it.
            Vec3 hand = bolt.getOwner().getPosition(partial).add(0, 1.1, 0).subtract(here);
            int links = Mth.clamp((int) (hand.length() * 2), 2, 90);
            for (int i = 0; i < links; i += 2)
                Glow.ribbon(line, pose, hand.scale(i / (double) links), hand.scale((i + 1.2) / links), eye, 0.05F, 0.05F, i % 4 == 0 ? 0xFFFFFF : color, 0.95F, 0.95F, 0, 1);
        }
        if (inside == Glyph.SLAM) {
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, Vec3.ZERO, camera, size * 4.6F, 0x1C1613, 1);
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, new Vec3(0, size * 0.6, 0), camera, size * 2, 0x8A7560, 0.8F);
        }
        if (inside == Glyph.FLAME)
            for (int i = 0; i < 5; i++)
                Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, move.scale(-0.22 * i).add(Mth.sin(time * 1.9F + i * 2) * 0.09, Mth.cos(time * 2.3F + i) * 0.09, 0), camera, size * (4 - i * 0.6F), i % 2 == 0 ? 0xFF7A1F : 0xFFC93C, 0.6F);
        if (inside == Glyph.BREAK || inside == Glyph.FROST) {
            pose.pushPose();
            Glow.face(pose, move.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : move);
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0, 0, size * (3 - i * 1.7F));
                pose.mulPose(Axis.ZP.rotationDegrees((time * 40 + i * 22) * turn));
                Glow.square(Glow.add(buffers, inside == Glyph.BREAK ? Glow.STAR : Glow.HEX), pose, size * (1.2F + i * 1.1F), i % 2 == 0 ? color : 0xFFFFFF, 0.85F);
                pose.popPose();
            }
            pose.popPose();
        }
        Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, Vec3.ZERO, camera, size * 5.2F, color, 0.75F);
        Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, Vec3.ZERO, camera, size * 2.2F, second, 0.95F);
        Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, Vec3.ZERO, camera, size * 1.9F, 0xFFFFFF, 1);
        Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, Vec3.ZERO, camera, size * (4.2F + Mth.sin(time * 1.7F) * 0.8F), second, 0.8F);

        pose.pushPose();
        Glow.face(pose, move.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : move);
        pose.mulPose(Axis.ZN.rotationDegrees(time * 24 * turn));
        Glow.square(Glow.ink(buffers, Glow.SMALL_CIRCLE), pose, size * 2.6F, Glyph.mix(color, 0xFFFFFF, 0.3F), 0.8F);
        Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, size * 2.6F, color, 0.9F);
        pose.translate(0, 0, -size * 1.6F);
        pose.mulPose(Axis.ZP.rotationDegrees(time * 44 * turn));
        Glow.square(Glow.add(buffers, Glow.SMALL_STAR), pose, size * 1.7F, second, 0.9F);
        pose.popPose();
        pose.popPose();

        if (!net.minecraft.client.Minecraft.getInstance().isPaused() && bolt.level().random.nextFloat() < 0.6F) {
            Glyph g = bolt.glyphs().isEmpty() ? Glyph.LIGHT : bolt.glyphs().get(bolt.level().random.nextInt(bolt.glyphs().size()));
            Vec3 p = here.subtract(move.scale(bolt.level().random.nextDouble() + 0.6)).offsetRandom(bolt.level().random, 0.25F);
            if (bolt.tickCount > 1)
                bolt.level().addParticle(new GlowOptions(Fx.look(g), g.color, 0.12F, 14), p.x, p.y + 0.15, p.z, move.x * 0.05, move.y * 0.05, move.z * 0.05);
        }
    }

    @Override
    public boolean shouldRender(SpellBolt bolt, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBolt bolt) {
        return Glow.GLOW;
    }
}
