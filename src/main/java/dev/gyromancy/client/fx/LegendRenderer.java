package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.GlowOptions.Look;
import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.LegendEntity;
import dev.gyromancy.spell.Legends;
import dev.gyromancy.world.Current;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the Legends. Each one is told by its age alone, so everyone sees the same thing at the same moment. */
public class LegendRenderer extends EntityRenderer<LegendEntity> {
    private static final int BRIGHT = 0xF000F0;
    /** Where the meteor comes from. */
    private static final Vec3 SKY = new Vec3(46, 130, 28);

    /** A piece of something that flies: of the meteor, or of the land on its way into the dark. */
    private record Piece(BlockState state, Vec3 at, float born, float spin) {}

    public LegendRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LegendEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = e.tickCount + partial, left = e.life() - time;
        Vec3 here = e.getPosition(partial);
        pose.pushPose();
        Entity owner = e.getOwner();
        Legend l = e.legend();
        if (owner != null && (l == Legend.SONIC_FLIGHT || l == Legend.APOTHEOSIS || l == Legend.COLOSSUS || l == Legend.THOUSAND_BLADES)) {
            Vec3 at = owner.getPosition(partial);
            pose.translate(at.x - here.x, at.y - here.y, at.z - here.z);
            here = at;
        }
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(here);
        switch (l) {
            case SKYFALL -> skyfall(e, pose, buffers, eye, time, left);
            case BLACK_HOLE -> hole(e, pose, buffers, eye, time, left);
            case SONIC_FLIGHT -> flight(owner, pose, buffers, eye, time, left, partial);
            case LAST_WORD -> scythe(e, pose, buffers, eye, time, left);
            case REWIND -> rewind(e, pose, buffers, eye, time, left);
            case HELD_BREATH -> breath(e, pose, buffers, eye, time, left);
            case APOTHEOSIS -> apotheosis(owner, pose, buffers, eye, time, left, partial);
            case COLOSSUS -> colossus(owner, pose, buffers, time);
            case THOUSAND_BLADES -> blades(e, pose, buffers, eye, time, left);
            case TEMPEST -> tempest(e, pose, buffers, eye, time, left);
            case GENESIS -> genesis(e, pose, buffers, eye, time, left);
            case GREAT_WHEEL -> wheel(e, pose, buffers, eye, time, left);
            default -> {}
        }
        pose.popPose();
    }

    // ------------------------------------------------------------------ brushes

    private static void flat(PoseStack pose, float height, Runnable draw) {
        pose.pushPose();
        pose.translate(0, height, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        draw.run();
        pose.popPose();
    }

    private org.joml.Quaternionf camera() {
        return entityRenderDispatcher.cameraOrientation();
    }

    private static void block(BlockState state, PoseStack pose, MultiBufferSource buffers, Vec3 at, float size, float spin) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static final ItemStack SWORD = new ItemStack(Items.GOLDEN_SWORD);

    /** A sword that points down. */
    static void sword(PoseStack pose, MultiBufferSource buffers, float size) {
        if (size < 0.02F)
            return;
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-135));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(SWORD, ItemDisplayContext.NONE, BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, Minecraft.getInstance().level, 0);
        pose.popPose();
    }

    private static boolean ownEyes(Entity owner) {
        Minecraft mc = Minecraft.getInstance();
        return owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    // ------------------------------------------------------------------ Skyfall

    private void skyfall(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float p = time / Legends.METEOR_LANDS;
        if (p < 1) {
            flat(pose, 0.08F, () -> {
                MagicCircle.draw(pose, buffers, 11 * Glow.ease(p * 3), 0xFF7A2A, 0xFFD27A, 0.9F, time * 2, Legend.SKYFALL.glyphs, p * 3);
                Glow.square(Glow.ink(buffers, Glow.GLOW), pose, 4 + 10 * p, 0x120400, 0.25F + 0.6F * p);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 13 * (1 - time % 12 / 12), 0xFF7A2A, time % 12 / 12);
            });
            Vec3 at = SKY.scale((1 - p) * (0.55F + 0.45F * (1 - p))).add(0, 2, 0), way = SKY.normalize();
            if (!(e.drawing instanceof List)) {
                List<Piece> rock = new ArrayList<>();
                RandomSource r = RandomSource.create(7);
                for (int i = 0; i < 90; i++) {
                    float y = 1 - (i + 0.5F) / 45, ring = Mth.sqrt(1 - y * y), a = i * 2.399963F;
                    int k = r.nextInt(10);
                    rock.add(new Piece((k < 4 ? Blocks.MAGMA_BLOCK : k < 7 ? Blocks.BLACKSTONE : k < 9 ? Blocks.GILDED_BLACKSTONE : Blocks.GOLD_ORE).defaultBlockState(), new Vec3(Mth.cos(a) * ring, y, Mth.sin(a) * ring).scale(3.1 + r.nextFloat() * 0.5), 0, r.nextFloat() * 90));
                }
                e.drawing = rock;
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            Vec3 look = eye.subtract(at);
            VertexConsumer line = Glow.add(buffers, Glow.LINE);
            for (int i = 0; i < 9; i++) {
                float a = i * 0.7F + time * 0.05F;
                Vec3 side = new Vec3(Mth.cos(a), 0, Mth.sin(a)).scale(1.6);
                Glow.ribbon(line, pose, side, way.scale(26 + 16 * Mth.sin(i * 2.3F + time * 0.6F)).add(side.scale(0.4)), look, 2.6F, 0.2F, i % 3 == 0 ? 0xFFE08A : i % 3 == 1 ? 0xFF7A2A : 0xD8381A, 0.75F, 0, 0, 1);
            }
            for (int i = 0; i < 7; i++)
                Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, way.scale(i * 3.4), camera(), 8.5F - i * 0.9F, i < 2 ? 0xFFC060 : 0xFF6A1F, 0.6F);
            pose.pushPose();
            pose.mulPose(Axis.of(new org.joml.Vector3f(0.5F, 0.2F, 0.8F).normalize()).rotationDegrees(time * 11));
            for (Object o : (List<?>) e.drawing) {
                Piece q = (Piece) o;
                block(q.state, pose, buffers, q.at, 1.5F, q.spin);
            }
            pose.popPose();
            Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, way.scale(-3.4), camera(), 6 + Mth.sin(time * 2) * 0.6F, 0xFFF0C0, 0.7F);
            pose.popPose();
            return;
        }
        float t = Mth.clamp((time - Legends.METEOR_LANDS) / 50, 0, 1);
        flat(pose, 0.4F, () -> {
            for (int i = 0; i < 3; i++) {
                float w = Mth.clamp(t * 1.8F - i * 0.18F, 0, 1);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 46 * Glow.ease(w), i == 1 ? 0xFFE08A : 0xFF7A2A, (1 - w) * (w > 0 ? 1 : 0));
            }
            Glow.square(Glow.ink(buffers, Glow.SHOCK), pose, 34 * Glow.ease(t * 1.3F), 0x3A2418, 0.6F * (1 - t));
        });
        Glow.bubble(Glow.add(buffers, Glow.STREAKS), pose, 24 * Glow.ease(t * 1.4F), eye, time * 0.02F, 0xFF7A2A, 0.8F * (1 - t), true, time * 0.05F);
        Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, new Vec3(0, 3, 0), camera(), 34 * (1 - t), 0xFFF0C0, Math.max(0, 1 - t * 2.4F));
        // Smoke that climbs into a column.
        for (int i = 0; i < 16; i++) {
            float rise = Mth.clamp(t * 1.4F - i * 0.03F, 0, 1);
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, new Vec3(Mth.sin(i * 2.4F) * (3 + rise * 5), 1 + rise * (5 + i * 1.5), Mth.cos(i * 2.4F) * (3 + rise * 5)), camera(), 4 + rise * 6, i % 3 == 0 ? 0x5A2A14 : 0x241A16, 0.6F * (1 - t));
        }
    }

    // ------------------------------------------------------------------ Black Hole

    @SuppressWarnings("unchecked")
    private void hole(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float r = Legends.HOLE * Glow.ease(Math.min(1, time / Legends.HOLE_GROWS)) * Mth.clamp((left - 2) / 9, 0, 1) + 0.05F;
        if (!(e.drawing instanceof List))
            e.drawing = new ArrayList<Piece>();
        List<Piece> pieces = (List<Piece>) e.drawing;
        RandomSource random = e.level().random;
        if (!Minecraft.getInstance().isPaused() && left > 26 && pieces.size() < 90)
            for (int i = 0; i < 3; i++) {
                // Whatever still stands at the edge of the wound is what flies.
                Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8 - 0.4, random.nextGaussian()).normalize();
                double far = Math.min(13, time * 0.085) + random.nextDouble() * 6;
                BlockState s = e.level().getBlockState(BlockPos.containing(e.position().add(way.scale(far))));
                if (!s.isAir() && !s.liquid())
                    pieces.add(new Piece(s, way.scale(far), time, random.nextFloat() * 360));
            }
        pieces.removeIf(p -> time - p.born > 26 || time < p.born);
        for (Piece p : pieces) {
            float u = (time - p.born) / 26, in = 1 - u * u;
            Vec3 at = p.at.scale(in).yRot(u * u * 6);
            if (at.length() > r)
                block(p.state, pose, buffers, at, 0.9F * (0.3F + 0.7F * in), p.spin + time * 14);
        }
        // Around it, the day goes out.
        Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, Vec3.ZERO, camera(), r * 4.2F, 0x05010C, 0.9F);
        Vec3 away = eye.normalize().scale(-r * 0.5);
        Glow.sprite(Glow.add(buffers, Glow.SHOCK), pose, away, camera(), r * 1.75F, 0xFFB36A, 0.9F);
        Glow.sprite(Glow.add(buffers, Glow.SHOCK), pose, away, camera(), r * 1.6F, 0xFFFFFF, 0.9F);
        Glow.ball(buffers, pose, r, 0x000000);
        // The ring of everything that is falling in.
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(14));
        pose.mulPose(Axis.XP.rotationDegrees(-82));
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(-time * (13 - i * 3)));
            Glow.ring(Glow.add(buffers, Glow.STREAKS), pose, r * (1.12F + i * 0.16F), r * (2.7F + i * 0.7F), i * 0.3F, i == 0 ? 0xFFF4D8 : i == 1 ? 0xFFA050 : 0xB04CFF, i == 2 ? 0x3A1080 : 0xFF5A1F, 0.95F - i * 0.15F);
            pose.popPose();
        }
        pose.popPose();
        if (left < 11) {
            float t = 1 - left / 11;
            Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, Vec3.ZERO, camera(), 26 * t, 0xD0B0FF, t);
        }
    }

    // ------------------------------------------------------------------ Sonic Flight

    private void flight(Entity owner, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left, float partial) {
        if (owner == null)
            return;
        Vec3 look = owner.getViewVector(partial);
        boolean own = ownEyes(owner);
        float middle = owner.getBbHeight() * 0.55F;
        pose.translate(0, middle, 0);
        Vec3 view = eye.add(0, -middle, 0);
        if (time < Legends.FLIGHT_WAITS) {
            float t = time / Legends.FLIGHT_WAITS;
            for (int i = 0; i < 4; i++) {
                float u = (t * 2 + i / 4F) % 1;
                pose.pushPose();
                Glow.face(pose, look);
                pose.translate(0, 0, -1.5F + u * 2);
                Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 5 * (1 - u) + 0.3F, 0xA8ECFF, u * t);
                pose.popPose();
            }
            return;
        }
        float t = time - Legends.FLIGHT_WAITS, out = Mth.clamp(left / 8, 0, 1);
        for (int i = 0; i < 6; i++) {
            float u = (t * 0.16F + i / 6F) % 1;
            pose.pushPose();
            Glow.face(pose, look);
            pose.translate(0, 0, own ? 14 - u * 22 : 2.5F - u * 16);
            Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 1.2F + u * 5.5F, i % 2 == 0 ? 0xA8ECFF : 0xFFFFFF, (1 - u) * (own ? 0.35F : 0.8F) * out);
            pose.popPose();
        }
        if (own)
            return;
        // Wings of light, feather by feather.
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look).normalize(), back = look.scale(-1);
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        float beat = Mth.sin(t * 0.5F) * 0.12F, open = Glow.ease(t / 8) * out;
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 8; i++) {
                float a = 0.15F + i * 0.16F + beat;
                Vec3 root = back.scale(0.25).add(side.scale(s * 0.2)).add(up.scale(0.35)), tip = root.add(side.scale(s * (4.6 - i * 0.38) * open)).add(back.scale((0.8 + i * 0.55) * open)).add(up.scale((1.3 - i * 0.42 + a) * open));
                Glow.ribbon(line, pose, root, tip, view, 0.32F, 0.02F, 0xA8ECFF, 0.9F, 0.15F, 0, 1);
                Glow.ribbon(line, pose, root, tip, view, 0.1F, 0.01F, 0xFFFFFF, 1, 0.3F, 0, 1);
            }
        Glow.ribbon(line, pose, Vec3.ZERO, back.scale(16), view, 0.9F, 0.05F, 0xA8ECFF, 0.7F * out, 0, 0, 1);
    }

    // ------------------------------------------------------------------ Last Word

    private void scythe(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float size = e.size(), in = Glow.ease(time / 14), out = Mth.clamp(left / 12, 0, 1), alpha = in * out;
        float yaw = (float) Mth.atan2(eye.x, eye.z);
        pose.translate(0, size * 0.55F, 0);
        flat(pose, -size * 0.5F, () -> {
            MagicCircle.draw(pose, buffers, size * 1.1F * in, 0xE0305A, 0x5A1028, alpha, -time * 1.5F, Legend.LAST_WORD.glyphs, time / 20);
            Glow.square(Glow.ink(buffers, Glow.GLOW), pose, size * 1.5F, 0x0A0206, 0.8F * alpha);
        });
        pose.mulPose(Axis.YP.rotation(yaw));
        // Behind the victim, a clock with one hand. It has three hours.
        pose.pushPose();
        pose.translate(0, size * 0.5F, -size * 0.8F);
        Glow.square(Glow.ink(buffers, Glow.GLOW), pose, size * 2.1F, 0x0A0206, 0.85F * alpha);
        Glow.square(Glow.add(buffers, Glow.CIRCLE), pose, size * 1.25F, 0xE0305A, 0.6F * alpha);
        float hour = Math.min(3, Mth.floor(time / 20) + Glow.ease(time % 20 / 6)) * -30 + 90;
        pose.mulPose(Axis.ZP.rotationDegrees(hour - 90));
        Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, size * 0.95, 0), new Vec3(0, 0, 50), 0.12F, 0.03F, 0xFFFFFF, alpha, alpha, 0, 1);
        pose.popPose();
        // The scythe rises with every toll, and falls once.
        float swing = Mth.clamp((time - Legends.SCYTHE_FALLS + 3) / 6, 0, 1), lift = Math.min(1, time / (Legends.SCYTHE_FALLS - 4F));
        pose.pushPose();
        pose.translate(size * 0.9F, size * 0.3F, size * 0.35F);
        pose.mulPose(Axis.ZP.rotationDegrees(-10 - 45 * lift + 165 * swing * swing));
        Vec3 view = new Vec3(0, 0, 40);
        float s = size * 1.15F;
        VertexConsumer ink = Glow.ink(buffers, Glow.LINE);
        Glow.ribbon(ink, pose, new Vec3(0, -s * 0.5, 0), new Vec3(0, s * 1.7, 0), view, 0.16F * s * 0.5F, 0.12F * s * 0.5F, 0x120810, alpha, alpha, 0, 1);
        Vec3[] arc = new Vec3[15];
        for (int i = 0; i < arc.length; i++) {
            float a = i / 14F * 1.9F;
            arc[i] = new Vec3(-Mth.sin(a) * s * 1.35F, s * 1.7F - (1 - Mth.cos(a)) * s * 0.75F, 0.02);
        }
        for (int i = 0; i + 1 < arc.length; i++) {
            float a = (1 - i / 14F) * s * 0.26F + 0.02F, b = (1 - (i + 1) / 14F) * s * 0.26F + 0.02F;
            Glow.ribbon(ink, pose, arc[i], arc[i + 1], view, a, b, 0x1A0A14, alpha, alpha, 0, 1);
        }
        VertexConsumer glow = Glow.add(buffers, Glow.LINE);
        for (int i = 0; i + 1 < arc.length; i++) {
            Vec3 edge = new Vec3(0, -(1 - i / 14F) * s * 0.17, 0.03), next = new Vec3(0, -(1 - (i + 1) / 14F) * s * 0.17, 0.03);
            Glow.ribbon(glow, pose, arc[i].add(edge), arc[i + 1].add(next), view, 0.13F, 0.13F, 0xE0305A, alpha, alpha, 0, 1);
            Glow.ribbon(glow, pose, arc[i].add(edge), arc[i + 1].add(next), view, 0.04F, 0.04F, 0xFFFFFF, alpha, alpha, 0, 1);
        }
        Glow.ribbon(glow, pose, new Vec3(0, -s * 0.5, 0.01), new Vec3(0, s * 1.7, 0.01), view, 0.05F, 0.05F, 0xE0305A, 0.6F * alpha, alpha, 0, 1);
        pose.popPose();
        if (swing > 0) {
            float t = Mth.clamp((time - Legends.SCYTHE_FALLS) / 14, 0, 1);
            pose.translate(0, 0, size * 0.4F);
            pose.mulPose(Axis.ZP.rotationDegrees(-28));
            pose.scale(1, 0.16F, 1);
            Glow.square(Glow.add(buffers, Glow.FLASH), pose, size * 5 * Glow.ease(swing), 0xFFFFFF, swing * (1 - t));
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, size * 6 * Glow.ease(swing), 0xE0305A, swing * (1 - t));
        }
    }

    // ------------------------------------------------------------------ Rewind and Held Breath

    private void rewind(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float out = Mth.clamp(left / 10, 0, 1), in = Glow.ease(time / 12);
        for (int i = 0; i < 5; i++) {
            int k = i;
            flat(pose, 0.06F + i * i * 1.3F, () -> MagicCircle.draw(pose, buffers, (9 - k * 1.5F) * in, k % 2 == 0 ? 0x9AD1C4 : 0xFFFFFF, 0x5FB8A8, 0.9F * out, -time * (7 + k * 5) * (k % 2 == 0 ? 1 : -0.6F), k == 0 ? Legend.REWIND.glyphs : List.of(), in * 2));
        }
        // Two hands run backwards over the ground.
        flat(pose, 0.1F, () -> {
            for (int i = 0; i < 2; i++) {
                float a = time * (i == 0 ? 0.55F : 0.1F);
                Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(Mth.cos(a), Mth.sin(a), 0).scale(i == 0 ? 8 : 5), new Vec3(0, 0, 50), 0.3F, 0.05F, 0xFFFFFF, out, out, 0, 1);
            }
        });
        float wave = time % 14 / 14;
        Glow.bubble(Glow.add(buffers, Glow.HEX), pose, e.size() * (1 - wave), eye, -time * 0.03F, 0x9AD1C4, 0.35F * wave * out, false, -time * 0.04F);
    }

    private void breath(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float r = e.size() * Glow.ease(time / 12) * Mth.clamp(left / 8, 0, 1);
        Glow.bubble(Glow.add(buffers, Glow.HEX), pose, r, eye, 0, 0xB9C6D8, time < 14 ? 0.8F : 0.18F, false, 0);
        if (time < 24)
            flat(pose, 0.1F, () -> Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 60 * Glow.ease(time / 24), 0xFFFFFF, 1 - time / 24));
        // The hand of a clock that has stopped.
        flat(pose, 0.05F, () -> MagicCircle.draw(pose, buffers, 5 * Glow.ease(time / 12), 0xB9C6D8, 0xFFFFFF, 0.7F * Mth.clamp(left / 10, 0, 1), Math.min(time, 12) * 9, Legend.HELD_BREATH.glyphs, time / 10));
    }

    // ------------------------------------------------------------------ Apotheosis and Colossus

    private void apotheosis(Entity owner, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left, float partial) {
        if (owner == null)
            return;
        float in = Glow.ease(time / 20), out = Mth.clamp(left / 20, 0, 1), h = owner.getBbHeight();
        flat(pose, 0.05F, () -> MagicCircle.draw(pose, buffers, 2.2F * in, 0xFFE28A, 0xFFFFFF, 0.8F * out, time * 2, Legend.APOTHEOSIS.glyphs, in));
        if (time < 50) {
            float t = time / 50;
            Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, 3 * (1 - t), 2 * (1 - t), 60, -time * 0.4F, time * 0.04F, 0xFFE28A, 1 - t, 0);
            flat(pose, 0.1F, () -> Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 26 * Glow.ease(t), 0xFFE28A, 1 - t));
        }
        if (ownEyes(owner))
            return;
        pose.mulPose(Axis.YP.rotationDegrees(-owner.getYRot()));
        pose.translate(0, h * 0.95F, -0.55F);
        Vec3 local = eye.yRot((float) Math.toRadians(owner.getYRot())).subtract(0, h * 0.95, -0.55);
        VertexConsumer line = Glow.add(buffers, Glow.LINE);
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24 + time * 0.01F, l = (i % 2 == 0 ? 2.6F : 1.7F) + Mth.sin(time * 0.1F + i * 1.7F) * 0.25F;
            Vec3 way = new Vec3(Mth.cos(a), Mth.sin(a), 0);
            Glow.ribbon(line, pose, way.scale(0.75), way.scale(l * in), local, 0.09F, 0.01F, i % 2 == 0 ? 0xFFE28A : 0xFFFFFF, 0.9F * out, 0, 0, 1);
        }
        pose.mulPose(Axis.ZP.rotationDegrees(time * 1.4F));
        Glow.square(Glow.add(buffers, Glow.CIRCLE), pose, 0.85F * in, 0xFFE28A, out);
        Glow.square(Glow.add(buffers, Glow.STAR), pose, 1.5F * in, 0xFFFFFF, 0.55F * out);
        Glow.square(Glow.add(buffers, Glow.GLOW), pose, 2.4F * in, 0xFFE28A, 0.5F * out);
    }

    private void colossus(Entity owner, PoseStack pose, MultiBufferSource buffers, float time) {
        if (owner == null || time > 60)
            return;
        float t = time / 60;
        flat(pose, 0.08F, () -> {
            MagicCircle.draw(pose, buffers, 9 * Glow.ease(t * 2), 0xC09468, 0xFFE0B0, 1 - t, time * 3, Legend.COLOSSUS.glyphs, t * 4);
            Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 18 * Glow.ease(t), 0xC09468, 1 - t);
        });
        Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, 5, 3, 14, -time * 0.1F, time * 0.02F, 0xC09468, 0.7F * (1 - t), 0);
    }

    // ------------------------------------------------------------------ Thousand Blades

    private void blades(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float in = Glow.ease(time / 24), out = Mth.clamp(left / 14, 0, 1);
        pose.pushPose();
        pose.translate(0, 23, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        MagicCircle.draw(pose, buffers, 17 * in, 0xFFF3B0, 0xFFC93C, out, time * 1.2F, Legend.THOUSAND_BLADES.glyphs, time / 20);
        MagicCircle.draw(pose, buffers, 9 * in, 0xFFFFFF, 0xFFF3B0, 0.8F * out, -time * 2.4F, List.of(), time / 20);
        pose.popPose();
        for (int ring = 0; ring < 2; ring++)
            for (int i = 0; i < 18; i++) {
                float a = i * Mth.TWO_PI / 18 + ring * 0.17F + time * (ring == 0 ? 0.012F : -0.009F), r = (e.size() - ring * 4.5F), drawn = Mth.clamp(time / 5 - i * 0.25F, 0, 1);
                pose.pushPose();
                pose.translate(Mth.cos(a) * r, 20 + ring * 2 + Mth.sin(time * 0.07F + i) * 0.4F, Mth.sin(a) * r);
                Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, Vec3.ZERO, camera(), 1.7F * drawn, 0xFFC93C, 0.45F * out);
                pose.mulPose(Axis.YP.rotationDegrees((float) -Math.toDegrees(a) + time * 2));
                sword(pose, buffers, 2.6F * drawn * out);
                pose.popPose();
            }
    }

    // ------------------------------------------------------------------ Tempest

    private void tempest(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float in = Glow.ease(time / 40) * Mth.clamp(left / 24, 0, 1);
        int floors = 11;
        for (int layer = 0; layer < 2; layer++)
            for (int i = 0; i < floors; i++) {
                float y = i * 2.6F, r = (1.3F + i * i * 0.085F + i * 0.35F) * in, next = (1.3F + (i + 1) * (i + 1) * 0.085F + (i + 1) * 0.35F) * in;
                pose.pushPose();
                pose.translate(Mth.sin(time * 0.09F + i * 0.5F) * i * 0.13F, y * in, Mth.cos(time * 0.07F + i * 0.5F) * i * 0.13F);
                if (layer == 0)
                    Glow.tube(Glow.ink(buffers, Glow.STREAKS), pose, r, next, 2.7F * in, time * 0.02F + i * 0.4F, -time * 0.09F + i * 0.2F, i % 2 == 0 ? 0x39414F : 0x566277, 0.95F, 0.95F);
                else
                    Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r * 1.06F, next * 1.06F, 2.7F * in, -time * 0.03F, -time * 0.14F, 0x8FB2FF, 0.3F, 0.3F);
                pose.popPose();
            }
        // A crown of cloud, and dust at its foot.
        for (int i = 0; i < 22; i++) {
            float a = i * 2.4F - time * 0.05F, r = (6 + i % 5 * 2.4F) * in;
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, new Vec3(Mth.cos(a) * r, 28 * in + i % 3, Mth.sin(a) * r), camera(), 6.5F * in, i % 2 == 0 ? 0x2C323E : 0x465064, 0.7F);
            if (i < 12)
                Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, new Vec3(Mth.cos(a * 2) * 3.4 * in, 0.8 + i % 3 * 0.5, Mth.sin(a * 2) * 3.4 * in), camera(), 2.2F * in, 0x7A6E5C, 0.55F);
        }
        float flash = Math.max(0, Mth.sin(time * 0.9F) * Mth.sin(time * 0.37F) - 0.55F) * 2;
        Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, new Vec3(Mth.sin(time) * 3, 27 * in, Mth.cos(time) * 3), camera(), 15, 0x8FB2FF, flash);
    }

    // ------------------------------------------------------------------ Genesis

    private void genesis(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float r = e.size() * Math.min(1, time / 160), out = Mth.clamp(left / 24, 0, 1);
        flat(pose, 0.12F, () -> {
            MagicCircle.draw(pose, buffers, 6 * Glow.ease(time / 16), 0x6FD94F, 0xFFF3B0, 0.9F * out, time * 2, Legend.GENESIS.glyphs, time / 16);
            MagicCircle.draw(pose, buffers, r * 1.02F, 0x6FD94F, 0x3FA2FF, 0.5F * out, -time * 0.4F, List.of(), 1);
        });
        Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r, r * 1.02F, 4.5F, time * 0.03F, time * 0.006F, 0x6FD94F, 0.85F * out, 0);
        Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, r * 0.985F, r * 0.99F, 2.2F, time * 0.05F, -time * 0.009F, 0xFFF3B0, 0.8F * out, 0);
        Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, 1.6F, 1, 40, -time * 0.2F, time * 0.03F, 0xBFFFA0, 0.8F * out, 0);
        RandomSource random = e.level().random;
        if (!Minecraft.getInstance().isPaused() && left > 26)
            for (int i = 0; i < 6; i++) {
                float a = random.nextFloat() * Mth.TWO_PI;
                e.level().addParticle(new GlowOptions(Look.LEAF, i % 3 == 0 ? 0xFF8FB8 : i % 3 == 1 ? 0x6FD94F : 0xFFF3B0, 0.22F, 40), e.getX() + Mth.cos(a) * r, e.getY() + 0.5 + random.nextFloat() * 2, e.getZ() + Mth.sin(a) * r, 0, 0.06, 0);
            }
    }

    // ------------------------------------------------------------------ The Great Wheel

    private void wheel(LegendEntity e, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time, float left) {
        float open = Glow.ease(time / Legends.WHEEL_OPENS), out = Mth.clamp(left / 14, 0, 1);
        pose.pushPose();
        pose.translate(0, Legends.WHEEL_HEIGHT, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        for (int i = 0; i < 6; i++) {
            float mine = Mth.clamp(open * 6 - i * 0.8F, 0, 1);
            pose.pushPose();
            pose.translate(0, 0, i * 1.5F);
            MagicCircle.draw(pose, buffers, e.size() * (1 - i * 0.14F) * mine, Current.PURE[i].color, 0xFFF4D8, 0.95F * out * mine, time * (1 + i * 0.7F) * (i % 2 == 0 ? 1 : -1), i == 5 ? Legend.GREAT_WHEEL.glyphs : List.of(), mine);
            pose.popPose();
        }
        Glow.square(Glow.add(buffers, Glow.GLOW), pose, 26 * open, 0xFFF4D8, 0.6F * out);
        pose.popPose();
        float beam = Mth.clamp((time - Legends.WHEEL_OPENS) / 5, 0, 1) * Mth.clamp((left - 10) / 6, 0, 1);
        if (beam <= 0) {
            // First a thin line, to say where.
            Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, Legends.WHEEL_HEIGHT, 0), eye, 0.12F, 0.12F, 0xFFF4D8, open * out, open * out, 0, 1);
            return;
        }
        float w = 5.2F * beam * (1 + 0.05F * Mth.sin(time * 2.7F)), h = Legends.WHEEL_HEIGHT + 10;
        pose.pushPose();
        pose.translate(0, -10, 0);
        Vec3 view = eye.add(0, 10, 0);
        for (int i = 0; i < 6; i++)
            Glow.tube(Glow.add(buffers, Glow.STREAKS), pose, w * (1 - i * 0.1F), w * (1 - i * 0.1F), h, time * (0.35F + i * 0.07F), time * 0.03F * (i % 2 == 0 ? 1 : -1), Current.PURE[i].color, 0.75F, 0.75F);
        Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, h, 0), view, w * 1.5F, w * 1.5F, 0xFFF4D8, 0.8F, 0.8F, 0.5F, 0.5F);
        Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, Vec3.ZERO, new Vec3(0, h, 0), view, w * 0.8F, w * 0.8F, 0xFFFFFF, 1, 1, 0.5F, 0.5F);
        pose.popPose();
        flat(pose, 0.3F, () -> {
            float u = time % 9 / 9;
            Glow.square(Glow.add(buffers, Glow.SHOCK), pose, 6 + 14 * u, 0xFFF4D8, 1 - u);
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, 14, 0xFFE9A8, 0.8F);
        });
        Glow.sprite(Glow.add(buffers, Glow.FLASH), pose, new Vec3(0, 1, 0), camera(), 12 + Mth.sin(time * 3), 0xFFFFFF, 0.9F);
        RandomSource random = e.level().random;
        if (!Minecraft.getInstance().isPaused())
            for (int i = 0; i < 6; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                e.level().addParticle(new GlowOptions(i % 2 == 0 ? Look.EMBER : Look.SPARK, i % 2 == 0 ? 0xFFB347 : 0xFFF4D8, 0.35F, 30), e.getX() + Math.cos(a) * 5, e.getY() + 0.5, e.getZ() + Math.sin(a) * 5, Math.cos(a) * 0.4, 0.4 + random.nextDouble() * 0.4, Math.sin(a) * 0.4);
            }
    }

    @Override
    public boolean shouldRender(LegendEntity e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(LegendEntity e) {
        return Glow.GLOW;
    }
}
