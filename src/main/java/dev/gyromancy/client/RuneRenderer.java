package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.wand.RuneItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A rune in the hand or in a slot: a stone plate with its glyph shining on both sides. */
public class RuneRenderer extends BlockEntityWithoutLevelRenderer {
    static final ModelResourceLocation PLATE = ModelResourceLocation.standalone(Gyromancy.id("item/rune_plate"));
    private static RuneRenderer instance;

    private RuneRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static RuneRenderer get() {
        if (instance == null)
            instance = new RuneRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        WandRenderer.part(PLATE, stack, pose, buffers, light, overlay);
        Glyph glyph = RuneItem.glyph(stack);
        int color = glyph.isEffect() ? glyph.color : glyph.kind.color;
        for (int s = 0; s < 2; s++) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(s * 180));
            pose.translate(0, 0, 0.09F);
            Glow.glyph(buffers, pose, glyph, 0.27F, color, 1, 1);
            pose.popPose();
        }
    }
}
