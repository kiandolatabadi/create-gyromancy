package dev.gyromancy.block;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.SpellText;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Hands;
import dev.gyromancy.spell.Later;
import dev.gyromancy.spell.Source;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.world.Flows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A reader for things that move. It holds its own runes and casts while the contraption that carries it travels, for everyone aboard. */
public class HelmReaderBlock extends DirectionalBlock implements EntityBlock, IWrenchable {
    public static final BooleanProperty SUNWISE = BooleanProperty.create("sunwise");
    static final int ROOM = 12;

    public HelmReaderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(SUNWISE, true));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends DirectionalBlock> codec() {
        return simpleCodec(HelmReaderBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SUNWISE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Gyromancy.RUNE.get()) || !(level.getBlockEntity(pos) instanceof Entity helm) || helm.runes.size() >= ROOM)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            helm.runes.add(RuneItem.glyph(stack));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8F + 0.05F * helm.runes.size());
            helm.sync();
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Entity helm) || helm.runes.isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, RuneItem.of(helm.runes.removeLast()));
            helm.sync();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && !moved && level.getBlockEntity(pos) instanceof Entity helm)
            helm.runes.forEach(g -> Block.popResource(level, pos, RuneItem.of(g)));
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static class Entity extends Synced implements IHaveGoggleInformation {
        public final List<Glyph> runes = new ArrayList<>();

        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.HELM_READER_ENTITY.get(), pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()).withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.wheel.runes", runes.size(), ROOM)).withStyle(ChatFormatting.GRAY));
            Ring.Reading reading = Ring.read(runes);
            tooltip.add(Component.literal("    ").append(reading.works() ? SpellText.describe(reading.turns().getFirst(), SpellText.Ink.LIGHT) : reading.clue()));
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.helm.how")).withStyle(ChatFormatting.DARK_GRAY));
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putIntArray("runes", runes.stream().mapToInt(Glyph::ordinal).toArray());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            runes.clear();
            runes.addAll(read(tag));
        }

        static List<Glyph> read(CompoundTag tag) {
            List<Glyph> list = new ArrayList<>();
            for (int i : tag.getIntArray("runes"))
                if (i >= 0 && i < Glyph.values().length)
                    list.add(Glyph.values()[i]);
            return list;
        }
    }

    /** What the helm does while it travels. */
    public static class Steering implements MovementBehaviour {
        private static final int EVERY = 50, ROOM = 6000, PER_SHARD = 100;

        @Override
        public void tick(MovementContext context) {
            if (!(context.world instanceof ServerLevel level) || context.position == null || context.blockEntityData == null || context.contraption == null)
                return;
            int time = context.data.getInt("time") + 1, charge = context.data.getInt("charge");
            context.data.putInt("time", time);
            if (time % 20 == 0) {
                charge = Math.min(ROOM, charge + Math.round(30 * Flows.drink(level, BlockPos.containing(context.position))));
                if (charge < ROOM / 2)
                    charge += PER_SHARD * shards(context);
                context.data.putInt("charge", charge);
            }
            if (time % EVERY != 0)
                return;
            boolean way = context.state.getValue(SUNWISE);
            List<Glyph> ring = Entity.read(context.blockEntityData);
            Ring.Reading reading = Ring.read(ring);
            if (!reading.works())
                return;
            int turn = context.data.getInt("turn") % reading.turns().size();
            var spell = reading.turns().get(turn);
            int cost = CastHandler.cost(spell);
            if (charge < cost)
                return;
            context.data.putInt("charge", charge - cost);
            context.data.putInt("turn", turn + 1);
            Vec3 dir = context.rotation.apply(Vec3.atLowerCornerOf(context.state.getValue(FACING).getNormal()));
            boolean aboard = CastHandler.isForCaster(spell);
            Later.safely(() -> {
                if (aboard)
                    for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(context.position, 28, 20, 28), p -> !p.isSpectator()))
                        CastHandler.release(Source.fromWand(p, way), ring, spell, p.position().add(0, 0.2, 0), 0.5F);
                else {
                    ServerPlayer hand = Hands.at(level, "helm " + context.contraption.entity.getUUID(), context.position.add(dir.scale(1.2)), dir);
                    CastHandler.release(Source.fromWand(hand, way), ring, spell, hand.getEyePosition(), 0.7F);
                }
            });
        }

        /** Takes a shard from the chests of the contraption. */
        private static int shards(MovementContext context) {
            var chests = context.contraption.getStorage().getAllItems();
            for (int i = 0; i < chests.getSlots(); i++)
                if (chests.getStackInSlot(i).is(Items.AMETHYST_SHARD) && !chests.extractItem(i, 1, false).isEmpty())
                    return 1;
            return 0;
        }
    }
}
