package dev.gyromancy.block;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.wand.RuneItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The centre of a spell wheel. Runes are set around it, and it turns on a Create shaft. */
public class SpellHubBlock extends RotatedPillarKineticBlock implements IBE<SpellHubBlockEntity> {

    /** How many runes fit, and how wide the wheel is. */
    public enum Size {
        ANDESITE(3, 0.95F, "andesite"), BRASS(8, 1.45F, "brass"), STURDY(12, 1.95F, "steel"), ANCIENT(8, 1.45F, "brass");

        public final int runes;
        /** Distance from the centre to the middle of a rune, in blocks. */
        public final float radius;
        public final String metal;

        Size(int runes, float radius, String metal) {
            this.runes = runes;
            this.radius = radius;
            this.metal = metal;
        }
    }

    private static final VoxelShape X = box(0, 4, 4, 16, 12, 12), Y = box(4, 0, 4, 12, 16, 12), Z = box(4, 4, 0, 12, 12, 16);

    public final Size size;

    public SpellHubBlock(Size size, Properties properties) {
        super(properties);
        this.size = size;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof RuneItem))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return onBlockEntityUseItemOn(level, pos, hub -> hub.add(player, stack) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : ItemInteractionResult.FAIL);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return onBlockEntityUse(level, pos, hub -> hub.removeLast(player) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS);
    }

    @Override
    public Class<SpellHubBlockEntity> getBlockEntityClass() {
        return SpellHubBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SpellHubBlockEntity> getBlockEntityType() {
        return Gyromancy.SPELL_HUB_ENTITY.get();
    }
}
