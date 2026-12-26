package dev.gyromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.gyromancy.block.ReaderBlock;
import dev.gyromancy.block.ReaderBlockEntity;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.client.fx.Glow;
import dev.gyromancy.client.fx.MagicCircle;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.spell.Strike;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** A small magic circle in front of the reader. It is as bright as the charge, and turns with the wheel. */
public class ReaderRenderer implements BlockEntityRenderer<ReaderBlockEntity> {
    public ReaderRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ReaderBlockEntity reader, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (reader.share() <= 0)
            return;
        SpellHubBlockEntity hub = reader.hub();
        Reading reading = hub == null || hub.getSpeed() == 0 ? null : hub.reading();
        boolean works = reading != null && reading.works();
        List<Glyph> effects = works ? reading.turns().getFirst().allEffects() : List.of();
        float spin = works ? -(reader.getLevel().getGameTime() % 24000 + partial) * hub.getSpeed() * 0.3F : 0;
        Vec3 facing = Vec3.atLowerCornerOf(reader.getBlockState().getValue(ReaderBlock.FACING).getNormal());
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Glow.face(pose, facing);
        pose.translate(0, 0, 0.53);
        MagicCircle.draw(pose, buffers, 0.42F, Strike.color(effects), Strike.second(effects), (works ? 0.9F : 0.35F) * (0.4F + 0.6F * reader.share()), spin, List.of(), 1);
        pose.popPose();
    }
}
