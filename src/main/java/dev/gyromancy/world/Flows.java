package dev.gyromancy.world;

import dev.gyromancy.block.CouplingBlockEntity;
import dev.gyromancy.block.PylonBlockEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Answers one question: which currents run here? Natural lines, lines bent by pylons and lines made by Wellsprings all count. */
public final class Flows {
    /** How far a line is felt. */
    public static final double REACH = 8;
    private static final float CROSSING = 0.25F;
    /** The Deep fills whatever drinks from it this much faster than any other current. */
    private static final int DEEP = 4;

    /** A line that a spinning Wellspring pours out. It fades when the Wellspring stops renewing it. */
    public record Spring(Current kind, float rpm, float stress, Vec3 from, Vec3 to, long until) {}

    /** Receives a piece of line, and which point of the whole line it starts with. */
    public interface Seen {
        void line(Flow flow, int start, List<Vec3> points);
    }

    private static final Map<Level, Set<PylonBlockEntity>> PYLONS = new WeakHashMap<>();
    private static final Map<Level, Set<CouplingBlockEntity>> SENDERS = new WeakHashMap<>();
    private static final Map<Level, Map<Long, Spring>> SPRINGS = new WeakHashMap<>();

    public static Set<PylonBlockEntity> pylons(Level level) {
        return PYLONS.computeIfAbsent(level, l -> Collections.newSetFromMap(new WeakHashMap<>()));
    }

    /** Copper couplings that feed a shaft into their line. */
    public static Set<CouplingBlockEntity> senders(Level level) {
        return SENDERS.computeIfAbsent(level, l -> Collections.newSetFromMap(new WeakHashMap<>()));
    }

    public static void pour(ServerLevel level, long id, Spring spring) {
        SPRINGS.computeIfAbsent(level, l -> new HashMap<>()).put(id, spring);
    }

    static void forget() {
        SPRINGS.clear();
        MapLines.forget();
    }

    // ------------------------------------------------------------------ asking

    /** Every line felt here, the strongest first. */
    public static List<Flow> near(ServerLevel level, BlockPos pos, double reach) {
        List<Flow> found = natural(level, pos, reach);
        for (PylonBlockEntity pylon : List.copyOf(pylons(level)))
            pylon.collect(pos, reach, found);
        found.sort(Comparator.comparingDouble(Flow::strength).reversed());
        return found;
    }

    /** Lines that no pylon carries: natural ones and those of Wellsprings. */
    public static List<Flow> natural(ServerLevel level, BlockPos pos, double reach) {
        List<Flow> found = new ArrayList<>();
        Currents.collect(level, pos, reach, found);
        MapLines.collect(level, pos, reach, found);
        Map<Long, Spring> springs = SPRINGS.getOrDefault(level, Map.of());
        springs.entrySet().removeIf(e -> e.getValue().until < level.getGameTime());
        springs.forEach((id, s) -> segment(Braid.of(s.kind), s.rpm, s.stress, id, s.from, s.to, pos, reach, true, found));
        found.sort(Comparator.comparingDouble(Flow::strength).reversed());
        return found;
    }

    /** Everything that runs here as one. Different currents blend where they cross. */
    @Nullable
    public static Flow at(ServerLevel level, BlockPos pos, double reach) {
        return blend(near(level, pos, reach));
    }

    /** One current only, taken out of whatever runs here. From a braid it gives its own speed and its own part of the strength. */
    @Nullable
    public static Flow only(ServerLevel level, BlockPos pos, double reach, Current kind) {
        for (Flow f : near(level, pos, reach)) {
            if (!f.has(kind))
                continue;
            List<Current> all = f.braid().pures();
            if (all.size() == 1)
                return f;
            float sum = 0;
            for (Current c : all)
                sum += c.stress;
            return new Flow(Braid.of(kind), f.strength(), Math.copySign(kind.rpm, f.rpm()), f.stress() * kind.stress / sum, f.line(), f.point(), f.along(), f.held());
        }
        return null;
    }

    /** The strongest line, and every other current that runs close enough to it. */
    @Nullable
    public static Flow blend(List<Flow> flows) {
        Flow sum = null;
        for (Flow f : flows)
            if (sum == null)
                sum = f;
            else if (f.strength() >= CROSSING && (f.braid().bits() & ~sum.braid().bits()) != 0)
                sum = sum.with(f);
        return sum;
    }

    /** How well a wand or a machine drinks here: 0 without any line, up to 1, and up to 4 in the Deep or near a nexus that holds it. */
    public static float drink(ServerLevel level, BlockPos pos) {
        Flow f = at(level, pos, REACH);
        Braid around = dev.gyromancy.block.NexusBlock.felt(level, pos);
        float strength = Math.max(f == null ? 0 : f.strength(), around.isEmpty() ? 0 : 1);
        return strength * (f != null && f.has(Current.DEEP) || around.has(Current.DEEP) ? DEEP : 1);
    }

    /** Adds a straight piece of line when it passes close enough. */
    public static void segment(Braid braid, float rpm, float stress, long id, Vec3 a, Vec3 b, BlockPos pos, double reach, boolean held, List<Flow> found) {
        Vec3 p = pos.getCenter(), ab = b.subtract(a);
        double t = ab.lengthSqr() < 1.0E-4 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        Vec3 at = a.add(ab.scale(t));
        double far = at.distanceTo(p);
        if (far < reach) {
            float strength = (float) (1 - far / reach);
            found.add(new Flow(braid, strength, rpm, stress * share(strength), id, at, ab.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : ab.normalize(), held));
        }
    }

    /** Within a third of its reach, a line gives everything it has. */
    static float share(float strength) {
        return Math.min(1, strength * 1.5F);
    }

    /** The lines around an eye: those that pylons hold and Wellsprings pour for everyone, the wild ones only for whoever has a lens. */
    public static void view(ServerLevel level, Vec3 eye, double range, boolean wild, Seen out) {
        if (wild) {
            Currents.view(level, eye, range, out);
            MapLines.view(level, eye, range, out);
        }
        SPRINGS.getOrDefault(level, Map.of()).forEach((id, s) -> {
            if (s.from.closerThan(eye, range * 2))
                out.line(new Flow(Braid.of(s.kind), 1, s.rpm, s.stress, id, s.from, Vec3.ZERO, false), 0, List.of(s.from, s.to));
        });
        for (PylonBlockEntity pylon : List.copyOf(pylons(level)))
            pylon.view(eye, range, out);
    }

    private Flows() {}
}
