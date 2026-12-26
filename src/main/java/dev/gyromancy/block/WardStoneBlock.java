package dev.gyromancy.block;

import dev.gyromancy.Stuff;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Keeps the land around it as it is: no scorched or pale ground spreads here and no Hollow appears.
 * Only its owner and those who touched the stone beside its owner may change blocks with magic nearby.
 */
public class WardStoneBlock extends Block implements EntityBlock {
    public static final int RADIUS = 24;
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 15, 13);
    private static final Map<Level, Set<Entity>> STONES = new WeakHashMap<>();

    public WardStoneBlock(Properties properties) {
        super(properties);
    }

    private static List<Entity> around(Level level, BlockPos pos) {
        return STONES.getOrDefault(level, Set.of()).stream().filter(s -> s.getBlockPos().closerThan(pos, RADIUS)).toList();
    }

    public static boolean protects(Level level, BlockPos pos) {
        return !around(level, pos).isEmpty();
    }

    public static boolean allows(Level level, BlockPos pos, Player who) {
        return around(level, pos).stream().allMatch(s -> s.owner == null || s.owner.equals(who.getUUID()) || s.friends.contains(who.getUUID())
                || who instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player && level.getBlockEntity(pos) instanceof Entity stone) {
            stone.owner = placer.getUUID();
            stone.setChanged();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity stone) {
            boolean mine = player.getUUID().equals(stone.owner), known = stone.friends.contains(player.getUUID());
            Player owner = stone.owner == null ? null : level.getPlayerByUUID(stone.owner);
            if (!mine && !known && owner != null && owner.distanceToSqr(pos.getCenter()) < 64) {
                stone.friends.add(player.getUUID());
                stone.setChanged();
                known = true;
            }
            player.displayClientMessage(Component.translatable("gyromancy.ward." + (mine ? "yours" : known ? "friend" : "closed"), stone.friends.size()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static class Entity extends BlockEntity {
        private UUID owner;
        private final Set<UUID> friends = new HashSet<>();

        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.WARD_STONE_ENTITY.get(), pos, state);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            STONES.computeIfAbsent(level, l -> Collections.newSetFromMap(new WeakHashMap<>())).add(this);
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            STONES.getOrDefault(level, Set.of()).remove(this);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (owner != null)
                tag.putUUID("owner", owner);
            ListTag list = new ListTag();
            friends.forEach(f -> list.add(NbtUtils.createUUID(f)));
            tag.put("friends", list);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
            friends.clear();
            for (Tag t : tag.getList("friends", Tag.TAG_INT_ARRAY))
                if (t instanceof IntArrayTag)
                    friends.add(NbtUtils.loadUUID(t));
        }
    }
}
