package dev.gyromancy.world;

import dev.gyromancy.spell.LegendEntity;
import dev.gyromancy.spell.Later;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

/** A piece of land that can be wrecked, and put back exactly as it was: /gyromancy arena save, then /gyromancy arena reset. One for each world. */
public final class Arena extends SavedData {
    public static final int MOST = 4_000_000;
    private static final int PER_TICK = 60_000, QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private BlockPos from = BlockPos.ZERO, to = BlockPos.ZERO;
    private final List<BlockState> palette = new ArrayList<>();
    private byte[] blocks = new byte[0];
    private ListTag machines = new ListTag();
    private boolean busy;

    private static Arena of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(Arena::new, Arena::load), "gyromancy_arena");
    }

    private static Arena load(CompoundTag tag, HolderLookup.Provider registries) {
        Arena a = new Arena();
        a.from = BlockPos.of(tag.getLong("from"));
        a.to = BlockPos.of(tag.getLong("to"));
        for (Tag t : tag.getList("palette", Tag.TAG_COMPOUND))
            a.palette.add(NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), (CompoundTag) t));
        a.blocks = tag.getByteArray("blocks");
        a.machines = tag.getList("machines", Tag.TAG_COMPOUND);
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("from", from.asLong());
        tag.putLong("to", to.asLong());
        ListTag list = new ListTag();
        palette.forEach(s -> list.add(NbtUtils.writeBlockState(s)));
        tag.put("palette", list);
        tag.putByteArray("blocks", blocks);
        tag.put("machines", machines);
        return tag;
    }

    /** @return how many blocks were remembered, or -1 when there are too many */
    public static int remember(ServerLevel level, BlockPos a, BlockPos b) {
        BoundingBox box = BoundingBox.fromCorners(a, b);
        long size = (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
        if (size > MOST)
            return -1;
        Arena it = of(level);
        it.from = new BlockPos(box.minX(), box.minY(), box.minZ());
        it.to = new BlockPos(box.maxX(), box.maxY(), box.maxZ());
        it.palette.clear();
        it.machines = new ListTag();
        Map<BlockState, Integer> known = new HashMap<>();
        FriendlyByteBuf out = new FriendlyByteBuf(Unpooled.buffer((int) size + 1024));
        for (BlockPos p : BlockPos.betweenClosed(it.from, it.to)) {
            BlockState s = level.getBlockState(p);
            out.writeVarInt(known.computeIfAbsent(s, k -> {
                it.palette.add(k);
                return it.palette.size() - 1;
            }));
            BlockEntity be = level.getBlockEntity(p);
            if (be != null)
                it.machines.add(be.saveWithFullMetadata(level.registryAccess()));
        }
        it.blocks = new byte[out.readableBytes()];
        out.readBytes(it.blocks);
        out.release();
        it.setDirty();
        return (int) size;
    }

    /** Puts everything back over a few ticks. @return false when there is nothing to put back, or when it is already being done */
    public static boolean reset(ServerLevel level) {
        Arena it = of(level);
        if (it.palette.isEmpty() || it.busy)
            return false;
        it.busy = true;
        for (Entity e : level.getEntities((Entity) null, AABB.encapsulatingFullBlocks(it.from, it.to).inflate(4), e -> !(e instanceof Player) && !e.getTags().contains("decor") || e instanceof LegendEntity))
            e.discard();
        for (int x = it.from.getX() >> 4; x <= it.to.getX() >> 4; x++)
            for (int z = it.from.getZ() >> 4; z <= it.to.getZ() >> 4; z++)
                level.getChunk(x, z);
        it.step(level, new FriendlyByteBuf(Unpooled.wrappedBuffer(it.blocks)), BlockPos.betweenClosed(it.from, it.to).iterator());
        return true;
    }

    private void step(ServerLevel level, FriendlyByteBuf in, java.util.Iterator<BlockPos> where) {
        for (int i = 0; i < PER_TICK && where.hasNext(); i++) {
            BlockPos p = where.next();
            BlockState want = palette.get(in.readVarInt()), here = level.getBlockState(p);
            if (here == want)
                continue;
            BlockEntity be = level.getBlockEntity(p);
            if (be != null) {
                Clearable.tryClear(be);
                level.removeBlockEntity(p.immutable());
            }
            level.setBlock(p.immutable(), want.isAir() ? Blocks.AIR.defaultBlockState() : want, QUIET);
        }
        if (where.hasNext()) {
            Later.in(level, 1, () -> step(level, in, where));
            return;
        }
        for (Tag t : machines) {
            CompoundTag tag = (CompoundTag) t;
            BlockEntity be = level.getBlockEntity(new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
            if (be != null) {
                be.loadWithComponents(tag, level.registryAccess());
                be.setChanged();
                level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (Entity e : level.getEntities((Entity) null, AABB.encapsulatingFullBlocks(from, to), e -> e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.item.FallingBlockEntity))
            e.discard();
        busy = false;
    }
}
