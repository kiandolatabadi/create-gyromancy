package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.client.fx.Deferred;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.spell.Strike;
import java.util.List;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Builds a spell wheel from arms, a rim and rune plates, and turns it with its shaft. Runes of the wrong direction stay dark. */
public class WheelRenderer extends KineticBlockEntityRenderer<SpellHubBlockEntity> {
    public WheelRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static ModelResourceLocation model(String part, String metal) {
        return ModelResourceLocation.standalone(Gyromancy.id("block/wheel_" + part + "_" + metal));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (SpellHubBlock.Size size : SpellHubBlock.Size.values())
            for (String part : new String[] {"core", "beam", "plate"})
                event.register(model(part, size.metal));
        event.register(RuneRenderer.PLATE);
    }

    @Override
    protected void renderSafe(SpellHubBlockEntity hub, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!Deferred.put(hub, pose, (p, b) -> paint(hub, partial, p, b, light, overlay)))
            paint(hub, partial, pose, buffers, light, overlay);
    }

    private void paint(SpellHubBlockEntity hub, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        SpellHubBlock.Size size = hub.size();
        Direction.Axis axis = hub.getBlockState().getValue(SpellHubBlock.AXIS);
        renderRotatingBuffer(hub, CachedBuffers.block(KINETIC_BLOCK, shaft(axis)), pose, buffers.getBuffer(RenderType.solid()), light);

        BlockPos pos = hub.getBlockPos();
        float r = size.radius, step = 360F / (size.runes + 1), angle = (float) Math.toDegrees(getAngleForBe(hub, pos, axis));
        List<Glyph> runes = hub.runes();
        boolean turning = hub.getSpeed() != 0, sunwise = hub.sunwise();
        Reading reading = turning && !runes.isEmpty() ? hub.reading() : null;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // From here the wheel faces +Z, the positive end of its axis.
        if (axis == Direction.Axis.X)
            pose.mulPose(Axis.YP.rotationDegrees(90));
        else if (axis == Direction.Axis.Y)
            pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(angle));

        part("core", size, pose, buffers, light, overlay);
        for (int i = 0; i <= size.runes; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * step));
            if (i > 0) {                                                         // place 0 is the gap where reading starts
                pose.pushPose();
                pose.scale(1, r, 1);
                part("beam", size, pose, buffers, light, overlay);
                pose.popPose();
                if (i <= runes.size())
                    plate(runes.get(i - 1), size, r, pose, buffers, light, overlay, turning, sunwise);
            }
            if (i > 0 && i < size.runes) {                                       // the rim, open at the gap
                float half = step / 2;
                pose.mulPose(Axis.ZP.rotationDegrees(half));
                float side = 2 * r * Mth.sin(half * Mth.DEG_TO_RAD);
                pose.translate(side / 2, r * Mth.cos(half * Mth.DEG_TO_RAD), 0);
                pose.mulPose(Axis.ZP.rotationDegrees(90));
                pose.scale(0.8F, side, 0.8F);
                part("beam", size, pose, buffers, light, overlay);
            }
            pose.popPose();
        }
        if (reading != null && reading.works()) {
            int color = Strike.color(reading.turns().getFirst().allEffects());
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(0, 0, s * 0.02F);
                Glow.square(Glow.add(buffers, Glow.CIRCLE), pose, r * 0.82F, color, 0.5F);
                Glow.square(Glow.add(buffers, Glow.GLOW), pose, r * 1.3F, color, 0.12F);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static void part(String part, SpellHubBlock.Size size, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        WandRenderer.part(model(part, size.metal), ItemStack.EMPTY, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void plate(Glyph glyph, SpellHubBlock.Size size, float r, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean turning, boolean sunwise) {
        boolean awake = true;
        pose.pushPose();
        pose.translate(0, r, 0);
        part("plate", size, pose, buffers, light, overlay);
        int color = glyph.isEffect() ? glyph.color : glyph.kind.color;
        for (int s = 0; s < 2; s++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(s * 180));
            pose.translate(0, 0, 0.105F);
            Glow.glyph(buffers, pose, glyph, 0.2F, color, !turning ? 0.75F : awake ? 1 : 0.28F, 1);
            pose.popPose();
        }
        pose.popPose();
    }

    /** The body of the Keeper is a wheel twice as large as any that can be built. */
    public static void keeper(PoseStack pose, MultiBufferSource buffers, int light, float r) {
        SpellHubBlock.Size size = SpellHubBlock.Size.STURDY;
        int n = 8;
        pose.pushPose();
        pose.scale(2.4F, 2.4F, 2.4F);
        part("core", size, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        pose.popPose();
        for (int i = 0; i < n; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(-i * 360F / n));
            pose.pushPose();
            pose.scale(1.6F, r, 1.6F);
            part("beam", size, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
            pose.pushPose();
            pose.translate(0, r, 0);
            pose.scale(1.9F, 1.9F, 1.9F);
            part("plate", size, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
            float half = 180F / n, side = 2 * r * Mth.sin(half * Mth.DEG_TO_RAD);
            pose.mulPose(Axis.ZP.rotationDegrees(half));
            pose.translate(side / 2, r * Mth.cos(half * Mth.DEG_TO_RAD), 0);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.scale(1.3F, side, 1.3F);
            part("beam", size, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(SpellHubBlockEntity hub) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(SpellHubBlockEntity hub) {
        return new AABB(hub.getBlockPos()).inflate(3);
    }
}
