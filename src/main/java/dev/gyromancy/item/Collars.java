package dev.gyromancy.item;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.gyromancy.Stuff;
import dev.gyromancy.item.CollarItem.Grade;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.spell.Later;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Machines that wear a collar get more turns in the same time. */
public final class Collars {
    private static final Map<Level, Set<KineticBlockEntity>> WORN = new WeakHashMap<>();

    static void watch(KineticBlockEntity machine) {
        WORN.computeIfAbsent(machine.getLevel(), l -> Collections.newSetFromMap(new WeakHashMap<>())).add(machine);
    }

    public static void drop(BlockEntity machine) {
        if (!machine.hasData(Stuff.COLLAR.get()))
            return;
        Grade grade = machine.removeData(Stuff.COLLAR.get());
        Block.popResource(machine.getLevel(), machine.getBlockPos(), new ItemStack(Stuff.COLLARS.get(grade).get()));
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk)
            level.getServer().execute(() -> {
                for (BlockEntity be : List.copyOf(chunk.getBlockEntities().values()))
                    if (be instanceof KineticBlockEntity k && be.hasData(Stuff.COLLAR.get()))
                        watch(k);
            });
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (be instanceof KineticBlockEntity && be.getLevel() != null && !be.getLevel().isClientSide)
            drop(be);
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level))
            return;
        Set<KineticBlockEntity> worn = WORN.get(level);
        if (worn == null || worn.isEmpty())
            return;
        for (KineticBlockEntity machine : List.copyOf(worn)) {
            if (machine.isRemoved() || !machine.hasData(Stuff.COLLAR.get())) {
                worn.remove(machine);
                continue;
            }
            if (!level.isLoaded(machine.getBlockPos()))
                continue;
            Grade grade = machine.getData(Stuff.COLLAR.get());
            if (machine.getSpeed() != 0) {
                for (int i = 0; i < grade.extra; i++)
                    Later.safely(machine::tick);
                if (level.getGameTime() % 12 == 0)
                    level.sendParticles(new GlowOptions(GlowOptions.Look.SPARK, 0xFFD27A, 0.05F, 14), machine.getBlockPos().getX() + 0.5, machine.getBlockPos().getY() + 0.5,
                            machine.getBlockPos().getZ() + 0.5, 2, 0.45, 0.45, 0.45, 0.01);
            }
            if (grade.stress < 1 && level.getGameTime() % 20 == 0 && machine.hasNetwork())
                machine.getOrCreateNetwork().updateStressFor(machine, machine.calculateStressApplied() * grade.stress);
        }
    }

    private Collars() {}
}
