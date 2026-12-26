package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.client.fx.Deferred;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.wand.PartItem;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The parts float above the stand and wind into each other as they are screwed together. */
public class SingingStandRenderer extends KineticBlockEntityRenderer<SingingStandBlockEntity> {
    public SingingStandRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(SingingStandBlockEntity stand, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!Deferred.put(stand, pose, (p, b) -> paint(stand, partial, p, b, light, overlay)))
            paint(stand, partial, pose, buffers, light, overlay);
    }

    private void paint(SingingStandBlockEntity stand, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var state = stand.getBlockState();
        float angle = getAngleForBe(stand, stand.getBlockPos(), Direction.Axis.Y);
        kineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN), stand, Direction.Axis.Y, angle, light)
                .renderInto(pose, buffers.getBuffer(RenderType.solid()));

        float tight = Mth.lerp(partial, stand.tightBefore, stand.tight), gap = 1 - Mth.clamp(tight, 0, 1), degrees = (float) Math.toDegrees(angle);
        // In the world, the ring is painted after everything solid, see StandRing.onRender. A Ponder scene paints it here.
        if (stand.getLevel() == net.minecraft.client.Minecraft.getInstance().level)
            StandRing.SEEN.add(stand);
        else
            StandRing.draw(stand, partial, pose, buffers);
        if (!stand.other.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 1.3 + 0.03 * Mth.sin(stand.getLevel().getGameTime() * 0.08F), 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
            pose.scale(0.8F, 0.8F, 0.8F);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(stand.other, net.minecraft.world.item.ItemDisplayContext.FIXED, light, overlay, pose, buffers, stand.getLevel(), 0);
            pose.popPose();
        }
        if (stand.gear.isEmpty())
            return;
        pose.pushPose();
        pose.translate(0, 1.42F + 0.03F * Mth.sin(stand.getLevel().getGameTime() * 0.08F), 0);
        if (stand.getSpeed() != 0 && gap > 0.01F) {
            pose.pushPose();
            pose.translate(0.5, -0.46, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(degrees));
            Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, 0.62F, 0xC79BFF, 0.7F);
            pose.popPose();
        }
        part(stand.handle, "handle", degrees * 0.4F - gap * 540, 0, pose, buffers, light, overlay);
        part(stand.gear, "gear", degrees, gap * 0.22F, pose, buffers, light, overlay);
        part(stand.jewel, "jewel", degrees * 0.4F + gap * 540, gap * 0.6F, pose, buffers, 0xF000F0, overlay);
        pose.popPose();
    }

    private static void part(ItemStack stack, String kind, float turn, float up, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof PartItem item))
            return;
        pose.pushPose();
        pose.translate(0.5, up, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.scale(0.8F, 0.8F, 0.8F);
        pose.translate(-0.5, 0, -0.5);
        WandRenderer.part(WandRenderer.model(item.part, kind), stack, pose, buffers, light, overlay);
        pose.popPose();
    }
}
