package dev.gyromancy.block;

import dev.gyromancy.net.GlowOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A light floating in the air. */
public class MoteLightBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 5, 5, 11, 11, 11);

    public MoteLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        level.addParticle(GlowOptions.mote(0xFFE9A8, 0.34F, 60), x, y, z, 0, 0.002, 0);
        level.addParticle(new GlowOptions(GlowOptions.Look.SPARK, 0xFFF6D8, 0.1F, 30), x + random.nextGaussian() * 0.12,
                y + random.nextGaussian() * 0.12, z + random.nextGaussian() * 0.12, 0, 0.012, 0);
    }
}
