package dev.gyromancy.spell;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

/** Runs things a few ticks from now. */
public final class Later {
    private record Job(ServerLevel level, long time, Runnable run) {}

    private static final Logger LOG = LogUtils.getLogger();
    /** Tests want to hear about every problem. */
    private static final boolean STRICT = Boolean.getBoolean("gyromancy.strict");
    private static final List<Job> JOBS = new ArrayList<>();

    public static void in(ServerLevel level, int ticks, Runnable run) {
        if (ticks <= 0)
            safely(run);
        else
            JOBS.add(new Job(level, level.getGameTime() + ticks, run));
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (JOBS.isEmpty() || !(event.getLevel() instanceof ServerLevel level))
            return;
        List<Job> due = JOBS.stream().filter(j -> j.level == level && j.time <= level.getGameTime()).toList();
        JOBS.removeAll(due);
        due.forEach(j -> safely(j.run));
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        // Another world has its own clock: nothing learnt in this one may be used there.
        JOBS.clear();
        Strike.forget();
        Loot.forget();
        Scars.forget();
        Timeline.forget();
        HeldBreath.forget();
        Feats.forget();
        Sharing.forget();
        dev.gyromancy.item.Plates.forget();
        dev.gyromancy.world.Breath.forget();
        dev.gyromancy.block.PylonBlock.forget();
    }

    /** With endless combinations, one odd spell must never take the world down: it is dropped and written to the log. */
    public static void safely(Runnable run) {
        try {
            run.run();
        } catch (RuntimeException e) {
            if (STRICT)
                throw e;
            LOG.error("A spell went wrong and was dropped", e);
        }
    }

    private Later() {}
}
