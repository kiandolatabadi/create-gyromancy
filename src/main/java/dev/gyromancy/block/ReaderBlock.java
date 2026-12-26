package dev.gyromancy.block;

import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.WrenchableDirectionalBlock;
import dev.gyromancy.Gyromancy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Sits at the rim of a spell wheel, with its back to it, and casts what passes. */
public class ReaderBlock extends WrenchableDirectionalBlock implements IBE<ReaderBlockEntity> {
    public ReaderBlock(Properties properties) {
        super(properties);
    }

    /** Turns its back to the closest wheel. Without one, it faces away from the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (int far = 1; far <= ReaderBlockEntity.REACH; far++)
            for (Direction d : Direction.values())
                if (ReaderBlockEntity.isHub(context.getLevel(), context.getClickedPos().relative(d, far), d))
                    return defaultBlockState().setValue(FACING, d.getOpposite());
        return super.getStateForPlacement(context);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, reader -> {
            int used = reader.feed(stack, level.isClientSide);
            if (used == 0)
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide && !player.hasInfiniteMaterials())
                stack.shrink(used);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ReaderBlockEntity reader)
            reader.empty();
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state, BlockEntityType<S> type) {
        return level.isClientSide || type != Gyromancy.READER_ENTITY.get() ? null
                : (l, p, s, be) -> ((ReaderBlockEntity) be).serverTick();
    }

    @Override
    public Class<ReaderBlockEntity> getBlockEntityClass() {
        return ReaderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ReaderBlockEntity> getBlockEntityType() {
        return Gyromancy.READER_ENTITY.get();
    }
}
