package dev.gyromancy.block;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.net.GlowOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Stands in for a block that Veil has made passable. The real block is saved inside, and always comes back. */
public class VeiledBlock extends Block implements EntityBlock {
    public VeiledBlock(Properties properties) {
        super(properties);
    }

    public static boolean veil(ServerLevel level, BlockPos pos, int ticks) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.liquid() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0)
            return false;
        level.setBlock(pos, Gyromancy.VEILED_BLOCK.get().defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        if (level.getBlockEntity(pos) instanceof Memory memory) {
            memory.hidden = state;
            memory.setChanged();
        }
        level.scheduleTick(pos, Gyromancy.VEILED_BLOCK.get(), ticks);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Memory memory)
            level.setBlock(pos, memory.hidden, UPDATE_ALL);
        else
            level.removeBlock(pos, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(new GlowOptions(GlowOptions.Look.MOTE, 0xC7B6E9, 0.08F, 24), pos.getX() + random.nextDouble(),
                pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0.01, 0);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Memory(pos, state);
    }

    public static class Memory extends BlockEntity {
        private BlockState hidden = Blocks.AIR.defaultBlockState();

        public Memory(BlockPos pos, BlockState state) {
            super(Gyromancy.VEILED_MEMORY.get(), pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.put("hidden", NbtUtils.writeBlockState(hidden));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            hidden = NbtUtils.readBlockState(lookup.lookupOrThrow(Registries.BLOCK), tag.getCompound("hidden"));
        }
    }
}
