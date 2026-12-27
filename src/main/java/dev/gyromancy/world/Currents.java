package dev.gyromancy.world;

import dev.gyromancy.Stuff;
import dev.gyromancy.entity.Grazer;
import dev.gyromancy.entity.Hollow;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Deep currents. Every amethyst geode sends out a few lines, and calcite grows along them:
 * sparse far away, dense near the geode, so the trail can be followed from cave to cave. They never reach the surface.
 * Works in worlds that already exist, because geodes are found when their chunk loads. Other natural lines are in MapLines.
 */
public final class Currents extends SavedData {
    private static final String NAME = "gyromancy_deep_currents";
    private static final int LINES = 5;
    private static final int REACH = 144;
    private static final int SAME_GEODE = 24;
    private static final int CHUNKS_PER_TICK = 6;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Factory<Currents> FACTORY = new Factory<>(Currents::new, Currents::load);
    private static final Map<ResourceKey<Level>, LongArrayFIFOQueue> LOADED = new HashMap<>();
    /** Chunks that nobody looked at since they were loaded. */
    private static final Map<ResourceKey<Level>, LongSet> WAITING = new HashMap<>();
    /** Chunks that were generated a moment ago, where ruins may still appear. */
    private static final Map<ResourceKey<Level>, LongSet> FRESH = new HashMap<>();

    /** A geode and the chunks where its calcite has already grown. */
    private static final class Geode {
        final BlockPos center;
        final LongSet grown = new LongOpenHashSet();
        List<Vec3[]> lines;
        /** Woken by a Geode Sower: it leaves the land around it as it is, and lives only as long as its crystals. */
        boolean sown;

        Geode(BlockPos center) {
            this.center = center;
        }

        List<Vec3[]> lines() {
            if (lines == null) {
                lines = new ArrayList<>();
                for (int i = 0; i < LINES; i++)
                    lines.add(trace(center, i));
            }
            return lines;
        }
    }

    private final List<Geode> geodes = new ArrayList<>();
    /** Chunks where the plants of a line are already placed. */
    private final LongSet planted = new LongOpenHashSet();
    /** Chunks where the sky ruin already stands. */
    private final LongSet sky = new LongOpenHashSet();

    /** One point per block. The path only depends on the geode, so it never changes. */
    private static Vec3[] trace(BlockPos center, int index) {
        RandomSource random = RandomSource.create(center.asLong() * 31 + index * 7919L);
        double heading = random.nextDouble() * Math.PI * 2 / LINES + index * Math.PI * 2 / LINES;
        double bend = (random.nextDouble() - 0.5) * 0.02, wave = 0.5 + random.nextDouble() * 0.5, phase = random.nextDouble() * 6;
        double slope = (random.nextDouble() - 0.5) * 0.5, roof = Math.min(center.getY() + 14, 30), floor = -54;
        int length = 96 + random.nextInt(40);
        Vec3[] points = new Vec3[length];
        Vec3 p = Vec3.atCenterOf(center);
        for (int i = 0; i < length; i++) {
            points[i] = p;
            double a = heading + bend * i + Math.sin(i * 0.07 + phase) * 0.45 * wave;
            // Deep lines turn back long before the light of day.
            if (p.y > roof && slope > 0 || p.y < floor && slope < 0)
                slope = -slope;
            double rise = i < 8 ? 0 : slope + Math.sin(i * 0.11 + phase) * 0.12;
            Vec3 step = new Vec3(Math.cos(a), rise, Math.sin(a)).normalize();
            p = p.add(step);
        }
        return points;
    }

    /** Distance between two calcite patches, which grows with the distance to the geode. */
    private static boolean growsAt(int i) {
        if (i < 6)
            return false;
        int n = 6;
        while (n < i)
            n += 2 + n / 9;
        return n == i;
    }

