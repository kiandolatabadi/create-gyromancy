package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.spell.Strike;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Draws a wand from its real parts. The gear turns with the circle you draw, and the jewel glows in the colour of the next spell. */
public class WandRenderer extends BlockEntityWithoutLevelRenderer {
    private static WandRenderer instance;

    private WandRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static WandRenderer get() {
        if (instance == null)
            instance = new WandRenderer();
        return instance;
    }

    static ModelResourceLocation model(StringRepresentable part, String kind) {
        return ModelResourceLocation.standalone(Gyromancy.id("item/" + part.getSerializedName() + "_" + kind));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (Handle h : Handle.values())
            event.register(model(h, "handle"));
        for (Jewel j : Jewel.values())
            event.register(model(j, "jewel"));
        for (Gear g : Gear.values())
            event.register(model(g, "gear"));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        WandParts parts = WandItem.parts(stack);
        boolean held = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        float angle = held ? CastInput.gearAngle() : 0;
        part(model(parts.handle(), "handle"), stack, pose, buffers, light, overlay);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YN.rotationDegrees(angle));
        pose.translate(-0.5, 0, -0.5);
        part(model(parts.gear(), "gear"), stack, pose, buffers, light, overlay);
        pose.popPose();
        part(model(parts.jewel(), "jewel"), stack, pose, buffers, Math.max(light, 0xB000B0), overlay);
        if (held)
            shine(stack, pose, buffers);
    }

    static void part(ModelResourceLocation model, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().renderModelLists(mc.getModelManager().getModel(model), stack, light, overlay, pose, buffers.getBuffer(Sheets.cutoutBlockSheet()));
    }

    /** Light around the jewel, brighter while a circle is being drawn. */
    private static void shine(ItemStack stack, PoseStack pose, MultiBufferSource buffers) {
        int color = nextColor(stack, CastInput.progress() >= 0);
        float strong = 0.18F + 0.6F * Math.abs(CastInput.progress()) + 0.06F * Mth.sin(Minecraft.getInstance().level.getGameTime() * 0.1F);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.translate(0.5, 0.78, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(i * 60));
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.42F + 0.25F * Math.abs(CastInput.progress()), color, strong * 0.6F);
            pose.popPose();
        }
    }

    static int nextColor(ItemStack stack, boolean sunwise) {
        for (boolean way : new boolean[] {sunwise, !sunwise}) {
            Ring.Reading reading = Ring.read(WandItem.rings(stack).get(way));
            if (reading.works())
                return Strike.color(reading.turns().get(WandItem.next(stack, way) % reading.turns().size()).allEffects());
        }
        return Glyph.Kind.TARGET.color;
    }
}
