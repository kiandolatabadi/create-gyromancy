package dev.gyromancy.world;

import com.simibubi.create.AllBlocks;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.ReaderBlock;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.entity.Sentinel;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.wand.RuneItem;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Old places. Small ones stand in the middle of a chunk and only appear in land nobody has seen yet.
 * The Confluence is so high up that it also appears above old land. What they hold is always the same.
 */
public final class Ruins {
    private enum Kind {
        CAMP(14, 0x43414D50L), STONE(14, 0x53544F4EL), WHEEL(16, 0x5748454CL), OBSERVATORY(24, 0x4F425345L), BEACON(34, 0x42454143L);

        /** One in each square of this many chunks. */
        final int square;
        final long salt;

        Kind(int square, long salt) {
            this.square = square;
            this.salt = salt;
        }
    }

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SKY_SQUARE = 2400, SKY_Y = 226, SKY_RADIUS = 27;

    // ------------------------------------------------------------------ small ruins

    /** Builds what belongs in the middle of a chunk that was just generated. */
    static void build(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.OVERWORLD)
            return;
        int cx = chunk.getPos().x, cz = chunk.getPos().z;
        for (Kind kind : Kind.values()) {
            int sx = Math.floorDiv(cx, kind.square), sz = Math.floorDiv(cz, kind.square);
            RandomSource random = RandomSource.create(level.getSeed() ^ sx * 341873128712L ^ sz * 132897987541L ^ kind.salt);
            if (cx != sx * kind.square + random.nextInt(kind.square) || cz != sz * kind.square + random.nextInt(kind.square))
                continue;
            int x = chunk.getPos().getMiddleBlockX(), z = chunk.getPos().getMiddleBlockZ();
            BlockPos ground = new BlockPos(x, chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15), z);
            boolean dry = level.getFluidState(ground.above()).isEmpty() && !level.getBiome(ground).is(BiomeTags.IS_OCEAN) && ground.getY() >= level.getSeaLevel() - 1;
            switch (kind) {
                case CAMP -> {
                    if (dry && isFlat(chunk, ground))
                        camp(level, ground.above());
                }
                case STONE -> {
                    if (dry)
                        stones(level, ground.above(), random);
                }
                case WHEEL -> {
                    if (dry && isFlat(chunk, ground))
                        wheel(level, ground.above(), random);
                }
                case OBSERVATORY -> observatory(level, new BlockPos(x, Math.min(ground.getY() - 14, 8 + random.nextInt(24)), z));
                case BEACON -> beacon(level, new BlockPos(x, 150 + random.nextInt(20), z), random);
            }
        }
    }

    /** Builds one of the small ruins right here, whatever the land looks like. */
    public static void show(ServerLevel level, BlockPos at, String name) {
        RandomSource random = RandomSource.create(at.asLong());
        switch (Kind.valueOf(name)) {
            case CAMP -> camp(level, at);
            case STONE -> stones(level, at, random);
            case WHEEL -> wheel(level, at, random);
            case OBSERVATORY -> observatory(level, at);
            case BEACON -> beacon(level, at, random);
        }
    }

    private static boolean isFlat(LevelChunk chunk, BlockPos ground) {
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            BlockPos p = ground.relative(d, 5);
            if (Math.abs(chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX() & 15, p.getZ() & 15) - ground.getY()) > 2)
                return false;
        }
        return true;
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, FLAGS);
    }

    /** Fills down to the ground, so that nothing floats. */
    private static void foot(ServerLevel level, BlockPos pos, BlockState state) {
        for (int i = 0; i < 5 && level.getBlockState(pos.below(i)).canBeReplaced(); i++)
            put(level, pos.below(i), state);
    }

    private static void chest(ServerLevel level, BlockPos pos, Direction facing, ItemStack... items) {
        put(level, pos, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest)
            for (int i = 0; i < items.length; i++)
                chest.setItem((i * 5 + 4) % 27, items[i]);
    }

    private static ItemStack some(net.minecraft.world.level.ItemLike item, int n) {
        return new ItemStack(item, n);
    }

    /** A tent, a fire that still smokes, and the things of someone who measured the lines. */
    private static void camp(ServerLevel level, BlockPos o) {
        for (int x = -2; x <= 2; x++)
            for (int z = -4; z <= -1; z++) {
                foot(level, o.offset(x, -1, z), Blocks.COARSE_DIRT.defaultBlockState());
                for (int y = 0; y < 4; y++)
                    put(level, o.offset(x, y, z), Blocks.AIR.defaultBlockState());
                int h = 2 - Math.abs(x);
                put(level, o.offset(x, h, z), (Math.abs(x) % 2 == 0 ? Blocks.PURPLE_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
            }
        put(level, o.offset(0, 0, -4), Blocks.SPRUCE_FENCE.defaultBlockState());
        put(level, o.offset(0, 1, -4), Blocks.SPRUCE_FENCE.defaultBlockState());
        chest(level, o.offset(1, 0, -3), Direction.SOUTH, some(Stuff.CURRENT_LENS.get(), 1), some(Stuff.RESONANT_CRYSTAL.get(), 2), some(Items.AMETHYST_SHARD, 6), some(Items.BREAD, 4),
                some(Stuff.RESONANT_ANDESITE.get(), 3), some(Items.MAP, 1));
        put(level, o.offset(-1, 0, -3), Blocks.LIGHT_GRAY_CARPET.defaultBlockState());
        foot(level, o.offset(0, -1, 2), Blocks.COARSE_DIRT.defaultBlockState());
        put(level, o.offset(0, 0, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        put(level, o.offset(2, 0, 2), Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        put(level, o.offset(-3, 0, 1), AllBlocks.COGWHEEL.getDefaultState());
        put(level, o.offset(-3, 1, 1), Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        put(level, o.offset(3, 0, -1), Blocks.LECTERN.defaultBlockState());
        put(level, o.offset(3, 0, 0), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    /** Three tall stones. The middle one remembers a reaction. */
    private static void stones(ServerLevel level, BlockPos o, RandomSource random) {
        int[][] places = {{0, 0, 3}, {-3, 1, 2}, {3, 1, 1}, {-1, -3, 1}};
        for (int[] p : places) {
            BlockPos b = new BlockPos(o.getX() + p[0], level.getHeight(Heightmap.Types.OCEAN_FLOOR, o.getX() + p[0], o.getZ() + p[1]), o.getZ() + p[1]);
            foot(level, b.below(), Blocks.DEEPSLATE_TILES.defaultBlockState());
            for (int y = 0; y < p[2]; y++)
                put(level, b.above(y), p[0] == 0 && p[1] == 0 && y == 1 ? Stuff.STANDING_STONE.get().defaultBlockState()
                        : (random.nextInt(3) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.CHISELED_DEEPSLATE).defaultBlockState());
        }
    }

    /** Strong spells that lost one rune, with the place of the missing one. */
    private static final List<List<Glyph>> DESIGNS = List.of(
            List.of(Glyph.SELF, Glyph.AREA, Glyph.GROW), List.of(Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME), List.of(Glyph.TOUCH, Glyph.BOLT, Glyph.BREAK), List.of(Glyph.SELF, Glyph.AREA, Glyph.LIGHT));

    private static void wheel(ServerLevel level, BlockPos o, RandomSource random) {
        List<Glyph> design = DESIGNS.get(random.nextInt(DESIGNS.size()));
        int missing = random.nextInt(2);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                foot(level, o.offset(x, -1, z), (random.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.POLISHED_ANDESITE).defaultBlockState());
                for (int y = 0; y < 5; y++)
                    put(level, o.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        // A shaft from the crank on the west side, through the hub, with a reader above it.
        for (int side = -2; side <= 2; side += 4)
            for (int y = 0; y < 2; y++)
                put(level, o.offset(side, y, 0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        put(level, o.offset(-1, 2, 0), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        put(level, o.offset(1, 2, 0), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        put(level, o.offset(-2, 2, 0), AllBlocks.HAND_CRANK.getDefaultState().setValue(BlockStateProperties.FACING, Direction.WEST));
        put(level, o.offset(0, 2, 0), Gyromancy.HUBS.get(SpellHubBlock.Size.ANDESITE).get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        if (level.getBlockEntity(o.offset(0, 2, 0)) instanceof SpellHubBlockEntity hub)
            for (int i = 0; i < design.size(); i++)
                if (i != missing)
                    hub.place(design.get(i));
        put(level, o.offset(0, 2, 2), Gyromancy.READER.get().defaultBlockState().setValue(ReaderBlock.FACING, Direction.SOUTH));
        put(level, o.offset(0, 1, 2), Blocks.POLISHED_ANDESITE.defaultBlockState());
        put(level, o.offset(0, 0, 2), Blocks.POLISHED_ANDESITE.defaultBlockState());
        chest(level, o.offset(2, 0, 2), Direction.SOUTH, RuneItem.of(design.get(missing)), some(Items.AMETHYST_SHARD, 12), some(Gyromancy.BLANK_RUNE.get(), 4), some(Stuff.AMETHYST_DUST.get(), 5));
    }

    /** A round room of calcite deep down, guarded, with an ancient hub that casts twice for each turn. */
    private static void observatory(ServerLevel level, BlockPos o) {
        int r = 6;
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = -1; y <= 6; y++) {
                    double d = Math.sqrt(x * x + z * z + Mth.square(Math.max(0, y - 1) * 0.95));
                    if (d > r + 0.4)
                        continue;
                    BlockState s = y == -1 ? (((x + z) & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.CALCITE).defaultBlockState()
                            : d > r - 0.7 ? (y > 3 && (x * x + z * z) < 9 ? Blocks.TINTED_GLASS : (x + y + z) % 5 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.CALCITE).defaultBlockState()
                            : Blocks.AIR.defaultBlockState();
                    put(level, o.offset(x, y, z), s);
                }
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            put(level, o.relative(d, 4), Blocks.SEA_LANTERN.defaultBlockState());
            put(level, o.relative(d, 4).above(), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        put(level, o, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        put(level, o.above(), Gyromancy.HUBS.get(SpellHubBlock.Size.ANCIENT).get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        if (level.getBlockEntity(o.above()) instanceof SpellHubBlockEntity hub)
            for (Glyph g : new Glyph[] {Glyph.SELF, Glyph.AREA, Glyph.GATHER})
                hub.place(g);
        chest(level, o.offset(3, 0, 3), Direction.WEST, some(Stuff.RADIANT_CRYSTAL.get(), 1), some(Stuff.RESONANT_CRYSTAL.get(), 3), some(Gyromancy.BLANK_RUNE.get(), 8), some(Stuff.RESONANT_COPPER.get(), 6),
                some(Stuff.COLORED.get(Current.DEEP).get(), 6));
        guard(level, o.offset(-3, 0, 2));
    }

    private static void guard(ServerLevel level, BlockPos pos) {
        Sentinel s = Stuff.SENTINEL.get().create(level);
        if (s == null)
            return;
        s.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        s.restrictTo(pos, 14);
        s.setPersistenceRequired();
        level.addFreshEntity(s);
    }

    /** A little island that hangs in the air, with a pylon whose lights still know the way. */
    private static void beacon(ServerLevel level, BlockPos o, RandomSource random) {
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (int y = -5; y <= 0; y++) {
                    double r = 4.4 * (1 + y / 6.0) + (y == 0 ? 0.2 : random.nextDouble() - 0.5);
                    if (x * x + z * z > r * r)
                        continue;
                    put(level, o.offset(x, y, z), (y == 0 ? x * x + z * z < 6 ? Blocks.POLISHED_DEEPSLATE : Blocks.GRASS_BLOCK : random.nextInt(5) == 0 ? Blocks.AMETHYST_BLOCK
                            : y > -2 ? Blocks.DIRT : Blocks.CALCITE).defaultBlockState());
                }
        put(level, o.above(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        put(level, o.above(2), Stuff.SKY_BEACON.get().defaultBlockState());
        chest(level, o.offset(2, 1, 0), Direction.WEST, some(Stuff.COLORED.get(Current.SKY).get(), 8), some(Stuff.RESONANT_CRYSTAL.get(), 2), some(Items.FEATHER, 12), some(Items.PHANTOM_MEMBRANE, 3));
        put(level, o.offset(-2, 1, -1), Blocks.LANTERN.defaultBlockState());
    }

    /** Where the ruin of this kind stands in the square around a place. */
    public static BlockPos find(ServerLevel level, BlockPos from, String name) {
        Kind kind = Kind.valueOf(name);
        int sx = Math.floorDiv(from.getX() >> 4, kind.square), sz = Math.floorDiv(from.getZ() >> 4, kind.square);
        RandomSource random = RandomSource.create(level.getSeed() ^ sx * 341873128712L ^ sz * 132897987541L ^ kind.salt);
        return new BlockPos((sx * kind.square + random.nextInt(kind.square)) * 16 + 7, 80, (sz * kind.square + random.nextInt(kind.square)) * 16 + 7);
    }

    // ------------------------------------------------------------------ the Confluence

    private record Square(long seed, int x, int z) {}

    private static final Map<Square, BlockPos> SITES = new ConcurrentHashMap<>();
    /** Land may rise up to here below the ruin. */
    private static final int CLEAR = 200;

    /** Where the ruin of a square hangs: the first place without a mountain in it, or the lowest one. */
    private static BlockPos site(ServerLevel level, Square square) {
        RandomSource random = RandomSource.create(square.seed ^ square.x * 341873128712L ^ square.z * 132897987541L ^ 0x434F4E46L);
        BlockPos best = null;
        int lowest = Integer.MAX_VALUE;
        for (int k = 0; k < 8 && lowest > CLEAR; k++) {
            BlockPos p = new BlockPos(square.x * SKY_SQUARE + 200 + random.nextInt(SKY_SQUARE - 400), SKY_Y, square.z * SKY_SQUARE + 200 + random.nextInt(SKY_SQUARE - 400));
            int top = land(level, p.getX(), p.getZ());
            for (int i = 0; i < 6; i++)
                top = Math.max(top, land(level, p.getX() + (int) (Math.cos(i * Math.PI / 3) * SKY_RADIUS), p.getZ() + (int) (Math.sin(i * Math.PI / 3) * SKY_RADIUS)));
            if (top < lowest) {
                lowest = top;
                best = p;
            }
        }
        return best;
    }

    /** How high the land will be there, whether it was generated or not. */
    private static int land(ServerLevel level, int x, int z) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
    }

    /** The closest sky ruin. Its place only depends on the world. */
    public static BlockPos confluence(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        int sx = Math.floorDiv(from.getX(), SKY_SQUARE), sz = Math.floorDiv(from.getZ(), SKY_SQUARE);
        for (int i = sx - 1; i <= sx + 1; i++)
            for (int j = sz - 1; j <= sz + 1; j++) {
                BlockPos p = SITES.computeIfAbsent(new Square(level.getSeed(), i, j), k -> site(level, k));
                if (best == null || p.distSqr(from) < best.distSqr(from))
                    best = p;
            }
        return best;
    }

    /** Builds the part of the sky ruin that lies in this chunk. Returns false when there is none. */
    static boolean buildSky(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.OVERWORLD)
            return false;
        int mx = chunk.getPos().getMiddleBlockX(), mz = chunk.getPos().getMiddleBlockZ();
        BlockPos o = confluence(level, new BlockPos(mx, SKY_Y, mz));
        if (Math.abs(o.getX() - mx) > SKY_RADIUS + 9 || Math.abs(o.getZ() - mz) > SKY_RADIUS + 9)
            return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int bx = chunk.getPos().getMinBlockX(); bx <= chunk.getPos().getMaxBlockX(); bx++)
            for (int bz = chunk.getPos().getMinBlockZ(); bz <= chunk.getPos().getMaxBlockZ(); bz++) {
                int x = bx - o.getX(), z = bz - o.getZ();
                if (x * x + z * z > SKY_RADIUS * SKY_RADIUS)
                    continue;
                for (int y = -16; y <= 14; y++) {
                    BlockState s = sky(x, y, z);
                    if (s != null && level.isEmptyBlock(p.set(bx, SKY_Y + y, bz)))
                        put(level, p.immutable(), s);
                }
            }
        for (int i = 0; i < 4; i++) {
            int gx = (i & 1) == 0 ? 13 : -13, gz = (i & 2) == 0 ? 13 : -13;
            BlockPos g = o.offset(gx, 1, gz);
            if (SectionPos.blockToSectionCoord(g.getX()) != chunk.getPos().x || SectionPos.blockToSectionCoord(g.getZ()) != chunk.getPos().z)
                continue;
            guard(level, g);
            chest(level, g.offset(gx > 0 ? 2 : -2, 0, 0), gx > 0 ? Direction.WEST : Direction.EAST, some(Stuff.RADIANT_CRYSTAL.get(), 1), some(Stuff.RESONANT_BRASS.get(), 4), some(Items.GOLDEN_APPLE, 2),
                    some(Stuff.COLORED.get(Current.PURE[i]).get(), 8), some(Gyromancy.BLANK_RUNE.get(), 6));
        }
        return true;
    }

    /** The blueprint of the ruin, block by block, around its centre. */
    private static BlockState sky(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        int noise = Math.floorMod(x * 73 + y * 151 + z * 283 + x * z * 7, 11);
        if (y < 0) {
            double edge = (SKY_RADIUS - 2) * Math.pow(1 + y / 17.0, 0.7) - noise * 0.12;
            if (r > edge)
                return null;
            return (noise == 0 ? Blocks.AMETHYST_BLOCK : y < -9 ? Blocks.CALCITE : noise < 4 ? Blocks.TUFF : Blocks.DEEPSLATE).defaultBlockState();
        }
        if (y == 0) {
            if (r > SKY_RADIUS - 2 - (noise < 2 ? 1 : 0))
                return null;
            if (Math.abs(r - 9) < 0.6 || Math.abs(r - 18) < 0.6)
                return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            if (r < 9 && (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)))
                return Blocks.AMETHYST_BLOCK.defaultBlockState();
            if (Math.abs(r - 13.5) < 0.6 && noise % 4 == 0)
                return Blocks.SEA_LANTERN.defaultBlockState();
            return (r < 9 ? Blocks.POLISHED_DEEPSLATE : noise < 3 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES).defaultBlockState();
        }
        // The seat, on three steps.
        if (r < 3.4 && y == 1 || r < 2.2 && y == 2)
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        if (x == 0 && z == 0 && y == 3)
            return Stuff.KEEPER_SEAT.get().defaultBlockState();
        // Twelve pillars around the arena, more or less broken.
        for (int k = 0; k < 12; k++) {
            int px = (int) Math.round(Math.cos(k * Math.PI / 6) * 21), pz = (int) Math.round(Math.sin(k * Math.PI / 6) * 21);
            int dx = Math.abs(x - px), dz = Math.abs(z - pz), height = 4 + k * 7 % 6;
            if (dx + dz <= 1 && y <= height)
                return (dx + dz == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.DEEPSLATE_TILE_WALL).defaultBlockState();
            if (dx + dz == 0 && y == height + 1)
                return Blocks.AMETHYST_CLUSTER.defaultBlockState();
        }
        // Two broken cogs, half sunk into the floor.
        for (int side = -1; side <= 1; side += 2) {
            double gy = y - 1, gx = x, d = Math.sqrt(gx * gx + gy * gy), a = Math.toDegrees(Math.atan2(gy, gx));
            if (z == side * 19 && gy >= 0 && !(side > 0 && a > 100 && a < 140)) {
                boolean tooth = Math.floorMod((int) Math.round(a / 15), 2) == 0;
                if (d > 7.4 && d < (tooth ? 10.6 : 9.4))
                    return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
                if (d < 7.4 && Math.floorMod((int) Math.round(a / 45) * 45 - (int) Math.round(a) + 360, 360) < 5 && d > 1)
                    return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            }
        }
        return null;
    }


    private Ruins() {}
}
