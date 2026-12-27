package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring.Problem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.GlowOptions.Look;
import dev.gyromancy.net.Payloads;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

/** Short effects sent by the server: they appear, move for less than two seconds, and vanish. */
public final class Fx {
    private static final List<Fx> ALIVE = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final int LIMIT = 220;

    private static List<BlockPos> revealed = List.of();
    private static List<Integer> revealedColors = List.of();
    private static int revealLeft;

    private final Payloads.Fx d;
    private final long seed = RANDOM.nextLong();
    private int age;

    private Fx(Payloads.Fx data) {
        d = data;
    }

    public static void add(Payloads.Fx data) {
        if (ALIVE.size() >= LIMIT)
            ALIVE.removeFirst();
        Fx fx = new Fx(data);
        ALIVE.add(fx);
        fx.burstOfParticles();
    }

    public static void reveal(Payloads.Reveal r) {
        revealed = r.blocks();
        revealedColors = r.colors();
        revealLeft = r.ticks();
    }

    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ALIVE.clear();
            revealLeft = 0;
        }
        if (mc.level == null || mc.isPaused())
            return;
        for (Iterator<Fx> it = ALIVE.iterator(); it.hasNext(); ) {
            Fx fx = it.next();
            if (++fx.age > fx.d.ticks())
                it.remove();
        }
        if (revealLeft > 0)
            revealLeft--;
    }

    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ALIVE.isEmpty() && revealLeft <= 0)
            return;
        Minecraft mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        for (Fx fx : ALIVE) {
            pose.pushPose();
            pose.translate(fx.d.a().x - eye.x, fx.d.a().y - eye.y, fx.d.a().z - eye.z);
            fx.render(pose, buffers, eye.subtract(fx.d.a()), event.getCamera().rotation(), fx.age + partial);
            pose.popPose();
        }
        if (revealLeft > 0)
            renderRevealed(pose, buffers, eye, partial);
        buffers.endBatch();
    }

    // ------------------------------------------------------------------ particles

    public static Look look(Glyph g) {
        return switch (g) {
            case FLAME, EXPLODE -> Look.EMBER;
            case MEND, GROW, YIELD -> Look.LEAF;
            case FROST -> Look.FLAKE;
            case WATER, PARCH -> Look.DROP;
            case BREAK, GENERATE, SLAM, CONDENSE, STRIP, SHIELD -> Look.SHARD;
            case WITHER, SHADE, VEIL, SILENCE, IMPLODE -> Look.SMOKE;
            default -> Look.SPARK;
        };
    }

    private void puff(ClientLevel level, int n, double speed, float size) {
        Glyph g = d.glyphs().stream().filter(Glyph::isEffect).findFirst().orElse(null);
        Look look = g == null ? Look.SPARK : look(g);
        for (int i = 0; i < n; i++) {
            Vec3 v = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).normalize().scale(speed * (0.4 + RANDOM.nextDouble()));
            level.addParticle(new GlowOptions(i % 3 == 0 ? Look.MOTE : look, i % 2 == 0 ? d.color() : d.second(), size * (0.7F + RANDOM.nextFloat() * 0.6F),
                    14 + RANDOM.nextInt(14)), d.a().x, d.a().y, d.a().z, v.x, v.y, v.z);
        }
    }

    private void burstOfParticles() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;
        switch (d.kind()) {
            case CAST -> puff(level, 8, 0.05, 0.07F);
            case FAIL -> {
                for (int i = 0; i < 8; i++)
                    level.addParticle(new GlowOptions(Look.SMOKE, 0x8A8494, 0.12F, 22), d.a().x + RANDOM.nextGaussian() * 0.3, d.a().y + RANDOM.nextGaussian() * 0.3,
                            d.a().z + RANDOM.nextGaussian() * 0.3, 0, 0.01, 0);
            }
            case IMPACT -> puff(level, 16, 0.16, 0.13F);
            case BURST -> puff(level, 50, 0.32, 0.16F);
            case PILLAR -> puff(level, 60, 0.4, 0.2F);
            case BLINK -> puff(level, 26, 0.10, 0.12F);
            case BEAM -> {
                Vec3 way = d.b().subtract(d.a());
                int n = Math.min(60, (int) (way.length() * 2.2));
                Glyph g = d.glyphs().stream().filter(Glyph::isEffect).findFirst().orElse(Glyph.LIGHT);
                for (int i = 0; i < n; i++) {
                    Vec3 p = d.a().add(way.scale(RANDOM.nextDouble()));
                    level.addParticle(new GlowOptions(look(g), i % 2 == 0 ? d.color() : d.second(), 0.1F, 16 + RANDOM.nextInt(10)), p.x, p.y, p.z,
                            RANDOM.nextGaussian() * 0.025, RANDOM.nextGaussian() * 0.025, RANDOM.nextGaussian() * 0.025);
                }
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ drawing

    private void render(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Quaternionf camera, float time) {
        float t = Mth.clamp(time / d.ticks(), 0, 1), fade = 1 - t * t * t, turn = d.sunwise() ? 1 : -1;
        switch (d.kind()) {
            case CAST -> {
                Glow.face(pose, d.b().scale(-1));
                float grow = Glow.ease(time / 5) * (1 + t * 0.25F);
                MagicCircle.draw(pose, buffers, d.size() * grow, d.color(), d.second(), fade, turn * (40 * Glow.ease(t) + time * 5), d.glyphs(), time / 5);
                Glow.square(Glow.add(buffers, Glow.FLASH), pose, d.size() * 1.6F * (1 - t), d.second(), Math.max(0, 1 - time / 6));
            }
            case FAIL -> fail(pose, buffers, time, t, turn);
            case BEAM -> beam(pose, buffers, eye, camera, time, t);
            case BURST -> {
                float r = d.size() * Glow.ease(t);
                Glow.bubble(Glow.add(buffers, Glow.HEX), pose, r, eye, time * 0.05F * turn, d.color(), 0.75F * (1 - t), false, time * 0.04F);
                Glow.bubble(Glow.add(buffers, Glow.STREAKS), pose, r * 0.8F, eye, -time * 0.08F, d.second(), 0.5F * (1 - t), false, time * 0.1F);
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, r * 1.35F, d.second(), 1 - t);
                Glow.square(Glow.ink(buffers, Glow.SHOCK), pose, r * 1.3F, Glyph.mix(d.color(), 0xFFFFFF, 0.4F), 0.5F * (1 - t));
                pose.popPose();
                Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, Vec3.ZERO, camera, d.size() * 1.3F * (1 - t), d.second(), Math.max(0, 1 - t * 2.4F));
            }
            case AREA -> {
                Glow.face(pose, d.b());
                float grow = Glow.ease(time / 7);
                MagicCircle.draw(pose, buffers, d.size() * grow * 1.08F, d.color(), d.second(), fade, turn * (time * 4 + 60 * Glow.ease(t)), d.glyphs(), time / 8);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, d.size() * 1.25F * Glow.ease(t * 1.3F), d.second(), 1 - t);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, d.size() * grow, d.size() * grow * 1.06F, 0.4F + 1.5F * Glow.ease(t), time * 0.05F, time * 0.02F * turn,
                        d.color(), 0.55F * (1 - t), 0);
            }
            case ARC -> arc(pose, buffers, eye, time, t);
            case IMPACT -> {
                Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, Vec3.ZERO, camera, d.size() * (1.5F - t), d.second(), Math.max(0, 1 - t * 1.8F));
                Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, Vec3.ZERO, camera, d.size() * 1.3F, d.color(), 0.7F * (1 - t));
                Glow.face(pose, d.b());
                pose.translate(0, 0, 0.04);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, d.size() * 1.3F * Glow.ease(t), d.color(), 1 - t);
                if (!d.glyphs().isEmpty())
                    MagicCircle.draw(pose, buffers, d.size() * 0.8F * Glow.ease(time / 4), d.color(), d.second(), fade * 0.9F, turn * time * 9, d.glyphs(), 1);
            }
            case WARNING -> {
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.translate(0, 0, 0.03);
                MagicCircle.draw(pose, buffers, d.size() * (1.5F - 0.45F * Glow.ease(t)), d.color(), d.second(), Math.min(1, time / 5), turn * time * (3 + 6 * t), d.glyphs(), t * 1.6F);
                pose.popPose();
                for (int i = 0; i < 4; i++) {
                    float a = Mth.clamp(t * 5 - i, 0, 1);
                    pose.pushPose();
                    pose.translate(0, 5 + i * 3.2F, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-90));
                    MagicCircle.draw(pose, buffers, d.size() * (0.55F + i * 0.22F) * Glow.ease(a), d.color(), d.second(), a * 0.9F, turn * time * (i % 2 == 0 ? 7 : -7), List.of(), 1);
                    pose.popPose();
                }
            }
            case PILLAR -> {
                float w = d.size() * (0.25F + 0.75F * Glow.ease(time / 4)) * (1 - t * t * 0.7F), h = 26;
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, w * 0.9F, w * 0.7F, h, -time * 0.45F, time * 0.05F, d.color(), 0.9F * fade, 0);
                Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, w * 0.55F, w * 0.4F, h, -time * 0.7F, -time * 0.09F, d.second(), fade, 0);
                Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, h, 0), eye, w * 0.95F, w * 0.6F, d.color(), 0.8F * fade, 0, 0, 1);
                Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, h, 0), eye, w * 0.45F, w * 0.25F, 0xFFFFFF, fade, 0, 0, 1);
                Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, new Vec3(0, 0.4, 0), camera, d.size() * 2.4F * (1 - t), d.second(), Math.max(0, 1 - t * 1.5F));
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.translate(0, 0, 0.05);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, d.size() * 3 * Glow.ease(t), d.second(), 1 - t);
                MagicCircle.draw(pose, buffers, d.size() * (1.05F + t * 0.4F), d.color(), d.second(), fade, turn * time * 12, d.glyphs(), 1);
            }
            case BLADE -> blade(pose, buffers, eye, time);
            case BLINK -> {
                float h = d.size() * 1.15F, thin = 0.55F * (1 - Glow.ease(t)) + 0.05F;
                Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, new Vec3(0, -0.2, 0), new Vec3(0, h + t * 2, 0), eye, thin, thin * 0.6F, d.color(), 0.9F * (1 - t), 0.4F * (1 - t), 0, 1);
                for (int strand = 0; strand < 2; strand++) {
                    Vec3 last = null;
                    for (int i = 0; i <= 14; i++) {
                        float k = i / 14F, a = k * 9 + time * 0.55F + strand * Mth.PI, r = 0.62F * (1 - t * 0.6F);
                        Vec3 p = new Vec3(Mth.cos(a) * r, k * h, Mth.sin(a) * r);
                        if (last != null)
                            Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, last, p, eye, 0.07F, 0.07F, strand == 0 ? d.color() : d.second(), 1 - t, 1 - t, 0, 1);
                        last = p;
                    }
                }
                for (int i = 0; i < 3; i++) {
                    pose.pushPose();
                    pose.translate(0, h * (i + 0.2F) / 3 + t * 0.6F, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-90));
                    Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, 0.75F * (1 - t * 0.5F), d.color(), 0.8F * (1 - t));
                    pose.popPose();
                }
            }
        }
    }

    /** A sword falls from the sky and stays in the ground for a moment. */
    private void blade(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time) {
        Vec3 way = d.b().subtract(d.a());
        float fallen = Math.min(1, time / 7), left = Mth.clamp((d.ticks() - time) / 8, 0, 1);
        Vec3 tip = way.scale(fallen * fallen);
        if (fallen < 1)
            Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, tip.add(way.normalize().scale(-6)), tip, eye, 0.05F, 0.5F, d.color(), 0, 0.9F, 0, 1);
        else
            Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, tip, tip.add(0, 5 * left, 0), eye, 0.35F * left, 0.05F, d.color(), 0.7F * left, 0, 0, 1);
        pose.pushPose();
        pose.translate(tip.x, tip.y + 0.9, tip.z);
        pose.mulPose(Axis.YP.rotationDegrees(seed % 360));
        LegendRenderer.sword(pose, buffers, 2.4F * left);
        pose.popPose();
    }

    private void beam(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Quaternionf camera, float time, float t) {
        Vec3 end = d.b().subtract(d.a());
        float length = (float) end.length(), w = d.size() * (time < 2 ? time / 2 : 1) * (1 - t * t), pulse = 1 + 0.18F * Mth.sin(time * 2.2F);
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        Glow.ribbon(line, pose, Vec3.ZERO, end, eye, w * 3.4F * pulse, w * 3.4F * pulse, d.color(), 0.55F, 0.55F, 0, 1);
        Glow.ribbon(line, pose, Vec3.ZERO, end, eye, w * 1.7F, w * 1.7F, d.color(), 1, 1, 0, 1);
        Glow.ribbon(line, pose, Vec3.ZERO, end, eye, w * 0.8F, w * 0.8F, 0xFFFFFF, 1, 1, 0, 1);
        // Two strands wind around the ray, in the direction of the spell.
        Vec3 dir = end.normalize(), side = dir.cross(Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(dir);
        int steps = Math.min(90, (int) (length * 4));
        for (int strand = 0; strand < 2; strand++) {
            Vec3 last = null;
            for (int i = 0; i <= steps; i++) {
                float along = length * i / Math.max(1, steps), a = along * 2.1F - time * 0.8F * (d.sunwise() ? 1 : -1) + strand * Mth.PI;
                Vec3 p = dir.scale(along).add(side.scale(Mth.cos(a) * w * 1.9F)).add(up.scale(Mth.sin(a) * w * 1.9F));
                if (last != null)
                    Glow.ribbon(line, pose, last, p, eye, w * 0.45F, w * 0.45F, d.second(), 0.9F * (1 - t), 0.9F * (1 - t), 0, 1);
                last = p;
            }
        }
        for (float along = 1.2F; along < length; along += 3.2F) {
            float a = Mth.clamp(time * 1.4F - along * 0.16F, 0, 1);
            pose.pushPose();
            Vec3 p = dir.scale(along);
            pose.translate(p.x, p.y, p.z);
            Glow.face(pose, dir);
            pose.mulPose(Axis.ZN.rotationDegrees(time * 11 * (d.sunwise() ? 1 : -1)));
            Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, w * 3.2F * a * (1 + t), d.second(), 0.9F * (1 - t));
            pose.popPose();
        }
        Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, Vec3.ZERO, camera, w * 5, d.second(), 1 - t);
        Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, end, camera, w * 8, d.second(), 1 - t);
    }

    private void arc(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float t) {
        Vec3 end = d.b().subtract(d.a());
        RandomSource r = RandomSource.create(seed + (int) time / 2);
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        int steps = Mth.clamp((int) (end.length() * 1.6), 5, 26);
        double jag = Math.min(0.55, end.length() * 0.09);
        float alpha = (1 - t) * (r.nextFloat() * 0.3F + 0.7F), w = d.size();
        Vec3 last = Vec3.ZERO;
        for (int i = 1; i <= steps; i++) {
            Vec3 p = end.scale(i / (double) steps);
            if (i < steps)
                p = p.add((r.nextDouble() - 0.5) * 2 * jag, (r.nextDouble() - 0.5) * 2 * jag, (r.nextDouble() - 0.5) * 2 * jag);
            Glow.ribbon(line, pose, last, p, eye, w * 3.2F, w * 3.2F, d.color(), 0.7F * alpha, 0.7F * alpha, 0, 1);
            Glow.ribbon(line, pose, last, p, eye, w, w, 0xFFFFFF, alpha, alpha, 0, 1);
            if (r.nextInt(4) == 0) {
                Vec3 q = p.add((r.nextDouble() - 0.5) * 2.2 * jag * 2, (r.nextDouble() - 0.7) * 2.2 * jag * 2, (r.nextDouble() - 0.5) * 2.2 * jag * 2);
                Glow.ribbon(line, pose, p, q, eye, w * 1.4F, 0.01F, d.color(), alpha, 0, 0, 1);
            }
            last = p;
        }
    }

    /** Each mistake has its own look. Second is the number of the problem, and a hundred times the place of the glyph that causes it, counted from one. */
    private void fail(PoseStack pose, MultiBufferSource buffers, float time, float t, float turn) {
        Problem p = Problem.values()[Math.floorMod(d.second(), 100) % Problem.values().length];
        int culprit = d.second() / 100 - 1;
        Glow.face(pose, d.b().scale(-1));
        float grow = Glow.ease(time / 4), alpha = 1 - t * t;
        int grey = Glyph.mix(d.color(), 0x8A8494, 0.35F + 0.5F * t);
        switch (p) {
            case NOTHING, EMPTY, NO_TARGET -> {
                // The ring can't hold together: its glyphs drift apart and fall.
                Glow.square(Glow.ink(buffers, Glow.SMALL_CIRCLE), pose, d.size() * grow, grey, alpha * 0.6F * (1 - t));
                scatter(pose, buffers, grow, alpha, t, -1);
            }
            case STRAIN, CHAIN_TOO_LONG -> {
                // It shakes, reddens and cracks.
                float shake = 0.05F * t;
                pose.translate(Mth.sin(time * 9) * shake, Mth.cos(time * 11) * shake, 0);
                int red = Glyph.mix(d.color(), 0xFF2A1A, Math.min(1, t * 2));
                MagicCircle.draw(pose, buffers, d.size() * grow * (1 + t * 0.12F), red, red, alpha, turn * time * 2, d.glyphs(), 1);
                RandomSource r = RandomSource.create(seed);
                VertexConsumer line = Glow.ink(buffers, Glow.LINE);
                for (int i = 0; i < 6; i++) {
                    float a = r.nextFloat() * Mth.TWO_PI, l = d.size() * Math.min(1, t * 2.5F);
                    Vec3 q = new Vec3(Mth.cos(a) * l, Mth.sin(a) * l, 0.03);
                    Glow.ribbon(line, pose, new Vec3(0, 0, 0.03), q, new Vec3(0, 0, 5), 0.03F, 0.008F, 0x1A0808, alpha, alpha, 0, 1);
                }
            }
            default -> {
                // One glyph spins loose, out of its slot.
                MagicCircle.draw(pose, buffers, d.size() * grow, grey, grey, alpha * 0.8F, turn * time * 2 * (1 - t), List.of(), 1);
                scatter(pose, buffers, grow, alpha, t, Math.clamp(culprit, 0, Math.max(0, d.glyphs().size() - 1)));
            }
        }
    }

    /** Draws the glyphs of a broken ring. Only one of them falls, or all when loose is -1. */
    private void scatter(PoseStack pose, MultiBufferSource buffers, float grow, float alpha, float t, int loose) {
        int n = d.glyphs().size();
        for (int i = 0; i < n; i++) {
            Glyph g = d.glyphs().get(i);
            float a = Mth.TWO_PI * (i + 0.5F) / n, gone = loose < 0 || loose == i ? t : 0, r = d.size() * 0.735F * (1 + gone * 1.1F) * grow;
            pose.pushPose();
            pose.translate(Mth.sin(a) * r, Mth.cos(a) * r - gone * gone * 0.9F, 0.03F);
            pose.mulPose(Axis.ZN.rotationDegrees((float) Math.toDegrees(a) + gone * 420 * (i % 2 == 0 ? 1 : -1)));
            Glow.glyph(buffers, pose, g, d.size() * 0.16F, loose == i ? 0xFF4A3A : Glyph.mix(g.color, 0x8A8494, 0.3F), alpha, 1);
            pose.popPose();
        }
    }

    private static void renderRevealed(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float partial) {
        float alpha = Math.min(1, revealLeft / 30F) * (0.65F + 0.25F * Mth.sin((revealLeft - partial) * 0.2F));
        VertexConsumer glow = Glow.xray(buffers, Glow.GLOW);
        Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        for (int i = 0; i < revealed.size(); i++) {
            Vec3 at = revealed.get(i).getCenter().subtract(eye);
            Glow.sprite(glow, pose, at, camera, 0.75F, revealedColors.get(i), alpha);
        }
    }
}
