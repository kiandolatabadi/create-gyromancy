package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.HelmReaderBlock;
import dev.gyromancy.block.NexusBlock;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.SkyBeaconBlock;
import dev.gyromancy.block.SpiritLanternBlock;
import dev.gyromancy.block.StandingStoneBlock;
import dev.gyromancy.client.fx.Deferred;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.client.fx.MagicCircle;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.spell.Reaction;
import dev.gyromancy.spell.Strike;
import dev.gyromancy.item.LensItem;
import dev.gyromancy.world.Current;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The parts of blocks that float, turn or glow. */
final class Renderers {
    @FunctionalInterface
    private interface Painter<T extends BlockEntity> {
        void paint(T be, float now, PoseStack pose, MultiBufferSource buffers, int light);
    }

    private record Simple<T extends BlockEntity>(Painter<T> painter, double room) implements BlockEntityRenderer<T> {
        @Override
        public void render(T be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (be.getLevel() == null)
                return;
            float now = be.getLevel().getGameTime() % 1000000 + partial;
            if (!Deferred.put(be, pose, (p, b) -> painter.paint(be, now, p, b, light)))
                painter.paint(be, now, pose, buffers, light);
        }

        @Override
        public boolean shouldRenderOffScreen(T be) {
            return room > 4;
        }

        @Override
        public int getViewDistance() {
            return room > 4 ? 160 : 64;
        }

