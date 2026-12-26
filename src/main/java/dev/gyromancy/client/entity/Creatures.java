package dev.gyromancy.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.client.WheelRenderer;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.client.fx.MagicCircle;
import dev.gyromancy.entity.Grazer;
import dev.gyromancy.entity.Hollow;
import dev.gyromancy.entity.Keeper;
import dev.gyromancy.entity.Sentinel;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Bodies of the creatures. Glowing parts come from a second texture that ignores the dark. */
public final class Creatures {
    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Gyromancy.id(name), "main");
    }

    private static final ModelLayerLocation GRAZER = layer("crystal_grazer"), HOLLOW = layer("hollow"), SENTINEL = layer("glyph_sentinel");

    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GRAZER, GrazerModel::make);
        event.registerLayerDefinition(HOLLOW, HollowModel::make);
        event.registerLayerDefinition(SENTINEL, SentinelModel::make);
    }

    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Stuff.GRAZER.get(), c -> new Body<>(c, new GrazerModel(c.bakeLayer(GRAZER)), 0.7F, "crystal_grazer"));
        event.registerEntityRenderer(Stuff.HOLLOW.get(), c -> new Body<>(c, new HollowModel(c.bakeLayer(HOLLOW)), 0.4F, "hollow"));
        event.registerEntityRenderer(Stuff.SENTINEL.get(), c -> {
            Body<Sentinel, SentinelModel> body = new Body<>(c, new SentinelModel(c.bakeLayer(SENTINEL)), 0.7F, "glyph_sentinel");
            body.addWheel();
            return body;
        });
        event.registerEntityRenderer(Stuff.KEEPER.get(), KeeperRenderer::new);
    }

    private static class Body<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
        private final ResourceLocation texture;

        Body(EntityRendererProvider.Context context, M model, float shadow, String name) {
            super(context, model, shadow);
            texture = Gyromancy.id("textures/entity/" + name + ".png");
            RenderType eyes = RenderType.eyes(Gyromancy.id("textures/entity/" + name + "_glow.png"));
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return eyes;
                }
            });
        }

        @SuppressWarnings("unchecked")
        void addWheel() {
            addLayer((RenderLayer<T, M>) (Object) new Wheel((RenderLayerParent<Sentinel, SentinelModel>) (Object) this));
        }

        @Override
        protected void scale(T mob, PoseStack pose, float partial) {
            if (mob.isBaby())
                pose.scale(0.55F, 0.55F, 0.55F);
        }

        @Override
        public ResourceLocation getTextureLocation(T mob) {
            return texture;
        }
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(0));
    }

    // ------------------------------------------------------------------ the crystal grazer

    private static class GrazerModel extends HierarchicalModel<Grazer> {
        private final ModelPart root, head;
        private final ModelPart[] legs = new ModelPart[4];

        GrazerModel(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            for (int i = 0; i < 4; i++)
                legs[i] = root.getChild("leg" + i);
        }

        static LayerDefinition make() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -6, -6, -10, 12, 11, 12), PartPose.offset(0, 13, 0));
            body.addOrReplaceChild("back", box(48, 0, -5, -4.6F, 1, 10, 10, 10), PartPose.ZERO);
            // A ridge of crystals from the shoulders to the tail: x, y, z, size, lean forward, lean sideways.
            float[][] gems = {{0, -5.5F, -5, 0, 0.12F, 0.04F}, {-3.4F, -5, -1.8F, 1, -0.05F, -0.38F}, {3.4F, -5, -3.4F, 1, 0.05F, 0.36F}, {3.2F, -5, 0.4F, 2, -0.2F, 0.3F}, {-3.4F, -5, -7.4F, 2, 0.35F, -0.3F},
                    {3, -5, -8, 3, 0.4F, 0.3F}, {0.3F, -4, 3.6F, 1, -0.18F, 0.06F}, {-2.8F, -4, 5.8F, 2, -0.25F, -0.32F}, {2.8F, -4, 6.4F, 2, -0.3F, 0.3F}, {0, -4, 8.8F, 3, -0.45F, 0}};
            for (int i = 0; i < gems.length; i++)
                body.addOrReplaceChild("gem" + i, crystal((int) gems[i][3]), PartPose.offsetAndRotation(gems[i][0], gems[i][1] + 1, gems[i][2], gems[i][4], 0.78F, gems[i][5]));
            PartDefinition head = root.addOrReplaceChild("head", box(0, 24, -4, -4, -7, 8, 7, 7), PartPose.offset(0, 11, -9));
            head.addOrReplaceChild("muzzle", box(30, 24, -3, -1.2F, -10, 6, 4, 4), PartPose.ZERO);
            for (int s = -1; s <= 1; s += 2) {
                head.addOrReplaceChild(s > 0 ? "earl" : "earr", box(50, 24, s > 0 ? 0 : -3, -1, 0, 3, 2, 1), PartPose.offsetAndRotation(s * 3.8F, -1.8F, -2, 0, s * -0.3F, s * 0.35F));
                head.addOrReplaceChild(s > 0 ? "hornl" : "hornr", box(60, 24, -1, -5, -1, 2, 5, 2), PartPose.offsetAndRotation(s * 2.4F, -3.4F, -3.4F, -0.55F, 0, s * 0.35F));
            }
            root.addOrReplaceChild("tail", box(88, 24, -1.5F, 0, 0, 3, 3, 5), PartPose.offsetAndRotation(0, 10, 10.4F, -0.55F, 0, 0)).addOrReplaceChild("tip", crystal(3), PartPose.offsetAndRotation(0, 1.5F, 4.4F, -1.4F, 0.78F, 0));
            for (int i = 0; i < 4; i++)
                root.addOrReplaceChild("leg" + i, box(70, 24, -2, 0, -2, 4, 6, 4), PartPose.offset((i % 2 == 0 ? 1 : -1) * (i < 2 ? 3.7F : 2.9F), 18, i < 2 ? -7 : 8));
            return LayerDefinition.create(mesh, 128, 64);
        }

        private static CubeListBuilder crystal(int size) {
            int[][] sizes = {{0, 4, 10}, {18, 3, 8}, {32, 3, 5}, {46, 2, 4}};
            int[] c = sizes[size];
            return box(c[0], 42, -c[1] / 2F, -c[2], -c[1] / 2F, c[1], c[2], c[1]);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Grazer mob, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD + 0.05F * Mth.sin(age * 0.08F);
            for (int i = 0; i < 4; i++)
                legs[i].xRot = Mth.cos(swing * 0.8F + (i == 0 || i == 3 ? 0 : Mth.PI)) * 1.1F * amount;
            if (mob.isInSittingPose()) {
                root.y += 5;
                for (ModelPart leg : legs)
                    leg.xRot = -1.45F;
            }
        }
    }

    // ------------------------------------------------------------------ the Hollow

    private static class HollowModel extends HierarchicalModel<Hollow> {
        private final ModelPart root, head, left, right, shell;

        HollowModel(ModelPart root) {
            this.root = root;
            shell = root.getChild("shell");
            head = root.getChild("head");
            left = root.getChild("left");
            right = root.getChild("right");
        }

        static LayerDefinition make() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            // An open rib cage around nothing, on a tail of smoke.
            PartDefinition shell = root.addOrReplaceChild("shell", box(0, 16, -4, -12, -1, 8, 2, 4), PartPose.offset(0, 6, 0));
            for (int i = 0; i < 4; i++) {
                float w = 9 - i * 1.4F, y = -9 + i * 3;
                shell.addOrReplaceChild("ribl" + i, box(24, 16, w / 2 - 1, y, -3.5F, 1, 1, 7), PartPose.ZERO);
                shell.addOrReplaceChild("ribr" + i, box(24, 16, -w / 2, y, -3.5F, 1, 1, 7), PartPose.ZERO);
                shell.addOrReplaceChild("ribf" + i, box(0, 24 + i, -w / 2, y, -3.5F, Math.round(w / 2) - 1, 1, 1), PartPose.ZERO);
                shell.addOrReplaceChild("ribg" + i, box(0, 24 + i, 1.5F, y, -3.5F, Math.round(w / 2) - 1, 1, 1), PartPose.ZERO);
            }
            shell.addOrReplaceChild("spine", box(40, 16, -1, -10, 2, 2, 16, 2), PartPose.ZERO);
            shell.addOrReplaceChild("ember", box(48, 16, -1.5F, -5.5F, -1.5F, 3, 3, 3), PartPose.offsetAndRotation(0, 0, 0, 0, 0.78F, 0));
            shell.addOrReplaceChild("tail", box(40, 34, -1.5F, 6, 0, 3, 8, 3), PartPose.ZERO);
            PartDefinition head = root.addOrReplaceChild("head", box(0, 0, -4, -8, -4, 8, 8, 8), PartPose.offset(0, -7, 0));
            head.addOrReplaceChild("crown", box(32, 0, -1, -12, -1, 2, 4, 2), PartPose.offsetAndRotation(0, 0, 0, 0, 0.78F, 0.15F));
            root.addOrReplaceChild("left", box(56, 34, 0, -1, -1, 2, 15, 2), PartPose.offset(5, -5, 0));
            root.addOrReplaceChild("right", box(56, 34, -2, -1, -1, 2, 15, 2), PartPose.offset(-5, -5, 0));
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Hollow mob, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            root.y += Mth.sin(age * 0.1F) * 1.5F;
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            head.zRot = Mth.sin(age * 0.05F) * 0.12F;
            float hit = mob.getAttackAnim(0) > 0 ? Mth.sin(mob.getAttackAnim(0) * Mth.PI) * 1.4F : 0, reach = mob.isAggressive() ? -1.2F : -0.15F;
            left.xRot = reach - hit + Mth.sin(age * 0.07F) * 0.1F;
            right.xRot = reach - hit - Mth.sin(age * 0.07F) * 0.1F;
            left.zRot = -0.12F;
            right.zRot = 0.12F;
            shell.xRot = 0.12F + amount * 0.35F;
        }
    }

    // ------------------------------------------------------------------ the glyph sentinel

    static class SentinelModel extends HierarchicalModel<Sentinel> {
        private final ModelPart root, head, left, right, legl, legr;
        final ModelPart body;

        SentinelModel(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = root.getChild("head");
            left = root.getChild("left");
            right = root.getChild("right");
            legl = root.getChild("legl");
            legr = root.getChild("legr");
        }

        static LayerDefinition make() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            // Old stones that never touch: only light holds them together.
            PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -7, -16, -4, 14, 11, 8), PartPose.offset(0, 15, 0));
            body.addOrReplaceChild("waist", box(46, 0, -4, -5, -3, 8, 5, 6), PartPose.ZERO);
            PartDefinition head = root.addOrReplaceChild("head", box(76, 0, -4, -7, -3.5F, 8, 7, 7), PartPose.offset(0, -3, 0));
            for (int s = -1; s <= 1; s += 2) {
                head.addOrReplaceChild(s > 0 ? "crestl" : "crestr", box(98, 22, -1, -4, -1, 2, 4, 2), PartPose.offsetAndRotation(s * 3, -6.4F, 0, 0, 0, s * 0.25F));
                PartDefinition arm = root.addOrReplaceChild(s > 0 ? "left" : "right", box(0, 22, -3.5F, -3, -3.5F, 7, 6, 7), PartPose.offset(s * 11.2F, 1, 0));
                arm.addOrReplaceChild("light", box(30, 22, -2, 3, -2, 4, 6, 4), PartPose.ZERO);
                arm.addOrReplaceChild("fist", box(48, 22, -3, 7.6F, -3, 6, 10, 6), PartPose.ZERO);
                root.addOrReplaceChild(s > 0 ? "legl" : "legr", box(74, 22, -2.5F, 0, -3, 5, 9, 6), PartPose.offset(s * 3.4F, 15, 0));
            }
            return LayerDefinition.create(mesh, 128, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Sentinel mob, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            float step = Mth.cos(swing * 0.6F) * amount, hit = mob.getAttackAnim(0) > 0 ? Mth.sin(mob.getAttackAnim(0) * Mth.PI) * 1.8F : 0;
            legl.xRot = step;
            legr.xRot = -step;
            left.xRot = -step * 0.7F - hit;
            right.xRot = step * 0.7F - hit;
            head.y += Mth.sin(age * 0.08F) * 0.6F;
            left.y += Mth.sin(age * 0.07F + 1) * 0.5F;
            right.y += Mth.sin(age * 0.07F + 2.4F) * 0.5F;
            left.zRot = -0.06F;
            right.zRot = 0.06F;
        }
    }

    /** The three runes on its chest. The bright one on top is next. */
    private static class Wheel extends RenderLayer<Sentinel, SentinelModel> {
        Wheel(RenderLayerParent<Sentinel, SentinelModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Sentinel mob, float swing, float amount, float partial, float age, float yaw, float pitch) {
            List<Glyph> wheel = mob.wheel();
            int next = mob.next() % 3;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, -10 / 16F, -4.4F / 16F);
            pose.mulPose(Axis.XP.rotationDegrees(180));                             // models are upside down
            float turned = Mth.rotLerp(0.5F, 0, next * -120F);
            MagicCircle.draw(pose, buffers, 0.42F, wheel.get(next).color, 0xFFD27A, 0.9F, turned + age * 0.2F, List.of(), 1);
            for (int i = 0; i < 3; i++) {
                float a = (i - next) * Mth.TWO_PI / 3;
                pose.pushPose();
                pose.translate(Mth.sin(a) * 0.24F, Mth.cos(a) * 0.24F, 0.02F);
                Glow.glyph(buffers, pose, wheel.get(i), i == next ? 0.13F : 0.09F, wheel.get(i).color, i == next ? 1 : 0.4F, 1);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ the Keeper

    private static class KeeperRenderer extends EntityRenderer<Keeper> {
        KeeperRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Keeper mob) {
            return Gyromancy.id("textures/fx/glow.png");
        }

        @Override
        public void render(Keeper mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float s = mob.getScale(), r = 2.35F, angle = Mth.lerp(partial, mob.angleBefore, mob.angle), now = mob.tickCount + partial;
            boolean still = mob.phase() == Keeper.Phase.STILL, way = mob.sunwise();
            int tint = mob.isFreed() ? 0xFFE0A0 : still ? 0x9A94A6 : way ? 0xFFB347 : 0x7FB8FF;
            pose.pushPose();
            pose.scale(s, s, s);
            pose.translate(0, 2.5, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, mob.yRotO, mob.getYRot())));
            if (mob.hurtTime > 0)
                pose.translate(0, 0, -0.03F * mob.hurtTime);
            // Behind it, the glow of what it holds.
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, 4.2F, tint, 0.35F + 0.08F * Mth.sin(now * 0.07F));
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(-angle));
            WheelRenderer.keeper(pose, buffers, LightTexture.FULL_BRIGHT, r);
            int n = Keeper.WHEEL.size();
            for (int i = 0; i < n; i++) {
                Glyph g = Keeper.WHEEL.get(i);
                boolean awake = !still && (i % 2 == 0) == way || mob.isFreed();
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(-i * 360F / n));
                pose.translate(0, r, 0.24F);
                Glow.glyph(buffers, pose, g, 0.36F, g.color, awake ? 1 : 0.22F, 1);
                pose.popPose();
            }
            pose.popPose();
            // The eye in the middle shows the glyph that comes next.
            pose.pushPose();
            pose.translate(0, 0, 0.78F);
            MagicCircle.draw(pose, buffers, 1.15F, tint, 0xC79BFF, still ? 0.35F : 0.95F, -angle * 2, List.of(), 1);
            if (!still && !mob.isFreed()) {
                Glyph next = Keeper.WHEEL.get(mob.top());
                Glow.glyph(buffers, pose, next, 0.5F + 0.04F * Mth.sin(now * 0.3F), next.color, 1, 1);
            } else
                Glow.square(Glow.add(buffers, Glow.STAR), pose, 0.6F, tint, 0.6F);
            pose.popPose();
            MagicCircle.draw(pose, buffers, r * 1.42F, tint, 0xC79BFF, still ? 0.25F : 0.75F, angle * 0.6F, List.of(), 1);
            pose.popPose();
            super.render(mob, yaw, partial, pose, buffers, light);
        }

        @Override
        public boolean shouldRender(Keeper mob, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
            return true;
        }
    }

    private Creatures() {}
}
