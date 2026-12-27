package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.Payloads.FxKind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What Legends have done to the land, remembered block by block with everything the blocks held, so that Revert can put it back. */
public final class Scars {
    private static final int KEPT = 8, HEALED_PER_TICK = 260;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Deque<Scar> ALL = new ArrayDeque<>();

    /** @param now what stands there since */
    private record Old(BlockState state, @Nullable CompoundTag inside, BlockState now) {}

    static final class Scar {
        final ServerLevel level;
        final Vec3 center;
        private final Map<BlockPos, Old> blocks = new HashMap<>();
        private double reach;
        boolean closed;

        private Scar(ServerLevel level, Vec3 center) {
            this.level = level;
            this.center = center;
        }

        /** Puts another block in the place of this one, if magic may. Nothing drops, and nothing around notices. */
        boolean put(Strike k, BlockPos at, BlockState now) {
            BlockPos pos = at.immutable();
            if (!level.isInWorldBounds(pos) || !level.isLoaded(pos))
                return false;
            BlockState was = level.getBlockState(pos);
            if (was == now || was.isAir() && now.isAir() || was.getDestroySpeed(level, pos) < 0 || !Rulebook.legendsBreak() || !Effects.mayChange(k, pos))
                return false;
            CompoundTag inside = null;
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                inside = be.saveWithFullMetadata(level.registryAccess());
                Clearable.tryClear(be);
                level.removeBlockEntity(pos);
            }
            if (blocks.isEmpty()) {
                ALL.push(this);
                while (ALL.size() > KEPT)
                    ALL.removeLast();
            }
            Old first = blocks.get(pos);
            blocks.put(pos, first == null ? new Old(was, inside, now) : new Old(first.state, first.inside, now));
            reach = Math.max(reach, pos.getCenter().distanceTo(center));
            level.setBlock(pos, now, QUIET);
            return true;
        }

        /** Remembers something that has already changed. */
        void note(BlockPos pos, BlockState was) {
            BlockState now = level.getBlockState(pos);
            if (now != was && !blocks.isEmpty())
                blocks.putIfAbsent(pos.immutable(), new Old(was, null, now));
        }

        boolean erase(Strike k, BlockPos pos) {
            return put(k, pos, Blocks.AIR.defaultBlockState());
        }
    }

    static Scar open(ServerLevel level, Vec3 center) {
        return new Scar(level, center);
    }

    static void forget() {
        ALL.clear();
    }

    /** Closes the last wound around here. Returns false when there is none. */
    static boolean heal(Strike k) {
        Scar scar = ALL.stream().filter(s -> s.closed && s.level == k.level && !s.blocks.isEmpty()
                && Math.min(s.center.distanceTo(k.center), s.center.distanceTo(k.caster.position())) < s.reach + 24).findFirst().orElse(null);
        if (scar == null)
            return false;
        ALL.remove(scar);
        // Whole blocks first and from the ground up, so that torches and doors find something to hold on to.
        List<Map.Entry<BlockPos, Old>> todo = new ArrayList<>(scar.blocks.entrySet());
        todo.sort(Comparator.comparing((Map.Entry<BlockPos, Old> e) -> !e.getValue().state.isCollisionShapeFullBlock(scar.level, e.getKey())).thenComparingInt(e -> e.getKey().getY()));
        Effects.sound(k, SoundEvents.BEACON_ACTIVATE, 1, 0.6F);
        k.src.show(FxKind.PILLAR, scar.center, new Vec3(0, 1, 0), 4, Glyph.REVERT.color, 0xFFFFFF, 40, List.of(Glyph.REVERT));
        heal(k, scar, todo, 0);
        return true;
    }

    private static void heal(Strike k, Scar scar, List<Map.Entry<BlockPos, Old>> todo, int from) {
        int to = Math.min(todo.size(), from + HEALED_PER_TICK);
        for (var e : todo.subList(from, to)) {
            BlockPos pos = e.getKey();
            Old old = e.getValue();
            BlockState here = scar.level.getBlockState(pos);
            // Whatever someone has built there since stays.
            if (!scar.level.isLoaded(pos) || !here.canBeReplaced() && !here.is(old.now.getBlock()))
                continue;
            scar.level.setBlock(pos, old.state, QUIET);
            BlockEntity be = old.inside == null ? null : scar.level.getBlockEntity(pos);
            if (be != null) {
                // A machine finds its own place in the network again.
                for (String stale : new String[] {"Source", "Network", "Speed"})
                    old.inside.remove(stale);
                be.loadWithComponents(old.inside, scar.level.registryAccess());
                be.setChanged();
                scar.level.sendBlockUpdated(pos, old.state, old.state, Block.UPDATE_CLIENTS);
            }
            if ((pos.hashCode() & 15) == 0)
                Effects.sparkle(k, pos.getCenter(), Glyph.REVERT, 2);
        }
        if (to < todo.size())
            Later.in(scar.level, 1, () -> heal(k, scar, todo, to));
        else
            Effects.sound(k, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8F);
    }

    private Scars() {}
}
