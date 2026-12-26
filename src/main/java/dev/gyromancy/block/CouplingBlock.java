package dev.gyromancy.block;

import dev.gyromancy.item.ColoredAmethyst;
import dev.gyromancy.world.Current;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.gyromancy.Stuff;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bloom drinks from a current and turns it into rotation. The copper one can also pour a shaft's rotation into the line. */
public class CouplingBlock extends DirectionalKineticBlock implements IBE<CouplingBlockEntity> {
    public static final BooleanProperty SENDING = BooleanProperty.create("sending");
    private static final VoxelShape SHAPE = box(1, 1, 1, 15, 15, 15);

    public final boolean copper;

    public CouplingBlock(boolean copper, Properties properties) {
        super(properties);
        this.copper = copper;
        registerDefaultState(defaultBlockState().setValue(SENDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(SENDING));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    /** A colored amethyst becomes its heart, and it drinks only that current from then on. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof ColoredAmethyst gem) || !(level.getBlockEntity(pos) instanceof CouplingBlockEntity bloom) || bloom.tint == gem.kind)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            stack.consume(1, player);
            give(player, bloom.tint(gem.kind));
            player.displayClientMessage(Component.translatable("gyromancy.bloom.only", gem.kind.title()), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Sneak with an empty hand to take the amethyst back. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof CouplingBlockEntity bloom) || bloom.tint == null)
            return super.useWithoutItem(state, level, pos, player, hit);
        if (!level.isClientSide) {
            give(player, bloom.tint(null));
            level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Gives the bloom at this place a heart of one current. */
    public static void tint(Level level, BlockPos pos, @Nullable Current kind) {
        if (level.getBlockEntity(pos) instanceof CouplingBlockEntity bloom)
            bloom.tint(kind);
    }

    private static void give(Player player, @Nullable Current had) {
        if (had != null && !player.hasInfiniteMaterials())
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Stuff.COLORED.get(had).get()));
    }

    /** On the side with the flower of a copper bloom, the wrench switches between taking and pouring. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!copper || context.getClickedFace() != state.getValue(FACING).getOpposite())
            return super.onWrenched(state, context);
        if (!context.getLevel().isClientSide) {
            BlockState now = state.cycle(SENDING);
            withBlockEntityDo(context.getLevel(), context.getClickedPos(), CouplingBlockEntity::stop);
            context.getLevel().setBlockAndUpdate(context.getClickedPos(), now);
            withBlockEntityDo(context.getLevel(), context.getClickedPos(), CouplingBlockEntity::listen);
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component.translatable("gyromancy.coupling." + (now.getValue(SENDING) ? "pours" : "takes")), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Class<CouplingBlockEntity> getBlockEntityClass() {
        return CouplingBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CouplingBlockEntity> getBlockEntityType() {
        return Stuff.COUPLING_ENTITY.get();
    }
}
