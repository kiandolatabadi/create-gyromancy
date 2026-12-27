package dev.gyromancy.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Natural lines that are computed from the seed: Wind over open land, Tide in rivers and seas, Sky high above,
 * Ember in the Nether and Void in the End. One line starts in every square of the map. Deep lines are in Currents.
 */
final class MapLines {
    private enum Field {
        WIND(Current.WIND, 128, 300, 0x57494E44L), TIDE(Current.TIDE, 104, 300, 0x54494445L), SKY(Current.SKY, 288, 420, 0x534B5921L),
        EMBER(Current.EMBER, 112, 260, 0x454D4245L), VOID(Current.VOID, 128, 300, 0x564F4944L);

        final Current kind;
        final int square, length;
        final long salt;

        Field(Current kind, int square, int length, long salt) {
            this.kind = kind;
            this.square = square;
            this.length = length;
            this.salt = salt;
        }

        boolean isIn(ServerLevel level) {
            return switch (this) {
                case EMBER -> level.dimensionType().ultraWarm();
                case VOID -> level.dimension() == Level.END;
                default -> level.dimensionType().natural();
            };
        }
    }

    /** Points have the height of the line, except for Wind, which follows the ground. */
    private record Line(Field field, long id, float rpm, float stress, Vec3[] points, double minX, double minZ, double maxX, double maxZ) {
        boolean passes(double x, double z, double margin) {
            return x > minX - margin && x < maxX + margin && z > minZ - margin && z < maxZ + margin;
        }
    }

    private static final Map<Long, Line> LINES = new ConcurrentHashMap<>();
    private static final Block[] FLOWERS = {Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY};

    private static Line start(ServerLevel level, Field field, int i, int j) {
        long key = level.getSeed() ^ i * 341873128712L ^ j * 132897987541L ^ field.salt;
        return LINES.computeIfAbsent(key, k -> trace(field, k, RandomSource.create(k), i * field.square, j * field.square, level.getSeaLevel()));
    }

    /** Lines that may pass within some distance of a place. */
    private static List<Line> near(ServerLevel level, double x, double z, double margin) {
        List<Line> lines = new ArrayList<>();
        for (Field field : Field.values()) {
            if (!field.isIn(level))
                continue;
            int sx = Mth.floor(x / field.square), sz = Mth.floor(z / field.square), far = Mth.ceil((field.length + margin) / field.square);
            for (int i = sx - far; i <= sx + far; i++)
                for (int j = sz - far; j <= sz + far; j++) {
                    Line line = start(level, field, i, j);
                    if (line.passes(x, z, margin))
                        lines.add(line);
                }
        }
        return lines;
    }

    private static Line trace(Field field, long id, RandomSource random, int x, int z, int sea) {
        Vec3[] points = new Vec3[field.length];
        Vec3 p = new Vec3(x + random.nextInt(field.square) + 0.5, 0, z + random.nextInt(field.square) + 0.5);
        double heading = random.nextDouble() * Math.PI * 2, bend = (random.nextDouble() - 0.5) * 0.008, phase = random.nextDouble() * 6;
        double base = switch (field) {
            case WIND -> 0;
            case TIDE -> sea - 0.5;
            case SKY -> 196 + random.nextInt(20);
            case EMBER -> 38 + random.nextInt(26);
            case VOID -> 60 + random.nextInt(12);
        };
        for (int i = 0; i < field.length; i++) {
            double wave = field == Field.WIND || field == Field.TIDE ? 0 : Math.sin(i * 0.05 + phase) * 3;
            points[i] = p.add(0, base + wave, 0);
            double a = heading + bend * i + Math.sin(i * 0.02 + phase) * 0.6;
            p = p.add(Math.cos(a), 0, Math.sin(a));
        }
        double minX = Double.MAX_VALUE, minZ = minX, maxX = -minX, maxZ = -minX;
        for (Vec3 q : points) {
            minX = Math.min(minX, q.x);
            minZ = Math.min(minZ, q.z);
            maxX = Math.max(maxX, q.x);
            maxZ = Math.max(maxZ, q.z);
        }
        // Some lines are wide and some are thin.
        float width = 0.75F + random.nextFloat() * random.nextFloat();
        return new Line(field, id, (random.nextBoolean() ? 1 : -1) * field.kind.rpm, Math.round(field.kind.stress * width / 50) * 50, points, minX, minZ, maxX, maxZ);
    }