    // ------------------------------------------------------------------ finding geodes

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk)
            level.getServer().execute(() -> {
                ChunkPos at = event.getChunk().getPos();
                WAITING.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet()).add(at.toLong());
                LongArrayFIFOQueue queue = LOADED.computeIfAbsent(level.dimension(), k -> new LongArrayFIFOQueue());
                ChunkPos.rangeClosed(at, 1).forEach(p -> queue.enqueue(p.toLong()));
                if (event.isNewChunk())
                    FRESH.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet()).add(event.getChunk().getPos().toLong());
            });
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LOADED.remove(level.dimension());
            WAITING.remove(level.dimension());
            FRESH.remove(level.dimension());
            Flows.forget();
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level))
            return;
        LongArrayFIFOQueue queue = LOADED.get(level.dimension());
        LongSet waiting = WAITING.get(level.dimension());
        for (int i = 0, seen = 0; i < CHUNKS_PER_TICK && seen < 200 && queue != null && !queue.isEmpty(); seen++) {
            long at = queue.dequeueLong();
            if (!waiting.contains(at))
                continue;
            ChunkPos pos = new ChunkPos(at);
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null && !isInside(level, pos))
                continue; // the last neighbour to load will bring it back
            waiting.remove(at);
            if (chunk != null) {
                get(level).visit(level, chunk);
                i++;
            }
        }
        for (ServerPlayer player : level.players()) {
            if (level.getGameTime() % 400 == 0)
                creatures(level, player);
            if ((level.getGameTime() + player.getId()) % Land.EVERY == 0)
                Land.wild(level, player);
            if ((level.getGameTime() + player.getId()) % 5 == 0)
                Land.drift(level, player);
        }
    }

    /** Whether all the land around a chunk is there. A block placed at the edge of the world makes the server wait for more land. */
    private static boolean isInside(ServerLevel level, ChunkPos pos) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                if (level.getChunkSource().getChunkNow(pos.x + x, pos.z + z) == null)
                    return false;
        return true;
    }

    private static Currents get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private void visit(ServerLevel level, LevelChunk chunk) {
        LongSet fresh = FRESH.get(level.dimension());
        if (fresh != null && fresh.remove(chunk.getPos().toLong()))
            Ruins.build(level, chunk);
        if (!sky.contains(chunk.getPos().toLong()) && Ruins.buildSky(level, chunk)) {
            sky.add(chunk.getPos().toLong());
            setDirty();
        }
        if (!planted.contains(chunk.getPos().toLong()) && MapLines.plant(level, chunk)) {
            planted.add(chunk.getPos().toLong());
            setDirty();
        }
        if (geodes.removeIf(g -> g.sown && chunk.getPos().equals(new ChunkPos(g.center)) && isWhole(level, g.center) && buds(level, g.center) < BUDS))
            setDirty();
        BlockPos found = findGeode(chunk);
        if (found != null && geodes.stream().noneMatch(g -> g.center.closerThan(found, SAME_GEODE))) {
            Geode geode = new Geode(found);
            geodes.add(geode);
            setDirty();
            for (Vec3[] line : geode.lines())
                for (Vec3 p : line) {
                    LevelChunk other = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(p.x), SectionPos.blockToSectionCoord(p.z));
                    if (other != null && isInside(level, other.getPos()))
                        grow(level, geode, other);
                }
        }
        for (Geode geode : geodes)
            if (Math.abs(geode.center.getX() - chunk.getPos().getMiddleBlockX()) < REACH
                    && Math.abs(geode.center.getZ() - chunk.getPos().getMiddleBlockZ()) < REACH)
                grow(level, geode, chunk);
    }

    /** Budding amethyst that a sown geode needs, and how far apart it may be. */
    public static final int BUDS = 3;
    private static final int TOGETHER = 4;

    private static boolean isWhole(ServerLevel level, BlockPos center) {
        return level.hasChunksAt(center.offset(-TOGETHER, 0, -TOGETHER), center.offset(TOGETHER, 0, TOGETHER));
    }

    /** Budding amethyst close to a place. */
    public static int buds(Level level, BlockPos center) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-TOGETHER, -TOGETHER, -TOGETHER), center.offset(TOGETHER, TOGETHER, TOGETHER)))
            if (level.getBlockState(p).is(Blocks.BUDDING_AMETHYST))
                n++;
        return n;
    }

    /** Whether Deep lines already start around here. */
    public static boolean hasGeode(ServerLevel level, BlockPos pos) {
        return get(level).geodes.stream().anyMatch(g -> g.center.closerThan(pos, SAME_GEODE));
    }

    /** Enough budding amethyst in one place becomes a geode, with lines of its own. Returns false when there is one already, or too little. */
    public static boolean awaken(ServerLevel level, BlockPos center) {
        if (hasGeode(level, center) || buds(level, center) < BUDS)
            return false;
        Geode geode = new Geode(center.immutable());
        geode.sown = true;
        Currents all = get(level);
        all.geodes.add(geode);
        all.setDirty();
        return true;
    }

    private static BlockPos findGeode(LevelChunk chunk) {
        long x = 0, y = 0, z = 0;
        int n = 0;
        LevelChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            if (sections[s].hasOnlyAir() || !sections[s].maybeHas(b -> b.is(Blocks.BUDDING_AMETHYST)))
                continue;
            int base = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(s));
            for (int i = 0; i < 4096; i++) {
                int bx = i & 15, bz = i >> 4 & 15, by = i >> 8;
                if (sections[s].getBlockState(bx, by, bz).is(Blocks.BUDDING_AMETHYST)) {
                    x += bx;
                    y += base + by;
                    z += bz;
                    n++;
                }
            }
        }
        return n < 3 ? null : chunk.getPos().getBlockAt((int) (x / n), (int) Math.floorDiv(y, n), (int) (z / n));
    }

    // ------------------------------------------------------------------ growing calcite

    private void grow(ServerLevel level, Geode geode, LevelChunk chunk) {
        if (geode.sown || !geode.grown.add(chunk.getPos().toLong()))
            return;
        setDirty();
        for (int l = 0; l < LINES; l++) {
            Vec3[] line = geode.lines().get(l);
            for (int i = 0; i < line.length; i++) {
                BlockPos pos = BlockPos.containing(line[i]);
                if (SectionPos.blockToSectionCoord(pos.getX()) != chunk.getPos().x || SectionPos.blockToSectionCoord(pos.getZ()) != chunk.getPos().z)
                    continue;
                if (growsAt(i))
                    patch(level, chunk, pos, i < 30 ? 4 : 3, geode.center.asLong() + i);
            }
        }
    }

    private static boolean isGround(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CALCITE);
    }

    private static void patch(ServerLevel level, LevelChunk chunk, BlockPos pos, int size, long seed) {
        RandomSource random = RandomSource.create(seed);
        for (int n = 0; n < size; n++) {
            // Stay inside this chunk: a neighbour may not be ready yet.
            if (level.isInWorldBounds(pos) && new ChunkPos(pos).equals(chunk.getPos()) && isGround(chunk.getBlockState(pos)))
                level.setBlock(pos, Blocks.CALCITE.defaultBlockState(), FLAGS);
            pos = pos.relative(Direction.getRandom(random));
        }
    }

    /** Crystal grazers walk along the Wind, Hollows drift in the Ember lines of the Nether. Never a crowd around one player. */
    private static void creatures(ServerLevel level, ServerPlayer player) {
        boolean nether = level.dimensionType().ultraWarm();
        if (nether ? level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL : level.random.nextInt(3) != 0)
            return;
        Class<? extends net.minecraft.world.entity.Mob> kind = nether ? Hollow.class : Grazer.class;
        if (level.getEntitiesOfClass(kind, player.getBoundingBox().inflate(72)).size() >= (nether ? 4 : 3))
            return;
        for (int tries = 0; tries < 6; tries++) {
            Vec3 p = MapLines.somewhere(level, nether ? Current.EMBER : Current.WIND, player, 22, 60);
            if (p == null)
                return;
            // Grazers stand on the land, under the Wind that glides over it.
            BlockPos at = nether ? BlockPos.containing(p) : level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p));
            if (nether ? level.isEmptyBlock(at) && level.isEmptyBlock(at.above()) && level.isEmptyBlock(at.above(2))
                    : level.isEmptyBlock(at) && level.getBlockState(at.below()).is(BlockTags.DIRT) && level.canSeeSky(at)) {
                (nether ? Stuff.HOLLOW : Stuff.GRAZER).get().spawn(level, at, net.minecraft.world.entity.MobSpawnType.NATURAL);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ using the lines

    /** Lines of the same geode take turns in direction. */
    private static float rpm(int index) {
        return index % 2 == 0 ? Current.DEEP.rpm : -Current.DEEP.rpm;
    }

    static void collect(ServerLevel level, BlockPos pos, double reach, List<Flow> found) {
        Vec3 here = pos.getCenter();
        for (Geode geode : get(level).geodes) {
            if (Math.abs(geode.center.getX() - pos.getX()) > REACH || Math.abs(geode.center.getZ() - pos.getZ()) > REACH)
                continue;
            for (int l = 0; l < LINES; l++) {
                Vec3[] line = geode.lines().get(l);
                double best = reach * reach;
                int at = -1;
                for (int i = 0; i < line.length; i += 2) {
                    double d = line[i].distanceToSqr(here);
                    if (d < best) {
                        best = d;
                        at = i;
                    }
                }
                boolean inside = geode.center.closerThan(pos, 12);
                if (at < 0 && !inside)
                    continue;
                at = Math.max(at, 0);
                float strength = inside ? 1 : (float) (1 - Math.sqrt(best) / reach);
                found.add(new Flow(Braid.of(Current.DEEP), strength, rpm(l), Current.DEEP.stress * Flows.share(strength), geode.center.asLong() * 31 + l, line[at],
                        line[Math.min(at + 1, line.length - 1)].subtract(line[Math.min(at, line.length - 2)]).normalize(), false));
            }
        }
    }

    static void view(ServerLevel level, Vec3 eye, double range, Flows.Seen out) {
        for (Geode geode : get(level).geodes)
            for (int l = 0; l < LINES; l++) {
                Vec3[] line = geode.lines().get(l);
                List<Vec3> run = new ArrayList<>();
                for (int i = 0; i < line.length; i += 3) {
                    boolean in = line[i].closerThan(eye, range);
                    if (in)
                        run.add(line[i]);
                    if ((!in || i + 3 >= line.length) && !run.isEmpty()) {
                        if (run.size() > 1)
                            out.line(new Flow(Braid.of(Current.DEEP), 1, rpm(l), Current.DEEP.stress, geode.center.asLong() * 31 + l, run.getFirst(), Vec3.ZERO, false), i / 3 - run.size() + (in ? 1 : 0), run);
                        run = new ArrayList<>();
                    }
                }
            }
    }

    /** A random place on a Deep line near a player, or null. */
    static Vec3 somewhere(ServerLevel level, ServerPlayer player, double max) {
        List<Vec3> found = new ArrayList<>();
        for (Geode geode : get(level).geodes)
            if (geode.center.closerThan(player.blockPosition(), REACH + max))
                for (Vec3[] line : geode.lines())
                    for (int i = 6; i < line.length; i += 3)
                        if (line[i].distanceToSqr(player.position()) < max * max)
                            found.add(line[i]);
        return found.isEmpty() ? null : found.get(level.random.nextInt(found.size()));
    }

    /** The closest amethyst geode seen so far, just above its shell. */
    static BlockPos closestGeode(ServerLevel level, BlockPos from) {
        return geodesOf(level).stream().min(java.util.Comparator.comparingDouble(g -> g.distSqr(from))).orElse(null);
    }

    // ------------------------------------------------------------------ for tests

    public static List<BlockPos> geodesOf(ServerLevel level) {
        return get(level).geodes.stream().map(g -> g.center).toList();
    }

    public static List<BlockPos> lineOf(BlockPos geode, int index) {
        List<BlockPos> list = new ArrayList<>();
        for (Vec3 p : trace(geode, index))
            list.add(BlockPos.containing(p));
        return list;
    }

    // ------------------------------------------------------------------ saving

    private static Currents load(CompoundTag tag, HolderLookup.Provider lookup) {
        Currents currents = new Currents();
        for (Tag t : tag.getList("geodes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Geode geode = new Geode(BlockPos.of(c.getLong("center")));
            geode.sown = c.getBoolean("sown");
            for (long chunk : c.getLongArray("grown"))
                geode.grown.add(chunk);
            currents.geodes.add(geode);
        }
        for (long chunk : tag.getLongArray("planted"))
            currents.planted.add(chunk);
        for (long chunk : tag.getLongArray("sky"))
            currents.sky.add(chunk);
        return currents;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag list = new ListTag();
        for (Geode geode : geodes) {
            CompoundTag c = new CompoundTag();
            c.putLong("center", geode.center.asLong());
            c.putBoolean("sown", geode.sown);
            c.putLongArray("grown", geode.grown.toLongArray());
            list.add(c);
        }
        tag.put("geodes", list);
        tag.putLongArray("planted", planted.toLongArray());
        tag.putLongArray("sky", sky.toLongArray());
        return tag;
    }
}
