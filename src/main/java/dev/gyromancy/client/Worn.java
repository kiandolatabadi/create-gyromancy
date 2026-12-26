package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.client.fx.MagicCircle;
import dev.gyromancy.entity.Keeper;
import dev.gyromancy.item.ChargePackItem;
import dev.gyromancy.item.HaloItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The charge pack on the back, and the halo of the Keeper behind the head. */
final class Worn extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private Worn(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static void add(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins())
            if (event.getSkin(skin) instanceof PlayerRenderer renderer)
                renderer.addLayer(new Worn(renderer));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount, float partial, float age, float yaw, float pitch) {
        ItemStack back = player.getItemBySlot(EquipmentSlot.CHEST);
        if (back.getItem() instanceof ChargePackItem) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, 0.36, 0.26);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.scale(0.72F, 0.72F, 0.72F);
            Minecraft.getInstance().getItemRenderer().renderStatic(back, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, player.level(), 0);
            pose.popPose();
        }
        if (HaloItem.isWorn(player)) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            pose.translate(0, -0.42, 0.42);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            MagicCircle.draw(pose, buffers, 0.62F, 0xFFD27A, 0xC79BFF, 0.95F, age * 1.4F, Keeper.WHEEL, 1);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            MagicCircle.draw(pose, buffers, 0.62F, 0xFFD27A, 0xC79BFF, 0.95F, -age * 1.4F, Keeper.WHEEL, 1);
            pose.popPose();
        }
    }
}