    static void forget() {
        LINES.clear();
    }

    private static boolean runsHere(ServerLevel level, Field field, BlockPos pos) {
        return field != Field.WIND && field != Field.TIDE || runsIn(field, level.getBiome(pos));
    }

    private static boolean runsIn(Field field, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        if (field != Field.WIND && field != Field.TIDE)
            return true;
        // Tide owns the water, Wind owns all the rest of the land.
        boolean wet = biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) || biome.is(Tags.Biomes.IS_SWAMP);
        return wet == (field == Field.TIDE);
    }

    private static double height(ServerLevel level, Line line, int i) {
        if (line.field != Field.WIND)
            return line.points[i].y;
        double[] h = glide(level, line, i / STEP, i / STEP + 1);
        return Mth.lerp(i % STEP / (double) STEP, h[0], h[1]);
    }

    /** Lines are looked at every few blocks. */
    private static final int STEP = 3;
    private static final int[] SOFT = {1, 3, 4, 3, 1};

    /**
     * How high the Wind blows, at each step from one to another. It glides over the land instead of copying it: tree trunks and other
     * narrow things are ignored, cliffs become slopes, and it never goes under the ground.
     */
    private static double[] glide(ServerLevel level, Line line, int from, int to) {
        int edge = 6, n = to - from + 1;
        double[] raw = new double[n + 2 * edge];
        for (int s = 0; s < raw.length; s++) {
            Vec3 p = line.points[Mth.clamp((from + s - edge) * STEP, 0, line.points.length - 1)];
            int x = Mth.floor(p.x), z = Mth.floor(p.z);
            LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4); // never waits for land that is still being made
            raw[s] = chunk == null ? Double.NaN : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        }
        double[] bare = widest(narrowest(raw, 1), 1), over = widest(bare, 2), out = new double[n];
        for (int s = 0; s < n; s++) {
            double sum = 0, weight = 0;
            for (int k = -2; k <= 2; k++)
                if (!Double.isNaN(over[s + edge + k])) {
                    sum += over[s + edge + k] * SOFT[k + 2];
                    weight += SOFT[k + 2];
                }
            out[s] = weight == 0 ? level.getMinBuildHeight() : sum / weight + 1.3;
        }
        return out;
    }

    /** The lowest value around each one. Places that aren't loaded don't count. */
    private static double[] narrowest(double[] a, int around) {
        double[] out = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            out[i] = Double.NaN;
            for (int k = Math.max(0, i - around); k <= Math.min(a.length - 1, i + around); k++)
                if (!(a[k] >= out[i]) && !Double.isNaN(a[k]))
                    out[i] = a[k];
        }
        return out;
    }

    private static double[] widest(double[] a, int around) {
        double[] out = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            out[i] = Double.NaN;
            for (int k = Math.max(0, i - around); k <= Math.min(a.length - 1, i + around); k++)
                if (!(a[k] <= out[i]) && !Double.isNaN(a[k]))
                    out[i] = a[k];
        }
        return out;
    }

    /** The closest place where a line of this current really runs. Looks at the terrain without building it. */
    static BlockPos closest(ServerLevel level, Current kind, BlockPos from, int far, int step) {
        var noise = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        BlockPos best = null;
        for (Field field : Field.values()) {
            if (field.kind != kind || !field.isIn(level))
                continue;
            int sx = Mth.floor((double) from.getX() / field.square), sz = Mth.floor((double) from.getZ() / field.square), n = far / field.square + 1;
            for (int a = sx - n; a <= sx + n; a++)
                for (int b = sz - n; b <= sz + n; b++) {
                    Line line = start(level, field, a, b);
                    for (int i = 0; i < line.points.length; i += step) {
                        Vec3 p = line.points[i];
                        int x = Mth.floor(p.x), z = Mth.floor(p.z);
                        double d = Mth.square(x - from.getX()) + Mth.square(z - from.getZ());
                        if (d > (double) far * far || best != null && d >= Mth.square(best.getX() - from.getX()) + Mth.square(best.getZ() - from.getZ()))
                            continue;
                        var biome = level.getUncachedNoiseBiome(x >> 2, field == Field.WIND || field == Field.TIDE ? 16 : (int) p.y >> 2, z >> 2);
                        if (runsIn(field, biome))
                            best = new BlockPos(x, field == Field.WIND ? noise.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random) + 1 : (int) p.y + 1, z);
                    }
                }
        }
        return best;
    }

    // ------------------------------------------------------------------ asking about lines

    static void collect(ServerLevel level, BlockPos pos, double reach, List<Flow> found) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        for (Line line : near(level, x, z, reach)) {
            double best = reach * reach;
            int at = -1;
            for (int i = 0; i < line.points.length; i += 2) {
                double d = Mth.square(line.points[i].x - x) + Mth.square(line.points[i].z - z);
                if (d < best) {
                    best = d;
                    at = i;
                }
            }
            if (at < 0)
                continue;
            double h = height(level, line, at), far = Math.sqrt(best + Mth.square(Math.max(0, Math.abs(h - y) - 2)));
            if (far >= reach || !runsHere(level, line.field, BlockPos.containing(line.points[at].x, h, line.points[at].z)))
                continue;
            Vec3 next = line.points[Math.min(at + 1, line.points.length - 1)], here = line.points[Math.max(0, Math.min(at, line.points.length - 2))];
            float strength = (float) (1 - far / reach);
            found.add(new Flow(Braid.of(line.field.kind), strength, line.rpm, line.stress * Flows.share(strength), line.id, new Vec3(line.points[at].x, h, line.points[at].z),
                    next.subtract(here).multiply(1, 0, 1).normalize(), false));
        }
    }

    /** Every piece of line within a distance, as a list of points, for the lens. */
    static void view(ServerLevel level, Vec3 eye, double range, Flows.Seen out) {
        for (Line line : near(level, eye.x, eye.z, Math.max(range, 156))) {
            double wide = line.field == Field.SKY ? 156 : range;
            if (!line.passes(eye.x, eye.z, wide))
                continue;
            List<Vec3> run = new ArrayList<>();
            double[] wind = line.field == Field.WIND ? glide(level, line, 0, (line.points.length - 1) / STEP) : null;
            for (int i = 0; i < line.points.length; i += STEP) {
                Vec3 p = line.points[i];
                boolean in = Mth.square(p.x - eye.x) + Mth.square(p.z - eye.z) < wide * wide;
                if (in) {
                    double h = wind != null ? wind[i / STEP] : p.y;
                    in = Math.abs(h - eye.y) < (line.field == Field.SKY ? 200 : range) && runsHere(level, line.field, BlockPos.containing(p.x, h, p.z));
                    if (in)
                        run.add(new Vec3(p.x, h, p.z));
                }
                if (!in || i + STEP >= line.points.length) {
                    if (run.size() > 1)
                        out.line(new Flow(Braid.of(line.field.kind), 1, line.rpm, line.stress, line.id, run.getFirst(), Vec3.ZERO, false), i / STEP - run.size() + (in ? 1 : 0), run);
                    run = new ArrayList<>();
                }
            }
        }
    }

    // ------------------------------------------------------------------ what grows along them

    /** Plants what shows a line without any tool. Returns false when none crosses this chunk. */
    static boolean plant(ServerLevel level, LevelChunk chunk) {
        boolean crossed = false;
        for (Line line : near(level, chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ(), 10))
            for (int i = 0; i < line.points.length; i++) {
                int x = Mth.floor(line.points[i].x), z = Mth.floor(line.points[i].z);
                if (SectionPos.blockToSectionCoord(x) != chunk.getPos().x || SectionPos.blockToSectionCoord(z) != chunk.getPos().z)
                    continue;
                crossed = true;
                if (i % 9 != 0)
                    continue;
                if (line.field == Field.WIND)
                    flower(level, chunk, new BlockPos(x, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15), z), i / 9);
                else if (line.field == Field.TIDE)
                    lily(level, chunk, new BlockPos(x, level.getSeaLevel() - 1, z));
                else if (line.field == Field.EMBER)
                    ember(level, chunk, new BlockPos(x, Mth.floor(line.points[i].y), z));
                else if (line.field == Field.VOID && i % 18 == 0)
                    chorus(level, chunk, new BlockPos(x, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15), z));
            }
        return crossed;
    }

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static void flower(ServerLevel level, LevelChunk chunk, BlockPos ground, int n) {
        BlockState above = chunk.getBlockState(ground.above());
        if (chunk.getBlockState(ground).is(Blocks.GRASS_BLOCK) && (above.isAir() || above.is(Blocks.SHORT_GRASS)) && runsHere(level, Field.WIND, ground))
            level.setBlock(ground.above(), FLOWERS[n % FLOWERS.length].defaultBlockState(), QUIET);
    }

    private static void lily(ServerLevel level, LevelChunk chunk, BlockPos water) {
        if (chunk.getBlockState(water).getFluidState().is(Fluids.WATER) && chunk.getBlockState(water.above()).isAir() && runsHere(level, Field.TIDE, water))
            level.setBlock(water.above(), Blocks.LILY_PAD.defaultBlockState(), QUIET);
    }

    /** The Nether's floor cracks open under a line. */
    private static void ember(ServerLevel level, LevelChunk chunk, BlockPos from) {
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < 24 && p.getY() > 32; i++, p.move(0, -1, 0))
            if (chunk.getBlockState(p).is(Blocks.NETHERRACK) && chunk.getBlockState(p.above()).isAir()) {
                level.setBlock(p, Blocks.MAGMA_BLOCK.defaultBlockState(), QUIET);
                return;
            }
    }

    private static void chorus(ServerLevel level, LevelChunk chunk, BlockPos ground) {
        if (chunk.getBlockState(ground).is(Blocks.END_STONE) && chunk.getBlockState(ground.above()).isAir() && Math.abs(ground.getX()) + Math.abs(ground.getZ()) > 600)
            level.setBlock(ground.above(), Blocks.CHORUS_FLOWER.defaultBlockState(), QUIET);
    }

    /** Whether a line of this current passes over or under a column. */
    static boolean above(ServerLevel level, Current kind, double x, double z, double within) {
        for (Line line : near(level, x, z, within))
            if (line.field.kind == kind)
                for (int i = 0; i < line.points.length; i += 4)
                    if (Mth.square(line.points[i].x - x) + Mth.square(line.points[i].z - z) < within * within)
                        return true;
        return false;
    }

    /** A random place on a line of this current, not too close to a player and not too far. Null when there is none. */
    static Vec3 somewhere(ServerLevel level, Current kind, ServerPlayer player, double min, double max) {
        List<Vec3> found = new ArrayList<>();
        for (Line line : near(level, player.getX(), player.getZ(), max)) {
            if (line.field.kind != kind)
                continue;
            for (int i = 0; i < line.points.length; i += 5) {
                Vec3 p = line.points[i];
                double flat = Mth.square(p.x - player.getX()) + Mth.square(p.z - player.getZ());
                if (flat < min * min || flat > max * max || !level.isLoaded(BlockPos.containing(p.x, player.getY(), p.z)))
                    continue;
                double y = height(level, line, i);
                if ((kind == Current.SKY || Math.abs(y - player.getY()) < max) && runsHere(level, line.field, BlockPos.containing(p.x, y, p.z)))
                    found.add(new Vec3(p.x, y, p.z));
            }
        }
        return found.isEmpty() ? null : found.get(level.random.nextInt(found.size()));
    }

    private MapLines() {}
}