        @Override
        public AABB getRenderBoundingBox(T be) {
            return new AABB(be.getBlockPos()).inflate(room);
        }
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Stuff.COUPLING_ENTITY.get(), BloomRenderer::new);
        event.registerBlockEntityRenderer(Stuff.PYLON_ENTITY.get(), c -> new Simple<>(Renderers::pylon, 512));
        event.registerBlockEntityRenderer(Stuff.STANDING_STONE_ENTITY.get(), c -> new Simple<>(Renderers::stone, 1));
        event.registerBlockEntityRenderer(Stuff.SKY_BEACON_ENTITY.get(), c -> new Simple<>((SkyBeaconBlock.Entity be, float now, PoseStack pose, MultiBufferSource buffers, int light) ->
                crystal(Stuff.COLORED.get(Current.SKY), new Vec3(0.5, 1.5, 0.5), 1.2F, now, 0xFFF1C0, pose, buffers), 4));
        event.registerBlockEntityRenderer(Stuff.SPIRIT_LANTERN_ENTITY.get(), c -> new Simple<>(Renderers::lantern, 20));
        event.registerBlockEntityRenderer(Stuff.NEXUS_ENTITY.get(), c -> new Simple<>(Renderers::nexus, 5));
        event.registerBlockEntityRenderer(Stuff.HELM_READER_ENTITY.get(), c -> new Simple<>(Renderers::helm, 2));
    }

    /** A crystal that hangs in the air and turns. */
    static void crystal(ItemLike item, Vec3 at, float size, float now, int color, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(at.x, at.y + 0.05 * Mth.sin(now * 0.07F), at.z);
        Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, Vec3.ZERO, Glow.camera(), 0.7F * size, color, 0.45F);
        pose.mulPose(Axis.YP.rotationDegrees(now * 2));
        pose.scale(0.62F * size, 0.62F * size, 0.62F * size);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(item), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, Minecraft.getInstance().level, 0);
        pose.popPose();
    }

    private static void pylon(PylonBlockEntity be, float now, PoseStack pose, MultiBufferSource buffers, int light) {
        PylonBlock.Size size = be.size();
        boolean none = be.braid.isEmpty();
        List<Current> runs = be.braid.pures();
        // The jewel goes through the colours of everything it holds.
        int color = none ? 0x9A8FB0 : Glyph.mix(be.braid.color((int) (now / 30)), be.braid.color((int) (now / 30) + 1), now / 30 % 1);
        crystal(size == PylonBlock.Size.STURDY ? Stuff.SOVEREIGN_CRYSTAL : size == PylonBlock.Size.ANDESITE ? Stuff.RESONANT_CRYSTAL : Stuff.RADIANT_CRYSTAL, new Vec3(0.5, 1.35, 0.5), 1, now, color, pose, buffers);
        for (int i = 0; i < Math.max(1, runs.size()); i++) {
            pose.pushPose();
            pose.translate(0.5, 1.2 + i * 0.05, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? -1 : 1) * now * be.rpm * 0.1F + i * 40));
            Glow.square(Glow.add(buffers, Glow.SMALL_CIRCLE), pose, 0.62F + i * 0.09F, none ? color : runs.get(i).color, none ? 0.2F : 0.75F);
            pose.popPose();
        }
        if (none)
            return;
        // Anyone can see a line that a pylon holds. With a lens it shines.
        var player = Minecraft.getInstance().player;
        boolean lens = be.getLevel() != Minecraft.getInstance().level || player != null && LensItem.isHeld(player);
        Vec3 here = new Vec3(0.5, 1.35, 0.5), eye = eye(be);
        for (BlockPos from : be.feeders()) {
            Vec3 there = here.add(Vec3.atLowerCornerOf(from.subtract(be.getBlockPos())));
            double length = there.distanceTo(here);
            int cuts = Mth.clamp((int) (length / (runs.size() > 1 ? 1.2 : 3)), 2, 120);
            Vec3[] points = new Vec3[cuts + 1];
            for (int i = 0; i <= cuts; i++)
                points[i] = sag(there, here, i / (double) cuts, length);
            float width = 0.2F * LensView.width(be.stress), step = (float) (length / cuts / 6);
            // Colour first, so that it stays itself in front of a bright sky, then light.
            LensView.braid(Glow.ink(buffers, Glow.LINE), pose, points, runs, eye, now, be.rpm, width, lens ? 0.85F : 0.5F, step);
            LensView.braid(Glow.add(buffers, Glow.STREAKS), pose, points, runs, eye, now, be.rpm, width, lens ? 0.6F : 0.25F, step);
        }
    }

    /** A bent line hangs a little, like a rope of light. */
    private static Vec3 sag(Vec3 a, Vec3 b, double t, double length) {
        return a.lerp(b, t).add(0, -Math.sin(t * Math.PI) * Math.min(3, length * 0.04), 0);
    }

    private static void stone(StandingStoneBlock.Entity be, float now, PoseStack pose, MultiBufferSource buffers, int light) {
        Reaction r = StandingStoneBlock.reaction(be.getBlockPos());
        for (int i = 0; i < 4; i++) {
            Glyph g = i % 2 == 0 ? r.first : r.second;
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(i * 90));
            pose.translate(0, 0, 0.515);
            Glow.square(Glow.add(buffers, Glow.GLOW), pose, 0.6F, StandRing.tone(g), 0.25F + 0.1F * Mth.sin(now * 0.05F + i));
            Glow.glyph(buffers, pose, g, 0.27F, StandRing.tone(g), 0.9F, 1);
            pose.popPose();
        }
    }

    private static void lantern(SpiritLanternBlock.Entity be, float now, PoseStack pose, MultiBufferSource buffers, int light) {
        var camera = Glow.camera();
        long time = be.getLevel().getGameTime();
        for (int i = 0; i < 4; i++) {
            if (be.spirits.get(i).isEmpty())
                continue;
            Spell spell = be.spell(i);
            int color = spell == null ? 0x8A8494 : Strike.color(spell.allEffects());
            double a = now * 0.045 + i * Math.PI / 2;
            Vec3 rest = new Vec3(0.5 + Math.cos(a) * 0.85, 0.75 + 0.18 * Math.sin(now * 0.06 + i * 2), 0.5 + Math.sin(a) * 0.85), at = rest;
            float since = time - be.left[i] + (now - (int) now);
            // Out in half a second, a moment of work, and back.
            if (be.goal[i] != null && since < 50) {
                float t = since < 14 ? Glow.ease(since / 14) : since < 26 ? 1 : 1 - Glow.ease((since - 26) / 24);
                at = rest.lerp(be.goal[i].subtract(Vec3.atLowerCornerOf(be.getBlockPos())), t).add(0, Math.sin(t * Math.PI) * 0.8, 0);
            }
            Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, at, camera, 0.42F, color, 0.75F);
            Glow.sprite(Glow.add(buffers, Glow.SMALL_STAR), pose, at, camera, 0.2F + 0.03F * Mth.sin(now * 0.3F + i), color, 0.9F);
            Glow.sprite(Glow.ink(buffers, Glow.GLOW), pose, at, camera, 0.1F, 0xFFFFFF, 1);
        }
    }

    private static void nexus(NexusBlock.Entity be, float now, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean whole = be.whole();
        boolean top = be.size() == NexusBlock.Size.HEARTGLASS;
        crystal(top ? Stuff.HEARTGLASS : be.size() == NexusBlock.Size.BRASS ? Stuff.RADIANT_CRYSTAL : Stuff.RESONANT_CRYSTAL, new Vec3(0.5, 1.6, 0.5), whole ? 1.5F : 1, now,
                whole ? 0xFFE9F6 : be.joined.isEmpty() ? 0x9A8FB0 : be.joined.color((int) (now / 40)), pose, buffers);
        for (Current c : Current.PURE) {
            double a = now * 0.03 + c.ordinal() * Math.PI / 3;
            boolean on = be.joined.has(c);
            Vec3 at = new Vec3(0.5 + Math.cos(a) * 1.3, 1.6 + 0.12 * Math.sin(now * 0.05 + c.ordinal()), 0.5 + Math.sin(a) * 1.3);
            if (on) {
                crystal(Stuff.COLORED.get(c), at, 0.7F, now, c.color, pose, buffers);
                Glow.ribbon(Glow.add(buffers, Glow.LINE), pose, at, new Vec3(0.5, 1.6, 0.5), eye(be), 0.05F, 0.02F, c.color, 0.7F, 0.9F, 0.5F, 0.5F);
            } else if (top)
                Glow.sprite(Glow.add(buffers, Glow.GLOW), pose, at, Glow.camera(), 0.14F, c.color, 0.35F);
        }
        pose.pushPose();
        pose.translate(0.5, 1.6, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        MagicCircle.draw(pose, buffers, 1 + 0.35F * be.size().ordinal(), whole ? 0xFFE9A8 : be.joined.isEmpty() ? 0x7A7088 : be.joined.color(0), be.joined.isEmpty() ? 0xFF9AD0 : be.joined.color(1), be.joined.isEmpty() ? 0.3F : 0.8F, now, List.of(), 1);
        pose.popPose();
        if (be.growing > 0)
            Glow.sprite(Glow.add(buffers, Glow.STAR), pose, new Vec3(0.5, 1.6, 0.5), Glow.camera(), 0.8F + 0.2F * Mth.sin(now * 0.1F), 0xFFC6E8, 0.5F);
    }

    static Vec3 eye(BlockEntity be) {
        return be.getLevel() == Minecraft.getInstance().level ? Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerOf(be.getBlockPos()))
                : Glow.PONDER_VIEW.scale(60);
    }

    private static void helm(HelmReaderBlock.Entity be, float now, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean way = be.getBlockState().getValue(HelmReaderBlock.SUNWISE);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Glow.face(pose, Vec3.atLowerCornerOf(be.getBlockState().getValue(HelmReaderBlock.FACING).getNormal()));
        pose.translate(0, 0, 0.56);
        MagicCircle.draw(pose, buffers, 0.62F, way ? 0xFFB347 : 0x7FB8FF, 0xC79BFF, 0.8F, (way ? 1 : -1) * now * 1.5F, be.runes, 1);
        pose.popPose();
    }

    private Renderers() {}
}
