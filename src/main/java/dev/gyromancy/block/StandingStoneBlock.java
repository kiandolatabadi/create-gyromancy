package dev.gyromancy.block;

import dev.gyromancy.Stuff;
import dev.gyromancy.spell.Reaction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** An old carving of two glyphs that belong together. Each stone remembers one named reaction. */
public class StandingStoneBlock extends Block implements EntityBlock {
    public StandingStoneBlock(Properties properties) {
        super(properties);
    }

    /** The reaction only depends on the place, so a stone never changes its mind. */
    public static Reaction reaction(BlockPos pos) {
        return Reaction.values()[Math.floorMod((int) (pos.asLong() * 0x9E3779B97F4A7C15L >>> 40), Reaction.values().length)];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            Reaction r = reaction(pos);
            player.displayClientMessage(Component.translatable("gyromancy.stone.hint", r.first.title().withColor(r.first.lightColor()), r.second.title().withColor(r.second.lightColor())), true);
            if (player instanceof net.minecraft.server.level.ServerPlayer reader) {
                dev.gyromancy.glyph.Unlocks.award(reader, "stone");
                dev.gyromancy.glyph.Journal.learn(reader, java.util.List.of(r.known()));
            }
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.7F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.STANDING_STONE_ENTITY.get(), pos, state);
        }
    }
}
