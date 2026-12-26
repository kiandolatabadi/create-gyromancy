package dev.gyromancy.block;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.entity.Keeper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Where the Keeper sleeps. A radiant crystal wakes it, as often as someone wants to face it. */
public class KeeperSeatBlock extends Block {
    public KeeperSeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Stuff.RADIANT_CRYSTAL.get()))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel server) {
            if (!level.getEntitiesOfClass(Keeper.class, new AABB(pos).inflate(64), k -> !k.isFreed()).isEmpty()) {
                player.displayClientMessage(Component.translatable("gyromancy.seat.awake"), true);
                return ItemInteractionResult.CONSUME;
            }
            stack.consume(1, player);
            Keeper keeper = Stuff.KEEPER.get().create(level);
            if (keeper != null) {
                keeper.moveTo(pos.getX() + 0.5, pos.getY() + 5, pos.getZ() + 0.5, player.getYRot() + 180, 0);
                keeper.settle(pos.above(5));
                server.addFreshEntity(keeper);
            }
            level.playSound(null, pos, Gyromancy.ZENITH_SOUND.get(), SoundSource.HOSTILE, 3, 0.5F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide)
            player.displayClientMessage(Component.translatable("gyromancy.seat.how"), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
