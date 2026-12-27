package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.spell.SpectralDragon;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/** The shape of the Ender Dragon, made of light, at about half its size. */
public class DragonRenderer extends EntityRenderer<SpectralDragon> {
    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon.png"),
            EYES = ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon_eyes.png");
    private static final float SIZE = 0.6F;
    private final EnderDragonRenderer.DragonModel model;

    /** A dragon that isn't in the world: the model asks it where its neck and its tail have been. */
    private static final class Puppet {
        final EnderDragon dragon;
        int seen = -1;

        Puppet(SpectralDragon of) {
            dragon = new EnderDragon(EntityType.ENDER_DRAGON, of.level());
        }

        void follow(SpectralDragon of) {
            if (seen == of.tickCount)
                return;
            boolean first = seen < 0;
            seen = of.tickCount;
            float speed = (float) of.getDeltaMovement().length();
            dragon.oFlapTime = dragon.flapTime;
            dragon.flapTime += of.getDeltaMovement().y < -0.35 ? 0.03F : 0.055F + speed * 0.03F;
            dragon.tickCount = of.tickCount;
            dragon.posPointer = first ? 0 : dragon.posPointer + 1 & 63;
            for (int i = first ? 0 : dragon.posPointer; i <= (first ? 63 : dragon.posPointer); i++) {
                dragon.positions[i][0] = of.getYRot() + 180;
                dragon.positions[i][1] = of.getY();
            }
        }
    }

    public DragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.6F;
        model = new EnderDragonRenderer.DragonModel(context.bakeLayer(ModelLayers.ENDER_DRAGON));
    }

    @Override
    public void render(SpectralDragon entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(entity.drawing instanceof Puppet))
            entity.drawing = new Puppet(entity);
        Puppet puppet = (Puppet) entity.drawing;
        puppet.follow(entity);
        EnderDragon d = puppet.dragon;
        float in = Glow.ease((entity.tickCount + partial) / 16), time = entity.tickCount + partial;
        pose.pushPose();
        pose.scale(SIZE * in, SIZE * in, SIZE * in);
        pose.mulPose(Axis.YP.rotationDegrees(-(float) d.getLatencyPos(7, partial)[0]));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.clamp((float) (d.getLatencyPos(5, partial)[1] - d.getLatencyPos(10, partial)[1]) * 6, -45, 45)));
        pose.translate(0, 0, 1);
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        model.prepareMobModel(d, 0, 0, partial);
        int body = FastColor.ARGB32.color(215, 178, 120, 255);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentCull(SKIN)), 0xF000F0, OverlayTexture.NO_OVERLAY, body);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.energySwirl(SKIN, time * 0.004F % 1, time * 0.01F % 1)), 0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, 90, 40, 150));
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(EYES)), 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SpectralDragon dragon) {
        return SKIN;
    }
}
