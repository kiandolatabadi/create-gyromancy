package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.spell.SpellZone;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Draws the shapes that stay: aura, wall, trail, rain, orbit, dome, and the pool left by Linger. */
public class ZoneRenderer extends EntityRenderer<SpellZone> {
    public ZoneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpellZone zone, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity owner = zone.getOwner();
        Glyph shape = zone.shape();
        Vec3 here = zone.getPosition(partial);
        pose.pushPose();
        if (owner != null && (shape == Glyph.AURA || shape == Glyph.ORBIT)) {
            // Follow the owner exactly, not a tick late.
            Vec3 at = owner.getPosition(partial);
            pose.translate(at.x - here.x, at.y - here.y, at.z - here.z);
            here = at;
        }
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(here);
        float time = zone.tickCount + partial, in = Glow.ease(time / 10), out = Mth.clamp((zone.life() - time) / 12, 0, 1), turn = zone.sunwise() ? 1 : -1;
        float r = zone.size() * in, alpha = out;
        int color = zone.color(), second = zone.second();
        switch (shape) {
            case AURA -> {
                ground(pose, buffers, r, color, second, 0.85F * alpha, turn * time * 2.4F, zone.glyphs(), time / 12);
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r * 0.98F, r * 1.04F, 1.9F, time * 0.035F, turn * time * 0.012F, color, 0.42F * alpha, 0);
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r * 0.9F, r * 0.96F, 1.1F, time * 0.05F, -turn * time * 0.02F, second, 0.30F * alpha, 0);
                float beat = time % 20 / 20;
                flat(pose, 0.05F);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, r * 1.05F * Glow.ease(beat), second, 0.55F * (1 - beat) * alpha);
                pose.popPose();
            }
            case DOME -> {
                Glow.bubble(Glow.add(buffers, Glow.HEX), pose, r, eye, turn * time * 0.004F, color, 0.70F * alpha, true, time * 0.003F);
                Glow.bubble(Glow.add(buffers, Glow.STREAKS), pose, r * 1.01F, eye, -turn * time * 0.01F, second, 0.35F * alpha, true, time * 0.02F);
                ground(pose, buffers, r * 1.03F, color, second, 0.9F * alpha, turn * time * 1.6F, zone.glyphs(), time / 12);
                pose.pushPose();
                pose.translate(0, r * 1.005F, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                MagicCircle.draw(pose, buffers, r * 0.32F, second, color, 0.8F * alpha, -turn * time * 4, List.of(), 1);
                pose.popPose();
            }
            case WALL -> wall(zone, pose, buffers, eye, time, in, alpha, turn, color, second);
            case RAIN -> rain(zone, pose, buffers, eye, time, r, alpha, turn, color, second);
            case ORBIT -> orbit(zone, pose, buffers, eye, partial, r, alpha, turn, color, second);
            case TRAIL -> trail(zone, pose, buffers, here, eye, time, alpha, color, second);
            default -> {
                ground(pose, buffers, r, color, second, 0.9F * alpha, turn * time * 3, zone.glyphs(), 1);
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r * 0.95F, r * 0.8F, 0.8F, time * 0.04F, turn * time * 0.02F, color, 0.5F * alpha, 0);
            }
        }
        pose.popPose();
        particles(zone, here, r);
    }

    private static void flat(PoseStack pose, float height) {
        pose.pushPose();
        pose.translate(0, height, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
    }

    private static void ground(PoseStack pose, MultiBufferSource buffers, float r, int color, int second, float alpha, float spin, List<Glyph> glyphs, float drawn) {
        flat(pose, 0.04F);
        MagicCircle.draw(pose, buffers, r, color, second, alpha, spin, glyphs, drawn);
        pose.popPose();
    }

    private void wall(SpellZone zone, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float in, float alpha, float turn, int color, int second) {
        float w = zone.size(), h = SpellZone.WALL_HEIGHT * in;
        pose.pushPose();
        pose.mulPose(Axis.YN.rotationDegrees(zone.getYRot()));
        for (int layer = 0; layer < 2; layer++) {
            var vc = Glow.add(buffers, layer == 0 ? Glow.HEX : Glow.STREAKS);
            float s = layer == 0 ? time * 0.006F : time * 0.04F, u = layer == 0 ? w * 1.1F : w * 1.6F, v = layer == 0 ? h * 0.9F : h * 0.6F, z = layer * 0.05F;
            int c = layer == 0 ? color : second;
            Glow.vertex(vc, pose, -w, 0, z, 0, s + v, c, 0.75F * alpha);
            Glow.vertex(vc, pose, w, 0, z, u, s + v, c, 0.75F * alpha);
            Glow.vertex(vc, pose, w, h, z, u, s, c, layer == 0 ? 0.35F * alpha : 0);
            Glow.vertex(vc, pose, -w, h, z, 0, s, c, layer == 0 ? 0.35F * alpha : 0);
        }
        Vec3 local = eye.yRot((float) Math.toRadians(zone.getYRot()));
        var line = Glow.add(buffers, Glow.LINE);
        Vec3[] frame = {new Vec3(-w, 0, 0), new Vec3(-w, h, 0), new Vec3(w, h, 0), new Vec3(w, 0, 0), new Vec3(-w, 0, 0)};
        for (int i = 0; i < 4; i++) {
            Glow.ribbon(line, pose, frame[i], frame[i + 1], local, 0.16F, 0.16F, color, 0.8F * alpha, 0.8F * alpha, 0, 1);
            Glow.ribbon(line, pose, frame[i], frame[i + 1], local, 0.05F, 0.05F, 0xFFFFFF, alpha, alpha, 0, 1);
        }
        pose.translate(0, h * 0.52F, 0.02F);
        MagicCircle.draw(pose, buffers, h * 0.36F, color, second, 0.9F * alpha, turn * time * 3, zone.glyphs(), time / 10);
        pose.popPose();
    }

    private void rain(SpellZone zone, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float r, float alpha, float turn, int color, int second) {
        pose.pushPose();
        pose.translate(0, 7.2F, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        MagicCircle.draw(pose, buffers, r * 1.08F, color, second, 0.95F * alpha, -turn * time * 2, zone.glyphs(), time / 14);
        pose.popPose();
        flat(pose, 0.04F);
        Glow.square(Glow.add(buffers, Glow.SHOCK), pose, r * 1.1F, color, 0.35F * alpha);
        VertexConsumer glow = Glow.add(buffers, Glow.GLOW);
        Glow.square(glow, pose, r * 1.2F, color, 0.22F * alpha);
        pose.popPose();
        // The same drops as on the server: each one lands exactly where the spell acts.
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        int now = zone.tickCount * 2;
        float partial = time - zone.tickCount;
        for (int n = Math.max(0, now - 14); n < now + 16; n++) {
            float left = (n / 2F - zone.tickCount - partial) / 8;              // 1 up high, 0 on the ground
            Vec3 at = SpellZone.drop(n, r);
            if (left > 0 && left <= 1) {
                double y = left * 7;
                Glow.ribbon(line, pose, new Vec3(at.x, y, at.z), new Vec3(at.x, Math.min(7.1, y + 1.5), at.z), eye, 0.07F, 0.01F, n % 3 == 0 ? second : color, alpha, 0, 0, 1);
                Glow.ribbon(line, pose, new Vec3(at.x, y, at.z), new Vec3(at.x, Math.min(7.1, y + 0.6), at.z), eye, 0.03F, 0.01F, 0xFFFFFF, alpha, 0, 0, 1);
            } else if (left <= 0) {
                float gone = Math.min(1, -left);
                pose.pushPose();
                pose.translate(at.x, 0.06, at.z);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 0.2F + gone * 0.7F, color, (1 - gone) * 0.8F * alpha);
                pose.popPose();
                line = Glow.add(buffers, Glow.LINE);
            }
        }
    }

    private void orbit(SpellZone zone, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float partial, float r, float alpha, float turn, int color, int second) {
        float in = r / Math.max(0.01F, zone.size());
        var camera = entityRenderDispatcher.cameraOrientation();
        flat(pose, 0.98F);
        Glow.square(Glow.add(buffers, Glow.CIRCLE), pose, r * 1.02F, color, 0.22F * alpha);
        pose.popPose();
        for (int i = 0; i < zone.orbs(); i++) {
            VertexConsumer line = Glow.add(buffers, Glow.LINE);
            Vec3 last = zone.orb(i, partial).multiply(in, 1, in);
            Vec3 orb = last;
            for (int k = 1; k <= 12; k++) {
                Vec3 p = zone.orb(i, partial - k * 0.7F).multiply(in, 1, in);
                float a = 1 - (k - 1) / 12F, b = 1 - k / 12F;
                Glow.ribbon(line, pose, last, p, eye, 0.24F * a, 0.24F * b, color, 0.8F * a * alpha, 0.8F * b * alpha, 0, 1);
                Glow.ribbon(line, pose, last, p, eye, 0.09F * a, 0.09F * b, 0xFFFFFF, a * alpha, b * alpha, 0, 1);
                last = p;
            }
            Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, orb, camera, 0.75F, color, 0.75F * alpha);
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, orb, camera, 0.32F, second, alpha);
            Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, orb, camera, 0.28F, 0xFFFFFF, alpha);
            Glyph inside = zone.glyphs().size() == 1 ? zone.glyphs().getFirst() : null;
            if (inside == Glyph.BREAK || inside == Glyph.FROST || inside == Glyph.GROW) {
                // Saws, snowflakes or leaves: each ring turns its own.
                pose.pushPose();
                pose.translate(orb.x, inside == Glyph.FROST ? 0.06 : orb.y, orb.z);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.ZP.rotationDegrees((zone.tickCount + partial) * (inside == Glyph.BREAK ? 46 : 6) * turn));
                Glow.square(Glow.ink(buffers, inside == Glyph.BREAK ? Glow.STAR : Glow.HEX), pose, inside == Glyph.BREAK ? 0.8F : 1.1F, second, 0.85F * alpha);
                Glow.square(Glow.add(buffers, inside == Glyph.BREAK ? Glow.STAR : Glow.HEX), pose, inside == Glyph.BREAK ? 0.95F : 1.2F, color, 0.8F * alpha);
                pose.popPose();
            }
            if (!zone.glyphs().isEmpty()) {
                pose.pushPose();
                pose.translate(orb.x, orb.y + 0.5, orb.z);
                pose.mulPose(camera);
                Glyph g = zone.glyphs().get(i % zone.glyphs().size());
                Glow.glyph(buffers, pose, g, 0.13F, g.color, 0.9F * alpha, 1);
                pose.popPose();
            }
        }
    }

    private void trail(SpellZone zone, PoseStack pose, MultiBufferSource buffers, Vec3 here, Vec3 eye, float time, float alpha, int color, int second) {
        List<Vec3> steps = zone.footsteps;
        int n = steps.size();
        VertexConsumer streaks = Glow.add(buffers, Glow.STREAKS);
        for (int i = 0; i + 1 < n; i++) {
            float a = (1 - i / 120F) * alpha, b = (1 - (i + 1) / 120F) * alpha;
            Vec3 p = steps.get(i).subtract(here), q = steps.get(i + 1).subtract(here);
            Vec3 side = q.subtract(p).cross(new Vec3(0, 1, 0)).normalize().scale(0.55);
            float h = 0.5F + 0.2F * Mth.sin(i * 0.7F + time * 0.2F);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 ps = p.add(side.scale(s)), qs = q.add(side.scale(s));
                Glow.vertex(streaks, pose, (float) ps.x, (float) ps.y + 0.03F, (float) ps.z, i * 0.2F, time * 0.05F + 0.4F, color, 0.7F * a);
                Glow.vertex(streaks, pose, (float) qs.x, (float) qs.y + 0.03F, (float) qs.z, i * 0.2F + 0.2F, time * 0.05F + 0.4F, color, 0.7F * b);
                Glow.vertex(streaks, pose, (float) qs.x, (float) qs.y + h, (float) qs.z, i * 0.2F + 0.2F, time * 0.05F, second, 0);
                Glow.vertex(streaks, pose, (float) ps.x, (float) ps.y + h, (float) ps.z, i * 0.2F, time * 0.05F, second, 0);
            }
        }
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        for (int i = 0; i + 1 < n; i++) {
            float a = (1 - i / 120F) * alpha, b = (1 - (i + 1) / 120F) * alpha;
            Vec3 up = new Vec3(0, 0.05, 0);
            Glow.ribbon(line, pose, steps.get(i).subtract(here).add(up), steps.get(i + 1).subtract(here).add(up), eye, 0.5F, 0.5F, color, 0.35F * a, 0.35F * b, 0, 1);
        }
        for (int i = 3; i < n && !zone.glyphs().isEmpty(); i += 6) {
            Vec3 p = steps.get(i).subtract(here);
            Glyph g = zone.glyphs().get(i / 6 % zone.glyphs().size());
            pose.pushPose();
            pose.translate(p.x, p.y + 0.06, p.z);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            Glow.glyph(buffers, pose, g, 0.26F, g.color, 0.8F * alpha * (1 - i / 120F), 1);
            pose.popPose();
        }
    }

    private static void particles(SpellZone zone, Vec3 here, float r) {
        RandomSource random = zone.level().random;
        if (Minecraft.getInstance().isPaused() || random.nextFloat() > 0.5F)
            return;
        Glyph g = zone.glyphs().isEmpty() ? Glyph.LIGHT : zone.glyphs().get(random.nextInt(zone.glyphs().size()));
        float a = random.nextFloat() * Mth.TWO_PI, d = r * Mth.sqrt(random.nextFloat());
        zone.level().addParticle(new GlowOptions(Fx.look(g), g.color, 0.11F, 26), here.x + Mth.cos(a) * d, here.y + 0.1 + random.nextFloat(), here.z + Mth.sin(a) * d,
                0, 0.03, 0);
    }

    @Override
    public boolean shouldRender(SpellZone zone, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SpellZone zone) {
        return Glow.GLOW;
    }
}
