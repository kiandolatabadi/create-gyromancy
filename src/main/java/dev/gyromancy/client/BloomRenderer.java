package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.block.CouplingBlock;
import dev.gyromancy.block.CouplingBlockEntity;
import dev.gyromancy.client.fx.Deferred;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.world.Current;
import java.util.Collections;
import java.util.List;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Quaternionf;

/**
 * A bloom is alive. Asleep, it is a bud. Beside a current it opens as far as the current reaches it, leans towards it,
 * and drinks it through threads of light, while its heart beats with the speed of the shaft.
 */
final class BloomRenderer extends KineticBlockEntityRenderer<CouplingBlockEntity> {
    private static final int PETALS = 6;
    private static final float PIXEL = 1 / 16F;
    private static final ModelResourceLocation HEART = model("bloom_heart"), SHARD = model("bloom_shard");
    private static final ModelResourceLocation[] PETAL = {model("bloom_petal_andesite"), model("bloom_petal_copper")}, TIP = {model("bloom_tip_andesite"), model("bloom_tip_copper")};

    BloomRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(Gyromancy.id("block/" + name));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(HEART);
        event.register(SHARD);
        for (int i = 0; i < 2; i++) {
            event.register(PETAL[i]);
            event.register(TIP[i]);
        }
    }

    @Override
    protected void renderSafe(CouplingBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!Deferred.put(be, pose, (p, b) -> paint(be, partial, p, b, light)))
            paint(be, partial, pose, buffers, light);
    }

    private void paint(CouplingBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var state = be.getBlockState();
        Direction facing = state.getValue(CouplingBlock.FACING);
        int metal = state.getBlock() instanceof CouplingBlock c && c.copper ? 1 : 0;
        standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, facing), be, light).renderInto(pose, buffers.getBuffer(RenderType.solid()));

        float now = be.getLevel().getGameTime() % 1000000 + partial, open = Mth.clamp(Mth.lerp(partial, be.openBefore, be.open), 0, 1);
        float wake = Mth.clamp(open * 3, 0, 1), speed = be.getSpeed();
        boolean strained = be.isOverStressed();
        int own = be.tint != null ? be.tint.color : 0xB48CF0;
        int color = be.braid.isEmpty() ? own : Glyph.mix(be.braid.color((int) (now / 30)), be.braid.color((int) (now / 30) + 1), now / 30 % 1);
        // Two beats close together, then a rest, faster when the shaft is.
        float beat = now * (0.012F + Math.min(128, Math.abs(speed)) * 0.0009F) % 1, pulse = wake * (bump(beat, 0.08F) + 0.6F * bump(beat, 0.24F));
        Vec3 up = Vec3.atLowerCornerOf(facing.getOpposite().getNormal()), lean = be.leanBefore.lerp(be.lean, partial);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Vec3 axis = up.cross(lean);
        float angle = (float) Math.atan2(axis.length(), up.dot(lean) + 0.35);
        if (axis.lengthSqr() > 1.0E-4)
            pose.mulPose(new Quaternionf().rotateAxis(Math.min(0.36F, angle) * wake, axis.normalize().toVector3f()));
        Glow.face(pose, up);

        int glowing = Math.max(light, wake > 0.2F ? 0xC000C0 : 0);
        for (int i = 0; i < PETALS; i++) {
            float sway = 2.2F * Mth.sin(now * 0.055F + i * 1.9F) * (0.4F + 0.6F * open) + (strained ? 3.5F * Mth.sin(now * 2.1F + i * 2.4F) : 0);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 360F / PETALS));
            pose.translate(0, 4.7F * PIXEL, 0.4F * PIXEL);
            pose.mulPose(Axis.XN.rotationDegrees(Mth.lerp(open, -10, 58) + sway));
            solid(PETAL[metal], pose, buffers, light);
            pose.translate(0, 0, 4.9F * PIXEL);
            pose.mulPose(Axis.XN.rotationDegrees(Mth.lerp(open, -34, 24) + sway * 0.8F));
            solid(TIP[metal], pose, buffers, light);
            pose.popPose();
        }
        // The crown of crystals turns with the shaft.
        float turn = -now * speed * 0.15F;
        for (int i = 0; i < PETALS; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees((i + 0.5F) * 360F / PETALS + turn));
            pose.translate(0, 2.7F * PIXEL, 0.2F * PIXEL);
            pose.mulPose(Axis.XN.rotationDegrees(Mth.lerp(open, -14, 30)));
            pose.scale(1, 1, 0.85F + 0.2F * open);
            tinted(SHARD, Glyph.mix(own, color, wake), pose, buffers, glowing);
            pose.popPose();
        }
        Vec3 heart = new Vec3(0, 0, Mth.lerp(open, 1.5F, 5) * PIXEL);
        pose.pushPose();
        pose.translate(heart.x, heart.y, heart.z);
        pose.mulPose(Axis.ZP.rotationDegrees(-turn * 0.5F));
        float size = 0.8F + 0.25F * open + 0.16F * pulse;
        pose.scale(size, size, size);
        tinted(HEART, Glyph.mix(color, 0xFFFFFF, 0.25F + 0.3F * pulse), pose, buffers, wake > 0.2F ? 0xF000F0 : light);
        pose.popPose();
        if (wake > 0.02F) {
            pose.pushPose();
            pose.translate(0, 0, heart.z + 1.5F * PIXEL);
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.5F + 0.2F * open + 0.12F * pulse, color, wake * (0.4F + 0.35F * pulse));
            pose.mulPose(Axis.ZP.rotationDegrees(turn * 0.4F));
            Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, 0.24F + 0.34F * open, color, 0.55F * open);
            pose.popPose();
        }
        pose.popPose();
        if (wake > 0.05F && be.source() != null)
            threads(be, now, up, heart.z, wake, pose, buffers);
    }

    private static float bump(float t, float at) {
        float d = (t - at) / 0.07F;
        return (float) Math.exp(-d * d);
    }

    /** What it drinks comes from the line in three threads that wind around each other. A copper one that pours sends them back. */
    private static void threads(CouplingBlockEntity be, float now, Vec3 up, double high, float wake, PoseStack pose, MultiBufferSource buffers) {
        Vec3 from = be.source().subtract(Vec3.atLowerCornerOf(be.getBlockPos())), to = new Vec3(0.5, 0.5, 0.5).add(up.scale(high + 0.05)), bend = to.add(up.scale(0.9));
        double far = from.distanceTo(to);
        if (far < 0.7 || be.sending() && be.getSpeed() == 0)
            return;
        int n = Mth.clamp((int) (far * 5), 8, 32);
        Vec3[] points = new Vec3[n + 1];
        float[] strength = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            points[i] = from.scale(u * u).add(bend.scale(2 * u * t)).add(to.scale(t * t)).add(0, 0.05 * Math.sin(now * 0.08 + t * 5) * u, 0);
            strength[i] = wake * (float) Math.min(1, t * 5) * (0.35F + 0.45F * (float) t);
        }
        List<Current> runs = be.braid.pures();
        if (runs.isEmpty())
            return;
        if (runs.size() < 3)
            runs = runs.size() == 1 ? Collections.nCopies(3, runs.getFirst()) : List.of(runs.get(0), runs.get(1), runs.get(0));
        float rpm = (be.sending() ? -1 : 1) * Math.max(24, Math.abs(be.getSpeed())), step = (float) (far / n / 2.5);
        Vec3 eye = Renderers.eye(be);
        LensView.braid(Glow.ink(buffers, Glow.LINE), pose, points, runs, eye, now, rpm, 0.055F, strength, 0, step);
        LensView.braid(Glow.add(buffers, Glow.STREAKS), pose, points, runs, eye, now, rpm, 0.075F, strength, 0, step);
    }

    private static void solid(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        WandRenderer.part(model, ItemStack.EMPTY, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static final RandomSource RANDOM = RandomSource.create(42);

    /** A pale model painted in one colour. */
    private static void tinted(ModelResourceLocation id, int color, PoseStack pose, MultiBufferSource buffers, int light) {
        var model = Minecraft.getInstance().getModelManager().getModel(id);
        var paint = buffers.getBuffer(Sheets.cutoutBlockSheet());
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        for (BakedQuad quad : model.getQuads(null, null, RANDOM, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null))
            paint.putBulkData(pose.last(), quad, r, g, b, 1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
