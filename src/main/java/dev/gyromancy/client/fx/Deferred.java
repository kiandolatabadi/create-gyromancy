package dev.gyromancy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Ponder paints block entities before the floor and the blocks, which would cover every light.
 * What glows in a Ponder scene is kept back here and painted when the scene is complete.
 */
public final class Deferred {
    private static final List<Runnable> QUEUE = new ArrayList<>();

    /** Returns true when the painting was put aside for later. */
    public static boolean put(BlockEntity be, PoseStack pose, BiConsumer<PoseStack, MultiBufferSource> paint) {
        if (!(be.getLevel() instanceof PonderLevel) || QUEUE.size() > 4000)
            return false;
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.last().pose());
        copy.last().normal().set(pose.last().normal());
        QUEUE.add(() -> paint.accept(copy, Minecraft.getInstance().renderBuffers().bufferSource()));
        return true;
    }

    /** Paints what was put aside, after the blocks and under the same projection as the scene. Every scene carries one. */
    public static final class Lights extends PonderElementBase implements PonderSceneElement {
        @Override
        public void renderFirst(PonderLevel level, MultiBufferSource buffers, GuiGraphics graphics, float partial) {}

        @Override
        public void renderLayer(PonderLevel level, MultiBufferSource buffers, RenderType type, GuiGraphics graphics, float partial) {}

        @Override
        public void renderLast(PonderLevel level, MultiBufferSource buffers, GuiGraphics graphics, float partial) {
            if (QUEUE.isEmpty())
                return;
            List<Runnable> now = List.copyOf(QUEUE);
            QUEUE.clear();
            if (buffers instanceof SuperRenderTypeBuffer all)
                all.draw();
            var mine = Minecraft.getInstance().renderBuffers().bufferSource();
            mine.endBatch();
            now.forEach(Runnable::run);
            mine.endBatch();
        }
    }

    private Deferred() {}
}
