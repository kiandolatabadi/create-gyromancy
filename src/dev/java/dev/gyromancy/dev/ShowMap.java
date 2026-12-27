package dev.gyromancy.dev;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.processing.basin.BasinBlock;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.HelmReaderBlock;
import dev.gyromancy.block.NexusBlock;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.item.PlateItem;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Currents;
import dev.gyromancy.world.Flows;
import dev.gyromancy.world.Ruins;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.slf4j.Logger;

/**
 * Builds the world that shows the mod: one estate where every machine already runs, and a pavilion of teleporters to a fine view of every current,
 * to every kind of ruin and to a nexus. Nothing is staged: whoever films walks around.
 */
final class ShowMap {
    private static final Logger LOG = LogUtils.getLogger();
    private static final int WEST = -88, EAST = 36, SIDE = 27;
    private final SelfTest t;
    private final Random random = new Random(11);
    private final List<BlockPos> bearings = new ArrayList<>();
    private final List<Place> places = new ArrayList<>();
    private Path functions;
    private ServerLevel level;
    /** Middle of the avenue, on the floor. */
    private BlockPos o = BlockPos.ZERO;
    private BlockPos islandTree = BlockPos.ZERO, gate = BlockPos.ZERO;
    private volatile int done, asked;

    private record Place(String id, String world, String spot, Vec3 at) {}

    ShowMap(SelfTest test) {
        t = test;
    }

    // ------------------------------------------------------------------ small helpers

    private BlockPos b(int x, int y, int z) {
        return o.offset(x, y, z);
    }

    private void set(int x, int y, int z, Block block) {
        set(b(x, y, z), block.defaultBlockState());
    }

    private void set(int x, int y, int z, BlockState s) {
        set(b(x, y, z), s);
    }

    private void set(BlockPos p, BlockState s) {
        level.setBlock(p, s, 2 | 16);
    }

    private void live(BlockPos p, BlockState s) {
        level.setBlockAndUpdate(p, s);
    }

    private static BlockState facing(Block block, Direction d) {
        BlockState s = block.defaultBlockState();
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, d) : s.setValue(BlockStateProperties.FACING, d);
    }

    private static ItemStack of(ItemLike item, int n) {
        return new ItemStack(item, n);
    }

    private static ItemStack wand(String name, String right, String left) {
        for (String ring : new String[] {right, left})
            if (!ring.isEmpty() && !Ring.read(SelfTest.glyphs(ring)).works())
                LOG.error("SELFTEST a ring means nothing: {} {}", ring, Ring.read(SelfTest.glyphs(ring)).problem());
        ItemStack w = SelfTest.wand(5, right, left);
        w.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withItalic(false)));
        return w;
    }

    private void barrel(BlockPos p, ItemStack... items) {
        live(p, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        if (level.getBlockEntity(p) instanceof Container c)
            for (int i = 0; i < items.length && i < 27; i++)
                c.setItem(i, items[i]);
    }

    private static String xyz(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static String num(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String xyz(Vec3 v) {
        return num(v.x) + " " + num(v.y) + " " + num(v.z);
    }

    private void sign(BlockPos wall, Direction front, String text, DyeColor color) {
        live(wall, facing(Blocks.CHERRY_WALL_SIGN, front));
        if (level.getBlockEntity(wall) instanceof SignBlockEntity s) {
            SignText words = new SignText().setColor(color).setHasGlowingText(true);
            String[] lines = text.split("\\|");
            for (int i = 0; i < Math.min(4, lines.length); i++)
                words = words.setMessage(i + (lines.length < 3 ? 1 : 0), Component.literal(lines[i]));
            s.setText(words, true);
            s.setWaxed(true);
        }
    }

    private void command(BlockPos p, String command) {
        live(p, Blocks.COMMAND_BLOCK.defaultBlockState());
        if (level.getBlockEntity(p) instanceof CommandBlockEntity c) {
            c.getCommandBlock().setCommand(command);
            c.setChanged();
        }
    }

    /** A post with a button. The command block hides in the ground under it. */
    private void post(BlockPos foot, Direction front, String text, String command, DyeColor color) {
        command(foot.below(), command);
        live(foot, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        live(foot.above(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        live(foot.relative(front), facing(Blocks.POLISHED_BLACKSTONE_BUTTON, front));
        sign(foot.above().relative(front), front, text, color);
    }

    /** What a place is about, on a board beside the avenue. */
    private void board(int x, int z, Direction front, String text) {
        set(x, 1, z, Blocks.STRIPPED_CHERRY_LOG);
        set(x, 2, z, Blocks.STRIPPED_CHERRY_LOG);
        set(x, 3, z, Blocks.LANTERN);
        sign(b(x, 2, z).relative(front), front, text, DyeColor.PINK);
    }

    private void write(String name, List<String> lines) {
        try {
            Path f = functions.resolve(name + ".mcfunction");
            Files.createDirectories(f.getParent());
            Files.writeString(f, String.join("\n", lines) + "\n");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A pylon. Those that hold a current of their own say that it comes from a pylon far away in another dimension: that is how a pylon keeps flowing
     * when nobody is near, so it still flows whenever this world is opened again.
     */
    private void pylon(ServerLevel in, BlockPos p, PylonBlock.Size size, Current kind, BlockPos... from) {
        in.setBlockAndUpdate(p, Stuff.PYLONS.get(size).get().defaultBlockState());
        PylonBlockEntity e = Showcase.entity(in, p, PylonBlockEntity.class);
        if (kind != null) {
            e.pretend(kind);
            CompoundTag tag = e.saveWithoutMetadata(in.registryAccess()), far = new CompoundTag();
            far.putString("dimension", "minecraft:the_end");
            far.putIntArray("pos", new int[] {9000000, 64, 9000000});
            ListTag list = new ListTag();
            list.add(far);
            tag.put("before", list);
            e.loadWithComponents(tag, in.registryAccess());
            e.setChanged();
            in.sendBlockUpdated(p, e.getBlockState(), e.getBlockState(), Block.UPDATE_CLIENTS);
        }
        for (BlockPos f : from)
            e.link(in.getServer(), GlobalPos.of(in.dimension(), f));
    }

    // ------------------------------------------------------------------ the land

    private int rough(int x, int z) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
    }

    private int ground(int x, int z) {
        return Showcase.ground(level, new BlockPos(x, 0, z));
    }

    /** Levels the estate, and lets its borders run into the land around. */
    private void level() {
        int soft = 14;
        for (int x = WEST - soft; x <= EAST + soft; x++)
            for (int z = -SIDE - soft; z <= SIDE + soft; z++) {
                double out = Math.hypot(Math.max(0, Math.max(WEST - x, x - EAST)), Math.max(0, Math.abs(z) - SIDE)) / soft;
                if (out >= 1)
                    continue;
                int wx = o.getX() + x, wz = o.getZ() + z, land = ground(wx, wz);
                double e = out * out * (3 - 2 * out);
                int top = (int) Math.round(o.getY() * (1 - e) + land * e);
                int sky = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                for (int y = top + 1; y <= Math.max(sky, land) + 1; y++) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir() && (out < 0.35 || y <= land || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)))
                        set(p, Blocks.AIR.defaultBlockState());
                }
                for (int y = top - 1; y > top - 6 || y > land - 1 && y > top - 24; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (y > land - 2 || level.getBlockState(p).canBeReplaced())
                        set(p, Blocks.DIRT.defaultBlockState());
                }
                set(new BlockPos(wx, top, wz), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        // The avenue.
        for (int x = WEST + 26; x <= EAST - 1; x++)
            for (int z = -3; z <= 3; z++) {
                int a = Math.abs(z);
                Block s = a == 3 ? random.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK : Math.floorMod(x, 9) == 0 ? Blocks.WAXED_CUT_COPPER
                        : a == 2 ? Blocks.POLISHED_TUFF : random.nextInt(4) == 0 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.TUFF_BRICKS;
                set(x, 0, z, s);
            }
    }

    private void trees() {
        for (int x : new int[] {33, 15, -3, -21, -39, -57})
            for (int side = -1; side <= 1; side += 2)
                level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), "place feature minecraft:cherry " + xyz(b(x, 1, side * 6)));
        for (int[] p : new int[][] {{33, -24}, {33, 24}, {-3, -25}, {-3, 25}, {-39, 25}, {-60, -24}, {-60, 24}, {-86, -20}, {-86, 20}})
            level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), "place feature minecraft:cherry " + xyz(b(p[0], 1, p[1])));
        for (int x = 30; x > WEST + 34; x -= 9)
            for (int side = -1; side <= 1; side += 2) {
                set(x, 1, side * 4, Blocks.POLISHED_DEEPSLATE_WALL);
                set(x, 2, side * 4, Blocks.CHERRY_FENCE);
                set(x, 3, side * 4, Blocks.LANTERN);
            }
    }

    private void flowers() {
        Block[] kinds = {Blocks.PINK_PETALS, Blocks.PINK_PETALS, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.ALLIUM, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.PINK_TULIP};
        for (int x = WEST; x <= EAST; x++)
            for (int z = -SIDE; z <= SIDE; z++)
                if (random.nextInt(x < -62 ? 9 : 4) == 0 && level.getBlockState(b(x, 0, z)).is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(b(x, 1, z)))
                    set(x, 1, z, kinds[random.nextInt(kinds.length)]);
    }

    /** A roof on posts, open on every side. Everything inside is cleared first. */
    private void pavilion(int x0, int z0, int x1, int z1, int h, Block floor, Block trim) {
        for (int x = x0 - 1; x <= x1 + 1; x++)
            for (int z = z0 - 1; z <= z1 + 1; z++)
                for (int y = 1; y <= h + 6; y++)
                    set(x, y, z, Blocks.AIR);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                set(x, 0, z, x == x0 || x == x1 || z == z0 || z == z1 ? trim : floor);
        for (int x : new int[] {x0, x1})
            for (int z : new int[] {z0, z1}) {
                for (int y = 1; y <= h; y++)
                    set(x, y, z, Blocks.STRIPPED_CHERRY_LOG);
                set(x, 1, z, Blocks.POLISHED_DEEPSLATE);
            }
        for (int k = -1; x0 + k <= x1 - k && z0 + k <= z1 - k; k++) {
            BlockState slab = Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, Math.floorMod(k, 2) == 1 ? SlabType.BOTTOM : SlabType.TOP);
            for (int x = x0 + k; x <= x1 - k; x++)
                for (int z = z0 + k; z <= z1 - k; z++)
                    if (x == x0 + k || x == x1 - k || z == z0 + k || z == z1 - k)
                        set(x, h + 1 + (k + 1) / 2, z, slab);
        }
        for (int x : new int[] {x0 + 2, x1 - 2})
            for (int z : new int[] {z0 + 2, z1 - 2})
                set(x, h + 2, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** A low hedge around a garden, open towards the avenue. */
    private void hedge(int x0, int z0, int x1, int z1, int gate) {
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), plain = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                if ((x == x0 || x == x1 || z == z0 || z == z1) && !(z == gate && Math.abs(x * 2 - x0 - x1) <= 5))
                    set(x, 1, z, random.nextInt(3) == 0 ? leaves : plain);
    }

    // ------------------------------------------------------------------ the estate

    private void workshop() {
        pavilion(17, -22, 31, -8, 6, Blocks.POLISHED_DEEPSLATE, Blocks.WAXED_CUT_COPPER);
        board(18, -5, Direction.SOUTH, "Atelier|Assembler,|écrire,|se tromper");
        // Three parts and a crank.
        live(b(20, 2, -13), Gyromancy.SINGING_STAND.get().defaultBlockState());
        live(b(20, 1, -13), AllBlocks.HAND_CRANK.getDefaultState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        stand(b(24, 1, -13), "touch bolt flame", "self mend");
        stand(b(28, 1, -13), "touch bolt flame grow", "");
        for (int x = 18; x <= 30; x++)
            for (int y = 1; y <= 5; y++)
                set(x, y, -21, y == 5 || x == 18 || x == 30 ? Blocks.STRIPPED_CHERRY_LOG : Blocks.TUFF_BRICKS);
        for (int i = 0; i < 6; i++)
            frame(b(19 + i * 2, 3, -20), Direction.SOUTH, SelfTest.wand(i, "", ""));
        List<ItemStack> parts = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            if (i < 4)
                parts.add(of(Gyromancy.GEARS.get(Gear.values()[i]).get(), 1));
            parts.add(of(Gyromancy.HANDLES.get(Handle.values()[i]).get(), 1));
            parts.add(of(Gyromancy.JEWELS.get(Jewel.values()[i]).get(), 1));
        }
        barrel(b(19, 1, -19), parts.toArray(ItemStack[]::new));
        List<ItemStack> tools = new ArrayList<>(List.of(of(Gyromancy.RUNE_CHISEL.get(), 1), of(Gyromancy.GRIMOIRE.get(), 1), of(Gyromancy.BLANK_RUNE.get(), 64)));
        for (Glyph g : new Glyph[] {Glyph.TOUCH, Glyph.SELF, Glyph.CLOSEST, Glyph.AREA, Glyph.LONGER, Glyph.STRONGER, Glyph.BOLT, Glyph.BEAM, Glyph.ORBIT, Glyph.FLAME, Glyph.GROW, Glyph.STORM, Glyph.IMPACT})
            tools.add(dev.gyromancy.wand.RuneItem.of(g));
        barrel(b(22, 1, -19), tools.toArray(ItemStack[]::new));
        List<ItemStack> all = new ArrayList<>();
        Stuff.SHOWN.forEach(i -> all.add(new ItemStack(i.get())));
        for (int k = 0; k * 27 < all.size(); k++)
            barrel(b(25 + k * 2, 1, -19), all.subList(k * 27, Math.min(all.size(), k * 27 + 27)).toArray(ItemStack[]::new));
    }

    private void stand(BlockPos p, String right, String left) {
        Showcase.motor(level, p, Direction.UP, -16);
        live(p.above(), Gyromancy.SINGING_STAND.get().defaultBlockState());
        SingingStandBlockEntity s = Showcase.entity(level, p.above(), SingingStandBlockEntity.class);
        s.handle = of(Gyromancy.HANDLES.get(Handle.STURDY).get(), 1);
        s.jewel = of(Gyromancy.JEWELS.get(Jewel.SOVEREIGN).get(), 1);
        s.gear = of(Gyromancy.GEARS.get(Gear.PLAIN).get(), 1);
        Rings rings = Rings.EMPTY.with(true, SelfTest.glyphs(right));
        s.gear.set(Gyromancy.RINGS.get(), left.isEmpty() ? rings : rings.with(false, SelfTest.glyphs(left)));
        s.tight = 1;
        s.notifyUpdate();
    }

    private void frame(BlockPos p, Direction front, ItemStack item) {
        GlowItemFrame f = new GlowItemFrame(level, p, front);
        f.setItem(item, false);
        f.setInvisible(true);
        level.addFreshEntity(f);
    }

    private void field() {
        board(0, -5, Direction.SOUTH, "La roue|à sorts|Un sort|par tour");
        for (int x = 0; x <= 12; x++)
            for (int z = -21; z <= -9; z++) {
                boolean water = (x == 3 || x == 9) && (z == -18 || z == -12);
                set(x, 0, z, water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                if (!water)
                    set(x, 1, z, (x + z & 7) == 0 ? Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 1) : Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 1));
            }
        hedge(-1, -22, 13, -8, -8);
        for (int y = 0; y <= 4; y++)
            set(4, y, -15, y == 0 ? AllBlocks.ANDESITE_CASING.getDefaultState() : AllBlocks.METAL_GIRDER.getDefaultState());
        for (int x = 5; x <= 6; x++) {
            set(x, 0, -15, AllBlocks.ANDESITE_CASING.getDefaultState());
            set(x, 1, -15, Blocks.AIR);
        }
        Showcase.motor(level, b(5, 4, -15), Direction.EAST, -16);
        Showcase.wheel(level, b(6, 4, -15), SpellHubBlock.Size.BRASS, Direction.Axis.X, Direction.DOWN, 2, "self area area crops grow");
        set(12, 0, -21, Blocks.POLISHED_DEEPSLATE);
        pylon(level, b(12, 1, -21), PylonBlock.Size.BRASS, Current.DEEP);
        write("champ", List.of("fill " + xyz(b(0, 1, -21)) + " " + xyz(b(12, 1, -9)) + " minecraft:wheat[age=1] replace minecraft:wheat", "fill " + xyz(b(0, 1, -21)) + " " + xyz(b(12, 1, -9)) + " minecraft:carrots[age=1] replace minecraft:carrots"));
        post(b(10, 1, -6), Direction.SOUTH, "Replanter|le champ", "function gyro:champ", DyeColor.LIME);
    }

    /** Two currents become one braid, and the braid drives and heats what stands around it. */
    private void power() {
        board(-18, -5, Direction.SOUTH, "Pylônes|Marée + Braise|= Vapeur");
        for (int x = -19; x <= -5; x++)
            for (int z = -22; z <= -8; z++)
                if (Math.hypot(x + 12, z + 15) < 7.6)
                    set(x, 0, z, Math.hypot(x + 12, z + 15) > 6.5 ? Blocks.WAXED_CUT_COPPER : (x + z & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
        BlockPos tide = b(-19, 1, -22), ember = b(-5, 1, -22), both = b(-12, 1, -17), end = b(-12, 1, -8);
        pylon(level, tide, PylonBlock.Size.STURDY, Current.TIDE);
        pylon(level, ember, PylonBlock.Size.STURDY, Current.EMBER);
        pylon(level, both, PylonBlock.Size.STURDY, null, tide, ember);
        pylon(level, end, PylonBlock.Size.STURDY, null, both);
        // Brass, mixed by the braid and heated by it.
        set(-9, 1, -15, AllBlocks.BRASS_CASING.getDefaultState());
        live(b(-9, 2, -15), AllBlocks.BASIN.getDefaultState().setValue(BasinBlock.FACING, Direction.SOUTH));
        live(b(-9, 1, -14), facing(Blocks.CHEST, Direction.SOUTH));
        blooms(level, o);
        for (int y = 2; y <= 3; y++)
            live(b(-8, y, -15), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        live(b(-8, 4, -15), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        live(b(-9, 4, -15), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        write("laiton", List.of("summon item " + xyz(b(-9, 3, -15).getCenter()) + " {Item:{id:\"minecraft:copper_ingot\",count:64}}", "summon item " + xyz(b(-9, 3, -15).getCenter()) + " {Item:{id:\"create:zinc_ingot\",count:64}}",
                "data modify block " + xyz(b(-15, 1, -14)) + " Items set value [{Slot:0b,id:\"minecraft:raw_iron\",count:64}]", "data modify block " + xyz(b(-15, 1, -13)) + " Items set value [{Slot:0b,id:\"minecraft:raw_gold\",count:64}]"));
        post(b(-8, 1, -6), Direction.SOUTH, "Remplir|bassin et fours", "function gyro:laiton", DyeColor.ORANGE);
        // Two furnaces without a piece of coal, and cogs that turn for nothing.
        live(b(-15, 1, -14), facing(Blocks.FURNACE, Direction.EAST));
        live(b(-15, 1, -13), facing(Blocks.FURNACE, Direction.EAST));
        live(b(-14, 1, -10), Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        live(b(-15, 1, -10), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        live(b(-16, 1, -10), AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        live(b(-16, 2, -11), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        live(b(-16, 2, -9), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        barrel(b(-18, 1, -8), AllItems.WRENCH.asStack(), of(Stuff.CURRENT_LENS.get(), 1), of(Stuff.PYLONS.get(PylonBlock.Size.ANDESITE).get(), 16), of(Stuff.PYLONS.get(PylonBlock.Size.BRASS).get(), 16), of(Stuff.PYLONS.get(PylonBlock.Size.STURDY).get(), 16),
                of(Stuff.ANDESITE_COUPLING.get(), 16), of(Stuff.COPPER_COUPLING.get(), 16), AllItems.GOGGLES.asStack());
    }

    /** Three flowers: one drives the mixer through a gearbox, one turns the big wheels, and one drinks only the Tide. */
    static void blooms(ServerLevel in, BlockPos o) {
        var bloom = Stuff.ANDESITE_COUPLING.get().defaultBlockState();
        in.setBlockAndUpdate(o.offset(-8, 1, -15), AllBlocks.GEARBOX.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        in.setBlockAndUpdate(o.offset(-8, 1, -14), bloom.setValue(BlockStateProperties.FACING, Direction.NORTH));
        in.setBlockAndUpdate(o.offset(-10, 1, -13), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        in.setBlockAndUpdate(o.offset(-10, 1, -12), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        in.setBlockAndUpdate(o.offset(-10, 1, -11), bloom.setValue(BlockStateProperties.FACING, Direction.NORTH));
        dev.gyromancy.block.CouplingBlock.tint(in, o.offset(-10, 1, -11), Current.TIDE);
        if (in.getBlockEntity(o.offset(-18, 1, -8)) instanceof Container c)
            for (int i = 0; i < 6; i++)
                c.setItem(18 + i, of(Stuff.COLORED.get(Current.PURE[i]).get(), 8));
    }

    private void source() {
        board(-36, -5, Direction.SOUTH, "La Source|Ton propre|courant");
        for (int x = -37; x <= -23; x++)
            for (int z = -22; z <= -8; z++) {
                double r = Math.hypot(x + 30, z + 15);
                if (r < 7.6)
                    set(x, 0, z, r > 6.5 ? Blocks.WAXED_CUT_COPPER : r < 1.6 ? Blocks.AMETHYST_BLOCK : (x * 5 + z * 3 & 3) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES);
            }
        Showcase.bearing(level, b(-30, 1, -15), Current.VOID, 3, 2);
        bearings.add(b(-30, 2, -15));
        pylon(level, b(-26, 1, -11), PylonBlock.Size.BRASS, null);
        pylon(level, b(-23, 1, -22), PylonBlock.Size.BRASS, null, b(-26, 1, -11));
        pylon(level, b(-37, 1, -22), PylonBlock.Size.BRASS, null, b(-23, 1, -22));
        barrel(b(-35, 1, -8), Stuff.COLORED.values().stream().map(i -> of(i.get(), 8)).toArray(ItemStack[]::new));
    }

    /** A little hill with ores in it, which one button makes whole again. */
    private void mine() {
        board(-54, -5, Direction.SOUTH, "La mine|Minage propre,|regard actif,|minerais");
        List<String> again = new ArrayList<>(List.of("fill " + xyz(b(-55, 1, -23)) + " " + xyz(b(-41, 8, -11)) + " minecraft:air"));
        String[] ores = {"iron", "copper", "gold", "diamond", "redstone", "lapis", "emerald", "coal"};
        for (int x = -55; x <= -41; x++) {
            int z0 = -23, run = 0;
            for (int z = -23; z <= -11; z++) {
                double r = Math.hypot((x + 48) / 7.6, (z + 19) / 8.2);
                int top = (int) Math.round(7.2 * (1 - r * r * r) + ((x * 7 + z * 13) % 3) * 0.4);
                if (top < 1)
                    continue;
                again.add("fill " + xyz(b(x, 1, z)) + " " + xyz(b(x, top, z)) + " minecraft:" + ((x * 31 + z * 17 & 7) == 0 ? "andesite" : (x * 13 + z * 29 & 7) == 1 ? "tuff" : "stone"));
                if (top > 1 && (x * 11 + z * 5 & 3) == 0)
                    again.add("setblock " + xyz(b(x, 1 + Math.floorMod(x * 3 + z * 7, top), z)) + " minecraft:" + ores[Math.floorMod(x + z * 3, ores.length)] + "_ore");
            }
        }
        write("mine", again);
        post(b(-44, 1, -6), Direction.SOUTH, "Reboucher|la mine", "function gyro:mine", DyeColor.YELLOW);
        barrel(b(-52, 1, -6), wand("Droite : minage et ramassage  |  Gauche : regard qui mine", "pair touch area break gather", "touch longer longer break"),
                wand("Droite : trait foreur  |  Gauche : vision des minerais", "touch bolt break stronger", "self area seek"),
                wand("Droite : toucher délicat  |  Gauche : tout ramasser", "touch break gentle", "self area area gather"));
    }

    private void garden() {
        board(0, 5, Direction.NORTH, "Les sorts|vivants|Quatre esprits|au travail");
        for (int x = 0; x <= 12; x++)
            for (int z = 9; z <= 21; z++) {
                if (Math.abs(x - 6) <= 1) {
                    set(x, 0, z, Blocks.DIRT_PATH);
                    continue;
                }
                boolean water = (x == 2 || x == 10) && z % 5 == 0;
                set(x, 0, z, water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                if (!water)
                    set(x, 1, z, (x < 6 ? z < 15 ? Blocks.CARROTS : Blocks.POTATOES : Blocks.WHEAT).defaultBlockState().setValue(BlockStateProperties.AGE_7, 1 + random.nextInt(3)));
            }
        hedge(-1, 8, 13, 22, 8);
        set(6, 0, 15, AllBlocks.BRASS_CASING.getDefaultState());
        Showcase.lantern(level, b(6, 1, 15), "self grow", "touch light", "self area gather", "self yield");
        set(6, 0, 21, Blocks.POLISHED_DEEPSLATE);
        pylon(level, b(6, 1, 21), PylonBlock.Size.BRASS, Current.TIDE);
        write("jardin", List.of("fill " + xyz(b(0, 1, 9)) + " " + xyz(b(12, 1, 21)) + " minecraft:wheat[age=1] replace minecraft:wheat", "fill " + xyz(b(0, 1, 9)) + " " + xyz(b(12, 1, 21)) + " minecraft:carrots[age=1] replace minecraft:carrots",
                "fill " + xyz(b(0, 1, 9)) + " " + xyz(b(12, 1, 21)) + " minecraft:potatoes[age=1] replace minecraft:potatoes"));
        post(b(10, 1, 6), Direction.NORTH, "Replanter|le jardin", "function gyro:jardin", DyeColor.LIME);
    }

    private void crystals() {
        pavilion(-19, 8, -5, 22, 5, Blocks.CALCITE, Blocks.POLISHED_DEEPSLATE);
        board(-18, 5, Direction.NORTH, "Cristaux|Chanter,|résonner,|pousser");
        for (int i = 0; i < 2; i++) {
            BlockPos p = b(-16 + i * 4, 1, 12);
            Showcase.motor(level, p, Direction.UP, i == 0 ? 16 : 48);
            live(p.above(), Gyromancy.SINGING_STAND.get().defaultBlockState());
            SingingStandBlockEntity s = Showcase.entity(level, p.above(), SingingStandBlockEntity.class);
            s.other = of(i == 0 ? Items.AMETHYST_SHARD : Stuff.RESONANT_CRYSTAL.get(), 1);
            s.notifyUpdate();
        }
        pylon(level, b(-14, 1, 16), PylonBlock.Size.BRASS, Current.DEEP);
        // Air through amethyst.
        Showcase.motor(level, b(-8, 1, 20), Direction.NORTH, 128);
        live(b(-8, 1, 19), AllBlocks.ENCASED_FAN.getDefaultState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        set(-8, 1, 18, Blocks.AMETHYST_BLOCK);
        live(b(-8, 1, 16), AllBlocks.DEPOT.getDefaultState());
        // A seeder and what it grows.
        live(b(-17, 1, 18), Stuff.SEEDER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        set(-16, 1, 18, Blocks.BUDDING_AMETHYST);
        barrel(b(-18, 1, 9), of(Items.AMETHYST_SHARD, 64), of(Stuff.RESONANT_CRYSTAL.get(), 16), of(Stuff.RADIANT_CRYSTAL.get(), 16), AllItems.ANDESITE_ALLOY.asStack(64), of(Items.BOOK, 8), of(Items.SMOOTH_STONE_SLAB, 64), of(Items.CALCITE, 16));
        for (int i = 0; i < 2; i++) {
            ArmorStand a = new ArmorStand(level, o.getX() - 7.5 + i * 1.8, o.getY() + 1, o.getZ() + 11.5);
            a.setYRot(180);
            a.setItemSlot(EquipmentSlot.CHEST, clad(i == 0 ? "touch flame" : "touch storm", i == 0 ? Items.IRON_CHESTPLATE : Items.DIAMOND_CHESTPLATE));
            level.addFreshEntity(a);
        }
        sign(b(-6, 1, 9), Direction.NORTH, "Plastrons|enchantés :|mets-les et va|au champ de tir", DyeColor.LIGHT_BLUE);
        set(-6, 1, 10, Blocks.POLISHED_DEEPSLATE);
    }

    private static ItemStack clad(String ring, ItemLike armor) {
        PlateItem plate = Stuff.PLATES.get(PlateItem.Grade.HEARTGLASS).get();
        ItemStack p = new ItemStack(plate), a = new ItemStack(armor);
        p.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, SelfTest.glyphs(ring)));
        a.set(Stuff.PLATE.get(), plate.fixed(p));
        return a;
    }

    private void creatures() {
        board(-36, 5, Direction.NORTH, "Créatures|Brouteur, Creux|et Sentinelle");
        String[] who = {"crystal_grazer", "hollow", "glyph_sentinel"};
        List<String> again = new ArrayList<>(List.of("kill @e[tag=enclos]"));
        for (int k = 0; k < 3; k++) {
            int x0 = -38 + k * 6, z0 = 9, z1 = 17;
            for (int x = x0; x <= x0 + 5; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x0 + 5 || z == z0 || z == z1;
                    if (edge)
                        live(b(x, 1, z), Blocks.CHERRY_FENCE.defaultBlockState());
                    else
                        set(x, 0, z, k == 1 ? Blocks.BLACKSTONE : k == 2 ? Blocks.DEEPSLATE_TILES : (x * 7 + z * 3 & 3) == 0 ? Blocks.CALCITE : Blocks.GRASS_BLOCK);
                }
            if (k == 0)
                for (int[] c : new int[][] {{1, 11}, {4, 15}, {1, 15}})
                    set(x0 + c[0], 1, c[1], Blocks.AMETHYST_CLUSTER);
            again.add("summon gyromancy:" + who[k] + " " + xyz(new Vec3(o.getX() + x0 + 3, o.getY() + 1, o.getZ() + 12.5)) + " {Tags:[\"enclos\"],PersistenceRequired:1b,Rotation:[180f,0f]" + (k == 0 ? "" : ",NoAI:1b") + "}");
        }
        write("creatures", again);
        post(b(-26, 1, 6), Direction.NORTH, "Refaire venir|les créatures", "function gyro:creatures", DyeColor.PURPLE);
    }

    /** A turning deck whose helm casts for everyone aboard. */
    private void deck() {
        board(-54, 5, Direction.NORTH, "Magie à bord|La barre|enchantée");
        BlockPos c = b(-48, 1, 15);
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++)
                if (x * x + z * z < 40)
                    set(-48 + x, 0, 15 + z, x * x + z * z > 27 ? Blocks.MOSS_BLOCK : Blocks.WATER);
        set(-48, 0, 15, Blocks.POLISHED_DEEPSLATE);
        Showcase.motor(level, c, Direction.UP, 6);
        live(c.above(), AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                if (x * x + z * z < 12)
                    set(c.offset(x, 2, z), ((x + z & 1) == 0 ? Blocks.CHERRY_PLANKS : Blocks.STRIPPED_CHERRY_LOG).defaultBlockState());
        for (int k = 0; k < 4; k++) {
            Direction d = Direction.from2DDataValue(k);
            set(c.above(3).relative(d, 3), Blocks.CHERRY_FENCE.defaultBlockState());
            set(c.above(4).relative(d, 3), Blocks.LANTERN.defaultBlockState());
        }
        live(c.offset(0, 3, 0), Stuff.HELM_READER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        if (level.getBlockEntity(c.above(3)) instanceof HelmReaderBlock.Entity e) {
            e.runes.addAll(SelfTest.glyphs("self hasten"));
            e.setChanged();
        }
        barrel(c.offset(1, 3, 1), of(Items.AMETHYST_SHARD, 64), of(Items.AMETHYST_SHARD, 64), of(Items.AMETHYST_SHARD, 64));
        level.addFreshEntity(new SuperGlueEntity(level, SuperGlueEntity.span(c.offset(-3, 2, -3), c.offset(3, 4, 3))));
        bearings.add(c.above());
        pylon(level, b(-41, 1, 9), PylonBlock.Size.BRASS, Current.SKY);
    }

    /** Open ground at the end of the avenue, with targets, water, a tower, and a barrel for each kind of spell. */
    private void range() {
        for (int z = -12; z <= 12; z++)
            for (int x = -63; x <= -61; x++)
                set(x, 0, z, x == -62 ? Blocks.TUFF_BRICKS : Blocks.POLISHED_TUFF);
        set(-58, 1, -5, Blocks.AIR);
        board(-60, -7, Direction.EAST, "Champ de tir|Prends une|baguette,|trace un cercle");
        ItemStack[][] kits = {{wand("Droite : trait de feu  |  Gauche : rayon de foudre", "touch bolt flame", "touch beam storm"), wand("Droite : bombe de feu  |  Gauche : essaim chercheur", "touch bolt impact self area flame", "touch bolt split split homing"),
                wand("Droite : trait de glace qui rebondit  |  Gauche : rayon qui revient", "touch bolt bounce frost", "touch beam return")},
                {wand("Droite : zone de foudre  |  Gauche : pluie de feu", "touch area storm", "touch area longer flame"), wand("Droite : mur de glace  |  Gauche : zénith", "touch area faster longer frost", "touch area stronger storm"),
                        wand("Droite : onde  |  Gauche : dôme", "self area flame", "self area longer shield"), wand("Droite : aura  |  Gauche : sillage", "self longer frost", "self faster flame"),
                        wand("Droite : regard actif  |  Gauche : le plus proche", "touch longer longer flame", "closest storm")},
                {wand("Droite : trait de feu  |  Gauche : éclat de glace", "touch bolt flame", "touch bolt frost"), wand("Droite : trait passeur  |  Gauche : grappin", "touch bolt blink", "touch bolt pull"),
                        wand("Droite : trait foreur  |  Gauche : boulet", "touch bolt break", "touch bolt slam"), wand("Droite : rayon ardent  |  Gauche : arc électrique", "touch beam flame", "touch beam storm"),
                        wand("Droite : portail  |  Gauche : courant d'air", "touch beam blink", "touch beam lift"), wand("Droite : siphon  |  Gauche : pont de glace", "touch beam mend", "touch beam frost"),
                        wand("Droite : lumières gardiennes  |  Gauche : aimant", "self orbit shield", "self orbit gather"), wand("Droite : lumières chasseuses  |  Gauche : anneau de scies", "self orbit seek", "self orbit break"),
                        wand("Droite : pas de givre  |  Gauche : anneau vivant", "self orbit frost", "self orbit grow")},
                {wand("Droite : paire, casser et ramasser  |  Gauche : paire, cuire et ramasser", "pair touch area break gather", "pair self area items flame gather"),
                        wand("Droite : trio là où le trait se plante  |  Gauche : trio sur soi", "touch bolt impact trio self slow expose storm", "trio self mend hasten shield"),
                        wand("Droite : paire, deux cibles  |  Gauche : retour en arrière", "pair closest harm self mend", "self revert")}};
        String[] names = {"Projectiles", "Formes", "Sorts|infusés", "Paire|et Trio"};
        for (int k = 0; k < 4; k++) {
            int z = -9 + k * 6;
            barrel(b(-60, 1, z), kits[k]);
            set(-59, 1, z, Blocks.POLISHED_DEEPSLATE);
            set(-59, 2, z, Blocks.CHISELED_DEEPSLATE);
            sign(b(-60, 2, z), Direction.WEST, names[k], DyeColor.ORANGE);
            sign(b(-58, 2, z), Direction.EAST, names[k], DyeColor.ORANGE);
        }
        // Water for the ice, on the south side.
        for (int x = -80; x <= -66; x++)
            for (int z = 8; z <= 18; z++) {
                double r = Math.hypot((x + 73) / 7.5, (z - 13) / 5.4);
                if (r < 1) {
                    set(x, -1, z, Blocks.CLAY);
                    set(x, 0, z, Blocks.WATER);
                    if (random.nextInt(9) == 0)
                        set(x, 1, z, Blocks.LILY_PAD);
                } else if (r < 1.25)
                    set(x, 0, z, random.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
            }
        // A tower to be carried up to, on the north side.
        for (int y = 1; y <= 8; y++)
            for (int x = -79; x <= -75; x++)
                for (int z = -17; z <= -13; z++) {
                    int dx = Math.abs(x + 77), dz = Math.abs(z + 15);
                    if (y == 8)
                        set(x, y, z, dx == 2 || dz == 2 ? Blocks.WAXED_CUT_COPPER : Blocks.CHERRY_PLANKS);
                    else if (dx == 2 && dz == 2)
                        set(x, y, z, Blocks.STRIPPED_CHERRY_LOG);
                    else if (dx < 2 && dz < 2)
                        set(x, y, z, y % 3 == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
                }
        for (int[] c : new int[][] {{-79, -17}, {-75, -17}, {-79, -13}, {-75, -13}})
            set(c[0], 9, c[1], Blocks.LANTERN);
        // Low broken walls behind the targets.
        for (int z = -9; z <= 6; z++) {
            int h = 1 + Math.floorMod(z * 7, 4);
            for (int y = 1; y <= h; y++)
                set(-85, y, z, random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : random.nextInt(5) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.DEEPSLATE_BRICKS);
        }
        List<String> still = new ArrayList<>(List.of("kill @e[tag=cible]")), alive = new ArrayList<>(List.of("kill @e[tag=cible]"));
        double[][] at = {{-72, -6}, {-74, -2}, {-72, 2}, {-78, -4}, {-78, 1}, {-81, -1}};
        for (int i = 0; i < at.length; i++) {
            String who = i % 3 == 2 ? "minecraft:zombie" : "minecraft:husk", head = i % 3 == 2 ? ",ArmorItems:[{},{},{},{id:\"minecraft:carved_pumpkin\",count:1}]" : "";
            String where = xyz(new Vec3(o.getX() + at[i][0], o.getY() + 1, o.getZ() + at[i][1] + 0.5));
            still.add("summon " + who + " " + where + " {Tags:[\"cible\"],PersistenceRequired:1b,NoAI:1b,Rotation:[-90f,0f]" + head + "}");
            if (i < 4)
                alive.add("summon " + who + " " + where + " {Tags:[\"cible\"],PersistenceRequired:1b,Rotation:[-90f,0f]" + head + "}");
        }
        write("cibles", still);
        write("attaque", alive);
        write("nettoyer", List.of("kill @e[tag=cible]", "kill @e[type=item]", "fill " + xyz(b(-90, 1, -20)) + " " + xyz(b(-64, 9, 22)) + " minecraft:air replace gyromancy:ward_glass",
                "fill " + xyz(b(-90, 1, -20)) + " " + xyz(b(-64, 9, 22)) + " minecraft:air replace gyromancy:mote_light", "fill " + xyz(b(-90, 1, -20)) + " " + xyz(b(-64, 9, 22)) + " minecraft:air replace minecraft:fire", "effect clear @a"));
        post(b(-60, 1, 11), Direction.WEST, "Cibles|immobiles", "function gyro:cibles", DyeColor.RED);
        post(b(-60, 1, 13), Direction.WEST, "Ennemis|qui attaquent", "function gyro:attaque", DyeColor.RED);
        post(b(-60, 1, 15), Direction.WEST, "Tout|nettoyer", "function gyro:nettoyer", DyeColor.WHITE);
    }

    // ------------------------------------------------------------------ the pavilion of teleporters

    private void gate(BlockPos wall, Direction in, String id, String text, ItemStack icon, DyeColor color) {
        // Three layers: what is seen, the command, and a cover.
        Direction out = in.getOpposite();
        live(wall.above(), Blocks.CHISELED_TUFF.defaultBlockState());
        command(wall.above().relative(out), id.contains(" ") ? id : "function gyro:" + (id.contains("/") ? "" : "tp/") + id);
        live(wall.above().relative(in), facing(Blocks.POLISHED_BLACKSTONE_BUTTON, in));
        if (id.equals("braise"))
            gate = wall.above().relative(in);
        sign(wall.above(2).relative(in), in, text, color);
        frame(wall.above(3).relative(in), in, icon);
    }

    private void teleporters() {
        pavilion(16, 8, 32, 24, 6, Blocks.CALCITE, Blocks.WAXED_CUT_COPPER);
        board(18, 5, Direction.NORTH, "Téléporteurs|Courants,|structures,|nexus");
        for (int k = 0; k < 3; k++)
            for (int y = 1; y <= 5; y++) {
                for (int x = 17; x <= 31; x++)
                    set(x, y, 21 + k, k == 0 && y == 5 ? Blocks.STRIPPED_CHERRY_LOG : Blocks.TUFF_BRICKS);
                for (int z = 11; z <= 21; z++) {
                    set(19 - k, y, z, k == 0 && y == 5 ? Blocks.STRIPPED_CHERRY_LOG : Blocks.TUFF_BRICKS);
                    set(29 + k, y, z, k == 0 && y == 5 ? Blocks.STRIPPED_CHERRY_LOG : Blocks.TUFF_BRICKS);
                }
            }
        String[] ids = {"vent", "maree", "profondeurs", "ciel", "braise", "vide"}, names = {"Le Vent", "La Marée", "Les|Profondeurs", "Le Ciel", "La Braise|(Nether)", "Le Vide|(End)"};
        DyeColor[] colors = {DyeColor.LIME, DyeColor.LIGHT_BLUE, DyeColor.PURPLE, DyeColor.WHITE, DyeColor.ORANGE, DyeColor.MAGENTA};
        int[] xs = {20, 21, 23, 25, 27, 28};
        for (int i = 0; i < 6; i++)
            gate(b(xs[i], 1, 21), Direction.NORTH, ids[i], names[i], of(Stuff.COLORED.get(Current.PURE[i]).get(), 1), colors[i]);
        String[][] left = {{"camp", "Le camp"}, {"pierres", "Pierres|dressées"}, {"atelier", "L'atelier|oublié"}, {"observatoire", "L'observa-|toire"}, {"balise", "Le pylône|céleste"}};
        ItemLike[] what = {Items.CAMPFIRE, Stuff.STANDING_STONE.get(), Gyromancy.HUBS.get(SpellHubBlock.Size.ANDESITE).get(), Gyromancy.HUBS.get(SpellHubBlock.Size.ANCIENT).get(), Stuff.SKY_BEACON.get()};
        for (int i = 0; i < 5; i++)
            gate(b(19, 1, 11 + i * 2), Direction.EAST, left[i][0], left[i][1], of(what[i], 1), DyeColor.YELLOW);
        gate(b(29, 1, 11), Direction.WEST, "confluence", "La Confluence|Le Gardien", of(Stuff.KEEPER_HALO.get(), 1), DyeColor.RED);
        gate(b(29, 1, 13), Direction.WEST, "nexus", "Les nexus", of(Stuff.HEARTGLASS.get(), 1), DyeColor.PINK);
        gate(b(23, 1, 9), Direction.SOUTH, "arene", "Légendes et|terrain de jeu", of(Items.DRAGON_HEAD, 1), DyeColor.MAGENTA);
        gate(b(26, 1, 9), Direction.SOUTH, "arene/neuve", "Remettre le|terrain à neuf", of(Items.CLOCK, 1), DyeColor.LIME);
        gate(b(29, 1, 15), Direction.WEST, "time set 1500", "Matin", of(Items.SUNFLOWER, 1), DyeColor.WHITE);
        gate(b(29, 1, 17), Direction.WEST, "time set 12500", "Coucher|de soleil", of(Items.ORANGE_TULIP, 1), DyeColor.WHITE);
        gate(b(29, 1, 19), Direction.WEST, "time set 15000", "Nuit", of(Items.CLOCK, 1), DyeColor.WHITE);
    }

    // ------------------------------------------------------------------ places in the world

    private void place(ServerLevel in, String id, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at.add(0, 1.62, 0));
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        String world = in.dimension().location().toString(), spot = xyz(at) + " " + num(yaw) + " " + num(pitch);
        places.add(new Place(id, world, spot, at));
        write("tp/" + id, List.of("execute in " + world + " run tp @p " + spot));
        // The way back stands behind whoever arrives.
        Direction back = Direction.fromYRot(yaw).getOpposite();
        BlockPos foot = BlockPos.containing(at).relative(back, 3);
        for (int y = 3; y >= -4; y--)
            if (!in.getBlockState(foot.above(y - 1)).getCollisionShape(in, foot.above(y - 1)).isEmpty() && in.getBlockState(foot.above(y)).canBeReplaced()) {
                foot = foot.above(y);
                break;
            }
        ServerLevel home = level;
        level = in;
        post(foot, back.getOpposite(), "Retour|au domaine", "function gyro:retour", DyeColor.LIGHT_BLUE);
        level = home;
        LOG.info("SELFTEST place {} {} {}", id, world, spot);
    }

    private static boolean sees(ServerLevel in, Vec3 from, Vec3 to) {
        return in.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    private static void load(ServerLevel in, BlockPos p, int r) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                in.getChunk((p.getX() >> 4) + x, (p.getZ() >> 4) + z);
    }

    private record View(Vec3 at, Vec3 to, double worth) {}

    /** The spot on the ground from where most of these points can be seen, with some distance behind them. */
    private View best(ServerLevel in, List<Vec3> points, double near, double far, boolean open, Set<ResourceKey<Biome>> fine) {
        View best = null;
        for (int tries = 0; tries < 500; tries++) {
            Vec3 p = points.get(random.nextInt(points.size()));
            double a = random.nextDouble() * Math.PI * 2, r = near + random.nextDouble() * (far - near);
            int x = (int) Math.floor(p.x + Math.cos(a) * r), z = (int) Math.floor(p.z + Math.sin(a) * r), y;
            if (open)
                y = Showcase.ground(in, new BlockPos(x, 0, z)) + 1;
            else {
                y = (int) p.y + 8;
                while (y > p.y - 9 && !(in.isEmptyBlock(new BlockPos(x, y, z)) && in.isEmptyBlock(new BlockPos(x, y + 1, z)) && in.getBlockState(new BlockPos(x, y - 1, z)).isSolidRender(in, new BlockPos(x, y - 1, z))))
                    y--;
            }
            BlockPos foot = new BlockPos(x, y, z);
            if (!in.getBlockState(foot).canBeReplaced() || !in.getFluidState(foot).isEmpty() || !in.isEmptyBlock(foot.above()) || in.getBlockState(foot.below()).getCollisionShape(in, foot.below()).isEmpty() || y < p.y - 9)
                continue;
            Vec3 at = new Vec3(x + 0.5, y, z + 0.5), eye = at.add(0, 1.62, 0), sum = Vec3.ZERO;
            int seen = 0;
            double large = 0;
            Vec3 look = p.subtract(eye).multiply(1, 0, 1).normalize();
            for (Vec3 q : points)
                if (q.distanceTo(eye) > 4 && q.subtract(eye).multiply(1, 0, 1).normalize().dot(look) > 0.75 && sees(in, eye, q)) {
                    seen++;
                    large += Math.min(1, 12 / q.distanceTo(eye));
                    sum = sum.add(q);
                }
            if (seen < 3)
                continue;
            double depth = 0;
            for (int k = -3; k <= 3; k++) {
                Vec3 way = look.yRot(k * 0.16F).add(0, -0.03, 0).scale(70);
                depth += in.clip(new ClipContext(eye, eye.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty())).getLocation().distanceTo(eye) / 70;
            }
            // Nothing right in front of the eyes, and a landscape that suits the current.
            int leaves = 0;
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-4, 0, -4), foot.offset(4, 5, 4)))
                if (in.getBlockState(q).is(BlockTags.LOGS) || in.getBlockState(q).is(BlockTags.LEAVES))
                    leaves++;
            double worth = Math.min(24, large) + depth * 2.5 - Math.min(20, leaves) - Math.max(0, Math.abs(at.y - p.y - 2) - 4) * 1.5 + (fine.stream().anyMatch(k -> in.getBiome(foot).is(k)) ? 12 : 0);
            if (best == null || worth > best.worth)
                best = new View(at, sum.scale(1.0 / seen), worth);
        }
        return best;
    }

    private static BlockPos closest(ServerLevel in, Current kind, BlockPos from) {
        try {
            var m = Class.forName("dev.gyromancy.world.MapLines").getDeclaredMethod("closest", ServerLevel.class, Current.class, BlockPos.class, int.class, int.class);
            m.setAccessible(true);
            return (BlockPos) m.invoke(null, in, kind, from, 900, 8);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Vec3> points(ServerLevel in, Current kind, BlockPos p) {
        List<Vec3> all = new ArrayList<>();
        Flows.view(in, p.getCenter(), 44, true, (f, start, line) -> {
            if (f.has(kind))
                for (int i = 0; i + 1 < line.size(); i++) {
                    int cuts = Math.max(1, (int) (line.get(i).distanceTo(line.get(i + 1)) / 2));
                    for (int c = 0; c < cuts; c++)
                        all.add(line.get(i).lerp(line.get(i + 1), c / (double) cuts));
                }
        });
        return all;
    }

    /** Looks for the current in several landscapes, and keeps the finest view. */
    private void current(ServerLevel in, Current kind, String id, List<BlockPos> from, Set<ResourceKey<Biome>> fine) {
        View best = null;
        for (BlockPos f : from) {
            BlockPos p = closest(in, kind, f);
            if (p == null)
                continue;
            load(in, p, 4);
            List<Vec3> points = points(in, kind, p);
            View v = points.isEmpty() ? null : best(in, points, 6, 20, in.dimension() == Level.OVERWORLD, fine);
            LOG.info("SELFTEST {} near {}: {} points, {}", id, p, points.size(), v);
            if (v != null && (best == null || v.worth > best.worth))
                best = v;
        }
        if (best != null)
            place(in, id, best.at, best.to);
    }

    @SafeVarargs
    private List<BlockPos> biomes(ResourceKey<Biome>... kinds) {
        List<BlockPos> all = new ArrayList<>();
        for (ResourceKey<Biome> k : kinds) {
            var found = level.findClosestBiome3d(h -> h.is(k), o, 4000, 64, 64);
            if (found != null)
                all.add(found.getFirst());
        }
        return all;
    }

    /** An islet of grass with a cherry tree, for whoever wants to stand beside the Sky. */
    private void islet(BlockPos c, int radius) {
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++)
                for (int y = -radius; y <= 0; y++) {
                    double r = radius * Math.pow(1 + y / (radius + 0.5), 0.6) + (y == 0 ? 0 : random.nextDouble() - 0.6);
                    if (x * x + z * z <= r * r)
                        set(c.offset(x, y, z), (y == 0 ? Blocks.GRASS_BLOCK : y > -3 ? Blocks.DIRT : random.nextInt(6) == 0 ? Blocks.AMETHYST_BLOCK : Blocks.CALCITE).defaultBlockState());
                }
    }

    private void sky() {
        BlockPos p = null;
        for (BlockPos f : biomes(Biomes.JAGGED_PEAKS, Biomes.CHERRY_GROVE, Biomes.MEADOW)) {
            p = closest(level, Current.SKY, f);
            if (p != null)
                break;
        }
        load(level, p, 4);
        List<Vec3> points = points(level, Current.SKY, p);
        points.sort(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(points.getFirst())));
        Vec3 near = points.get(points.size() / 5), far = points.get(points.size() * 4 / 5), along = far.subtract(near).normalize(), side = new Vec3(-along.z, 0, along.x);
        BlockPos c = BlockPos.containing(near.add(side.scale(10)).add(along.scale(-6)).add(0, -2, 0));
        islet(c, 6);
        islandTree = c.offset((int) Math.round(side.x * 3 + along.x * 3), 1, (int) Math.round(side.z * 3 + along.z * 3));
        place(level, "ciel", Vec3.atBottomCenterOf(c.offset((int) Math.round(side.x * 2 - along.x * 3), 1, (int) Math.round(side.z * 2 - along.z * 3))), near.lerp(far, 0.4));
    }

    /** A cave along a Deep line, open to its geode. */
    private void deep() {
        List<BlockPos> geodes = Currents.geodesOf(level);
        LOG.info("SELFTEST geodes {}", geodes.size());
        if (geodes.isEmpty())
            return;
        BlockPos g = geodes.stream().min(java.util.Comparator.comparingDouble(q -> q.distSqr(o))).get();
        load(level, g, 4);
        List<BlockPos> line = Currents.lineOf(g, 1);
        int last = Math.min(line.size() - 1, 44);
        for (int i = 4; i <= last; i += 2) {
            BlockPos c = line.get(i);
            int r = 5 + (i / 6 % 2);
            for (int x = -r; x <= r; x++)
                for (int y = -3; y <= r; y++)
                    for (int z = -r; z <= r; z++) {
                        double d = Math.sqrt(x * x + z * z + y * y * (y < 0 ? 1.8 : 1)) + (Math.floorMod(x * 31 + y * 17 + z * 13 + i, 5)) * 0.18;
                        BlockPos q = c.offset(x, y, z);
                        BlockState s = level.getBlockState(q);
                        if (d < r - 0.4 && !s.is(Blocks.AMETHYST_CLUSTER) && !s.is(Blocks.BEDROCK))
                            set(q, Blocks.AIR.defaultBlockState());
                        else if (d < r + 1.2 && !s.isAir() && !s.is(Blocks.BUDDING_AMETHYST)) {
                            int n = Math.floorMod(q.getX() * 73 + q.getY() * 151 + q.getZ() * 283, 19);
                            set(q, (n < 3 ? Blocks.CALCITE : n < 5 ? Blocks.AMETHYST_BLOCK : n == 5 ? Blocks.SEA_LANTERN : n < 10 ? Blocks.SMOOTH_BASALT : Blocks.DEEPSLATE).defaultBlockState());
                        }
                    }
        }
        for (int i = 8; i <= last - 6; i += 3)
            for (int k = 0; k < 14; k++) {
                BlockPos q = line.get(i).offset(random.nextInt(13) - 6, random.nextInt(9) - 4, random.nextInt(13) - 6);
                for (Direction d : Direction.values())
                    if (level.isEmptyBlock(q) && level.getBlockState(q.relative(d)).is(Blocks.AMETHYST_BLOCK)) {
                        set(q, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, d.getOpposite()));
                        break;
                    }
            }
        BlockPos from = line.get(last - 5);
        while (level.isEmptyBlock(from.below()) && from.getY() > level.getMinBuildHeight() + 5)
            from = from.below();
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                for (int y = -1; y <= 3; y++)
                    if (x * x + z * z < 12)
                        set(from.offset(x, y, z), (y < 0 ? Blocks.SMOOTH_BASALT : Blocks.AIR).defaultBlockState());
        place(level, "profondeurs", Vec3.atBottomCenterOf(from), line.get(12).getCenter());
    }

    private void run(String command) {
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
    }

    /** One of the small ruins, on the flattest land around a point, seen from a few steps away. */
    private void ruin(String kind, String id, BlockPos near, int dx, int dz) {
        BlockPos best = null;
        double least = 1.0E9;
        for (int x = -72; x <= 72; x += 12)
            for (int z = -72; z <= 72; z += 12) {
                int h = rough(near.getX() + x, near.getZ() + z);
                double cost = h < 64 ? 100 : 0;
                for (int k = 0; k < 8; k++)
                    cost += Math.abs(rough(near.getX() + x + (int) (Math.cos(k * 0.785) * 8), near.getZ() + z + (int) (Math.sin(k * 0.785) * 8)) - h);
                if (cost < least) {
                    least = cost;
                    best = new BlockPos(near.getX() + x, h, near.getZ() + z);
                }
            }
        load(level, best, 2);
        BlockPos at = best.atY(ground(best.getX(), best.getZ()) + 1);
        // Room to look at it: no trees around, and level ground under it.
        for (int x = -14; x <= 14; x++)
            for (int z = -14; z <= 14; z++) {
                double r = Math.hypot(x, z);
                if (r > 14)
                    continue;
                int land = ground(at.getX() + x, at.getZ() + z), top = r < 7 ? at.getY() - 1 : r < 10 ? (int) Math.round(Mth.lerp((r - 7) / 3, at.getY() - 1, land)) : land;
                for (int y = top + 1; y < Math.max(land, top) + 28; y++) {
                    BlockPos q = new BlockPos(at.getX() + x, y, at.getZ() + z);
                    BlockState was = level.getBlockState(q);
                    if (y <= land || was.is(BlockTags.LOGS) || was.is(BlockTags.LEAVES) || was.is(Blocks.BEE_NEST) || r < 5 && !was.isAir())
                        set(q, Blocks.AIR.defaultBlockState());
                }
                for (int y = land + 1; y < top; y++)
                    set(new BlockPos(at.getX() + x, y, at.getZ() + z), Blocks.DIRT.defaultBlockState());
                BlockPos floor = new BlockPos(at.getX() + x, top, at.getZ() + z);
                if (level.getFluidState(floor).isEmpty() && level.getFluidState(floor.above()).isEmpty())
                    set(floor, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        Ruins.show(level, at, kind);
        BlockPos eye = at.offset(dx, 0, dz);
        place(level, id, eye.atY(ground(eye.getX(), eye.getZ()) + 1).getBottomCenter(), at.getCenter().add(0, 0.8, 0));
    }

    private void nexus() {
        BlockPos home = o;
        double least = 1.0E9;
        BlockPos best = null;
        for (int a = 0; a < 40; a++) {
            int x = home.getX() + (int) (Math.cos(a * 0.7) * (300 + a * 6)), z = home.getZ() + (int) (Math.sin(a * 0.7) * (300 + a * 6)), h = rough(x, z);
            double cost = h < 64 ? 200 : 0;
            for (int k = 0; k < 12; k++)
                cost += Math.abs(rough(x + (int) (Math.cos(k * 0.52) * 14), z + (int) (Math.sin(k * 0.52) * 14)) - h);
            if (cost < least) {
                least = cost;
                best = new BlockPos(x, h, z);
            }
        }
        load(level, best, 2);
        o = best.atY(ground(best.getX(), best.getZ()));
        int soft = 24;
        for (int x = -soft; x <= soft; x++)
            for (int z = -soft; z <= soft; z++) {
                double r = Math.hypot(x, z), out = (r - 15) / 9;
                if (r > soft)
                    continue;
                int wx = o.getX() + x, wz = o.getZ() + z, land = ground(wx, wz);
                double e = Math.clamp(out, 0, 1);
                int top = (int) Math.round(o.getY() * (1 - e) + land * e);
                for (int y = top + 1; y < Math.max(land, top) + 28; y++)
                    if (!level.isEmptyBlock(new BlockPos(wx, y, wz)))
                        set(new BlockPos(wx, y, wz), Blocks.AIR.defaultBlockState());
                for (int y = top - 1; y > top - 7; y--)
                    if (level.getBlockState(new BlockPos(wx, y, wz)).canBeReplaced() || y > land - 2)
                        set(new BlockPos(wx, y, wz), Blocks.DIRT.defaultBlockState());
                Block floor = r < 2.5 ? Blocks.AMETHYST_BLOCK : Math.abs(r - 6) < 0.6 || Math.abs(r - 11.5) < 0.6 ? Blocks.WAXED_CUT_COPPER : r < 11.5 ? (x * 7 + z * 13 & 7) == 0 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.TUFF_BRICKS : Blocks.GRASS_BLOCK;
                set(new BlockPos(wx, top, wz), floor.defaultBlockState());
                if (floor == Blocks.GRASS_BLOCK && random.nextInt(4) == 0)
                    set(new BlockPos(wx, top + 1, wz), (random.nextInt(3) == 0 ? Blocks.ALLIUM : Blocks.PINK_PETALS).defaultBlockState());
            }
        live(b(0, 1, 0), Stuff.NEXUS.get(NexusBlock.Size.HEARTGLASS).get().defaultBlockState());
        for (int i = 0; i < 6; i++) {
            double a = (i + 0.5) * Math.PI / 3;
            pylon(level, b((int) Math.round(Math.cos(a) * 6), 1, (int) Math.round(Math.sin(a) * 6)), PylonBlock.Size.STURDY, Current.PURE[i]);
        }
        live(b(-2, 1, 10), Stuff.NEXUS.get(NexusBlock.Size.ANDESITE).get().defaultBlockState());
        live(b(2, 1, 10), Stuff.NEXUS.get(NexusBlock.Size.BRASS).get().defaultBlockState());
        for (int i = 0; i < 6; i++)
            run("place feature minecraft:cherry " + xyz(b((int) Math.round(Math.cos(i * 1.047 + 0.3) * 16), 1, (int) Math.round(Math.sin(i * 1.047 + 0.3) * 16))));
        place(level, "nexus", b(9, 1, 3).getBottomCenter(), b(0, 2, 0).getCenter());
        o = home;
    }

    // ------------------------------------------------------------------ Legends, and a land to wreck

    private static final int HALF = 64;
    private BlockPos heart = BlockPos.ZERO;

    /** The flattest dry land that isn't too close. */
    private BlockPos arenaSpot() {
        BlockPos best = null;
        int least = 999;
        for (int x = -640; x <= 640; x += 64)
            for (int z = -640; z <= 640; z += 64) {
                if (Math.hypot(x, z) < 260)
                    continue;
                int low = 999, high = -999;
                for (int dx = -60; dx <= 60; dx += 20)
                    for (int dz = -60; dz <= 60; dz += 20) {
                        int y = rough(o.getX() + x + dx, o.getZ() + z + dz);
                        low = Math.min(low, y);
                        high = Math.max(high, y);
                    }
                if (low > 63 && high - low < least) {
                    least = high - low;
                    best = o.offset(x, 0, z);
                }
            }
        LOG.info("SELFTEST arena at {} with {} blocks of relief", best, least);
        return best == null ? o.offset(0, 0, 400) : best;
    }

    private final List<BlockState> before = new ArrayList<>();

    /** How many solid blocks of the arena aren't what they were the first time. */
    private int land() {
        boolean first = before.isEmpty();
        int i = 0, other = 0;
        for (BlockPos p : BlockPos.betweenClosed(heart.offset(-HALF, -44, -HALF), heart.offset(HALF, 60, HALF))) {
            BlockState s = level.getBlockState(p);
            if (first)
                before.add(s);
            else if (before.get(i++).getBlock() != s.getBlock() && ++other < 12)
                LOG.info("SELFTEST other {} was {} is {}", p.toShortString(), before.get(i - 1).getBlock(), s.getBlock());
        }
        return other;
    }

    private void cabin(BlockPos at, Block wood, Block log) {
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3, corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                BlockPos g = at.offset(x, 0, z);
                for (int y = -4; y <= 0; y++)
                    set(g.above(y), Blocks.COBBLESTONE.defaultBlockState());
                for (int y = 1; y <= 4; y++)
                    set(g.above(y), corner ? log.defaultBlockState() : edge && !(x == 0 && z == 3 && y < 3) ? y == 2 && (x + z) % 2 == 0 ? Blocks.GLASS.defaultBlockState() : wood.defaultBlockState() : Blocks.AIR.defaultBlockState());
                set(g.above(5), wood.defaultBlockState());
                if (Math.abs(x) < 3 && Math.abs(z) < 3)
                    set(g.above(6), wood.defaultBlockState());
            }
        barrel(at.offset(-2, 1, -2), of(Items.BREAD, 12), of(Items.IRON_INGOT, 20), of(Items.DIAMOND, 3), of(Items.APPLE, 9));
        set(at.offset(2, 1, -2), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(at.offset(0, 4, 0), Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private void arena() {
        BlockPos home = o, spot = arenaSpot();
        load(level, spot, 6);
        heart = spot.atY(ground(spot.getX(), spot.getZ()));
        o = heart;
        // Three cabins and a tower.
        for (int[] c : new int[][] {{-26, -18}, {-14, -30}, {-34, -32}}) {
            int y = ground(heart.getX() + c[0], heart.getZ() + c[1]);
            cabin(new BlockPos(heart.getX() + c[0], y, heart.getZ() + c[1]), c[0] == -14 ? Blocks.CHERRY_PLANKS : Blocks.SPRUCE_PLANKS, c[0] == -14 ? Blocks.CHERRY_LOG : Blocks.SPRUCE_LOG);
        }
        BlockPos tower = heart.offset(30, 0, -28).atY(ground(heart.getX() + 30, heart.getZ() - 28));
        for (int y = -4; y <= 18; y++)
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    double far = Math.hypot(x, z);
                    if (far < 3.6)
                        set(tower.offset(x, y, z), (far > 2.6 ? y == 18 && (x + z) % 2 == 0 ? Blocks.AIR : random.nextInt(5) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS : y % 6 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.AIR).defaultBlockState());
                }
        // A cliff full of ore.
        for (int x = -14; x <= 14; x++)
            for (int z = 0; z <= 10; z++) {
                int h = (int) (13 - Math.abs(x) * 0.35 - Math.abs(z - 6) * 0.8 + random.nextInt(2)), y0 = ground(heart.getX() + 34, heart.getZ() + 20);
                for (int y = -4; y <= h; y++) {
                    int luck = random.nextInt(100);
                    set(new BlockPos(heart.getX() + 34 + x, y0 + y, heart.getZ() + 20 + z), (luck < 4 ? Blocks.IRON_ORE : luck < 6 ? Blocks.GOLD_ORE : luck < 9 ? Blocks.COAL_ORE : luck < 10 ? Blocks.DIAMOND_ORE : luck < 13 ? Blocks.COPPER_ORE : Blocks.STONE).defaultBlockState());
                }
            }
        // A dead patch, for Genesis.
        for (int x = -20; x <= 20; x++)
            for (int z = -20; z <= 20; z++) {
                int wx = heart.getX() - 34 + x, wz = heart.getZ() + 26 + z;
                if (Math.hypot(x, z) > 19 + random.nextInt(3))
                    continue;
                int y = ground(wx, wz);
                for (int k = 1; k < 20; k++)
                    set(new BlockPos(wx, y + k, wz), Blocks.AIR.defaultBlockState());
                for (int k = 0; k < 3; k++)
                    set(new BlockPos(wx, y - k, wz), (random.nextInt(7) == 0 ? Blocks.GRAVEL : random.nextInt(9) == 0 ? Blocks.COARSE_DIRT : Blocks.SAND).defaultBlockState());
            }
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(90) - 45, z = random.nextInt(90) - 45;
            if (Math.hypot(x, z) > 18 && !(x < -12 && z > 4) && !(x < -6 && z < -12) && !(x > 16))
                run("place feature minecraft:" + (random.nextBoolean() ? "oak" : "birch") + " " + xyz(new BlockPos(heart.getX() + x, ground(heart.getX() + x, heart.getZ() + z) + 1, heart.getZ() + z)));
        }
        lodge();
        o = home;
    }

    /** Where Legends are taken in hand: at the edge of the arena, with a full nexus, so that nothing costs anything. */
    private void lodge() {
        int gx = heart.getX(), gz = heart.getZ() + 52;
        // On its highest corner, so that nothing hides the arena.
        int top = 0;
        for (int x = -16; x <= 16; x += 4)
            for (int z = -22; z <= 8; z += 3)
                top = Math.max(top, ground(gx + x, gz + z));
        o = new BlockPos(gx, top, gz);
        for (int k = 1; k <= 14; k++)
            for (int x = -5; x <= 5; x++)
                for (int y = ground(gx + x, gz - 6 - k) - top; y <= -k; y++)
                    set(x, y, -6 - k, (y == -k ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState());
        for (int x = -17; x <= 17; x++)
            for (int z = -6; z <= 9; z++)
                for (int y = -8; y <= 14; y++)
                    set(x, y, z, y > 0 ? Blocks.AIR : y == 0 ? Blocks.POLISHED_TUFF : Blocks.DEEPSLATE_BRICKS);
        pavilion(-13, -2, 13, 8, 5, Blocks.CALCITE, Blocks.WAXED_CUT_COPPER);
        String[][] all = {{"Chute|du ciel", "touch slam explode flame"}, {"Trou noir", "touch implode silence condense"}, {"Appel|du dragon", "self summon flame lift"}, {"Vol|supersonique", "self lift push hasten"},
                {"Dernier mot", "touch harm wither strip"}, {"Rembobinage", "self revert slow mend"}, {"Souffle|retenu", "self slow silence frost"}, {"Apothéose", "self shield hasten light"}, {"Colosse", "self grow slam shield"},
                {"Mille lames", "self harm light scatter"}, {"Tempête", "touch storm water lift"}, {"Genèse", "touch grow water generate"}, {"La Grande|Roue", "touch light storm harm"}};
        ItemStack[] every = new ItemStack[8];
        for (int i = 0; i < all.length; i++) {
            int x = -12 + i * 2;
            ItemStack w = wand("Droite : " + all[i][0].replace("|", " ") + "  |  Gauche : retour en arrière", all[i][1], "self revert");
            barrel(b(x, 1, 7), w);
            set(x, 1, 8, Blocks.TUFF_BRICKS);
            set(x, 2, 8, Blocks.TUFF_BRICKS);
            set(x, 3, 8, Blocks.TUFF_BRICKS);
            sign(b(x, 2, 7), Direction.NORTH, all[i][0], i == 12 ? DyeColor.YELLOW : DyeColor.MAGENTA);
        }
        for (int i = 0; i < 7; i++)
            every[i] = wand("Droite : " + all[i * 2][0].replace("|", " ") + "  |  Gauche : " + (i < 6 ? all[i * 2 + 1][0].replace("|", " ") : "retour en arrière"), all[i * 2][1], i < 6 ? all[i * 2 + 1][1] : "self revert");
        every[7] = of(Gyromancy.GRIMOIRE.get(), 1);
        barrel(b(-10, 1, 1), every);
        board(-10, 0, Direction.NORTH, "Toutes les|Légendes|en 7 baguettes");
        board(0, -4, Direction.NORTH, "Le terrain de jeu|Tout se casse,|tout revient,|rien ne coûte");
        // Six winds, one table.
        live(b(0, 1, 3), Stuff.NEXUS.get(NexusBlock.Size.HEARTGLASS).get().defaultBlockState());
        for (int i = 0; i < 6; i++)
            pylon(level, b(-5 + i * 2, 1, 5), PylonBlock.Size.STURDY, Current.PURE[i]);
        String at = xyz(new Vec3(heart.getX() + 0.5, heart.getY() + 2, heart.getZ() + 0.5));
        List<String> horde = new ArrayList<>(), herd = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            double a = i * 2.4, r = 4 + i * 0.55;
            int x = (int) (heart.getX() + Math.cos(a) * r), z = (int) (heart.getZ() + Math.sin(a) * r), y = ground(x, z) + 1;
            String who = i % 5 == 4 ? "stray" : i % 7 == 3 ? "cave_spider" : "husk";
            horde.add("summon minecraft:" + who + " " + x + " " + y + " " + z + " {Tags:[\"horde\"],PersistenceRequired:1b}");
            if (i < 14)
                herd.add("summon minecraft:" + (i % 3 == 0 ? "sheep" : i % 3 == 1 ? "cow" : "pig") + " " + x + " " + y + " " + z);
        }
        write("arene/horde", horde);
        write("arene/betes", herd);
        write("arene/gardien", List.of("summon minecraft:warden " + at + " {PersistenceRequired:1b}"));
        write("arene/wither", List.of("summon minecraft:wither " + at.replaceFirst(" (\\S+) ", " " + (heart.getY() + 12) + " ")));
        write("arene/neuve", List.of("gyromancy arena reset"));
        write("arene/savoir", List.of("execute as @p run gyromancy everything"));
        String[][] posts = {{"TOUT|REMETTRE|À NEUF", "arene/neuve"}, {"Une horde", "arene/horde"}, {"Un Warden", "arene/gardien"}, {"Un Wither", "arene/wither"}, {"Des bêtes", "arene/betes"}, {"Tout savoir|(grimoire|complet)", "arene/savoir"}};
        for (int i = 0; i < posts.length; i++)
            post(b(-3 + i * 3, 1, -1), Direction.NORTH, posts[i][0], "function gyro:" + posts[i][1], i == 0 ? DyeColor.LIME : i == 5 ? DyeColor.PINK : DyeColor.RED);
        place(level, "arene", b(0, 1, -5).getBottomCenter(), heart.getCenter().add(0, 1, 0));
    }

    // ------------------------------------------------------------------ the order of things

    /** One piece of work on the server. The client waits for it, so that nothing runs behind. */
    private void work(String name, Runnable what) {
        t.then(2, () -> {
            asked++;
            SelfTest.server().execute(() -> {
                long start = System.currentTimeMillis();
                try {
                    what.run();
                } catch (RuntimeException e) {
                    LOG.error("SELFTEST {}", name, e);
                }
                LOG.info("SELFTEST built {} in {} ms", name, System.currentTimeMillis() - start);
                done++;
            });
        });
        t.when(() -> done >= asked);
    }

    private void visit(java.util.function.Supplier<Place> where, int wait) {
        t.then(2, () -> {
            Place p = where.get();
            if (p != null)
                SelfTest.run("execute in " + p.world + " run tp @p " + p.spot);
        });
        t.then(wait, () -> {});
        t.when(() -> Minecraft.getInstance().level != null && Minecraft.getInstance().level.hasChunkAt(Minecraft.getInstance().player.blockPosition()) && Minecraft.getInstance().levelRenderer.hasRenderedAllSections());
    }

    private Place find(String id) {
        return places.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
    }

    void build() {
        t.then(5, () -> {
            Minecraft.getInstance().options.renderDistance().set(10);
            Minecraft.getInstance().options.hideGui = true;
        });
        t.then(5, () -> SelfTest.run("gamerule doFireTick false", "gamerule keepInventory true", "gamerule commandBlockOutput false", "gamerule doTraderSpawning false", "gamerule doPatrolSpawning false", "gamerule announceAdvancements false",
                "gamerule commandModificationBlockLimit 2000000", "gyromancy everything", "time set 1500"));
        work("place", () -> {
            level = SelfTest.server().overworld();
            functions = level.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("gyromancy_domaine/data/gyro/function");
            try {
                Files.createDirectories(functions);
                Files.writeString(functions.getParent().getParent().getParent().resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":48,\"description\":\"Gyromancy : le domaine\"}}");
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            o = new BlockPos(204, 70, -908); // the flattest land around
            for (int x = WEST - 16; x <= EAST + 16; x += 16)
                for (int z = -SIDE - 16; z <= SIDE + 16; z += 16)
                    level.getChunk(b(x, 0, z));
        });
        // The player stands there while it is built, so that everything is awake.
        t.then(2, () -> SelfTest.server().execute(() -> SelfTest.me().teleportTo(level, o.getX() - 26, o.getY() + 30, o.getZ(), 90, 30)));
        t.then(2, SelfTest::fly);
        t.then(60, () -> {});
        t.when(() -> Minecraft.getInstance().level.hasChunkAt(b(EAST, 0, 0)) && Minecraft.getInstance().level.hasChunkAt(b(WEST, 0, 0)));
        work("land", this::level);
        work("biome", () -> {
            for (int x = WEST - 12; x <= EAST + 12; x += 32)
                run("fillbiome " + xyz(b(x, -8, -SIDE - 12)) + " " + xyz(b(Math.min(x + 31, EAST + 12), 32, SIDE + 12)) + " minecraft:cherry_grove");
        });
        work("trees", this::trees);
        work("workshop", this::workshop);
        work("field", this::field);
        work("power", this::power);
        work("source", this::source);
        work("mine", this::mine);
        work("garden", this::garden);
        work("crystals", this::crystals);
        work("creatures", this::creatures);
        work("deck", this::deck);
        work("range", this::range);
        work("teleporters", this::teleporters);
        work("flowers", this::flowers);
        work("arrival", () -> {
            write("retour", List.of("execute in minecraft:overworld run tp @p " + xyz(b(24, 1, 12).getBottomCenter()) + " 180 0"));
            places.add(new Place("domaine", "minecraft:overworld", xyz(b(34, 1, 0).getBottomCenter()) + " 90 0", b(34, 1, 0).getCenter()));
            run("setworldspawn " + xyz(b(34, 1, 0)) + " 90");
        });
        work("wind", () -> current(level, Current.WIND, "vent", biomes(Biomes.CHERRY_GROVE, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.FLOWER_FOREST), Set.of(Biomes.CHERRY_GROVE, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.FLOWER_FOREST)));
        work("tide", () -> current(level, Current.TIDE, "maree", biomes(Biomes.BEACH, Biomes.RIVER, Biomes.WARM_OCEAN, Biomes.MANGROVE_SWAMP), Set.of(Biomes.BEACH, Biomes.RIVER, Biomes.MANGROVE_SWAMP)));
        work("sky", this::sky);
        work("ember", () -> current(level.getServer().getLevel(Level.NETHER), Current.EMBER, "braise", List.of(new BlockPos(0, 50, 0), new BlockPos(300, 50, 100), new BlockPos(-250, 50, 300), new BlockPos(150, 50, -350)), Set.of()));
        work("void", () -> current(level.getServer().getLevel(Level.END), Current.VOID, "vide", List.of(new BlockPos(1300, 62, 0), new BlockPos(1150, 62, 700), new BlockPos(1500, 62, -500)), Set.of()));
        work("camp", () -> ruin("CAMP", "camp", o.offset(180, 0, 120), 8, 5));
        work("stones", () -> ruin("STONE", "pierres", o.offset(150, 0, -160), 7, 2));
        work("old wheel", () -> ruin("WHEEL", "atelier", o.offset(-40, 0, 200), -3, -8));
        work("observatory", () -> {
            BlockPos p = new BlockPos(o.getX() - 20, Math.max(0, o.getY() - 45), o.getZ() - 120);
            load(level, p, 1);
            Ruins.show(level, p, "OBSERVATORY");
            place(level, "observatoire", p.offset(4, 0, 1).getBottomCenter(), p.getCenter().add(0, 0.9, 0));
        });
        work("beacon", () -> {
            BlockPos p = o.offset(60, 105, 80);
            load(level, p, 1);
            Ruins.show(level, p, "BEACON");
            place(level, "balise", p.offset(1, 1, 3).getBottomCenter(), p.getCenter().add(0, 2, -0.5));
        });
        work("nexus", this::nexus);
        work("arena", this::arena);
        visit(() -> find("arene"), 60);
        work("arena kept", () -> run("gyromancy arena save " + xyz(heart.offset(-HALF, -44, -HALF)) + " " + xyz(heart.offset(HALF, 60, HALF))));
        // Wreck it, look, and see that it comes back.
        t.then(5, () -> SelfTest.run("reload", "gamemode creative @p"));
        t.then(60, () -> SelfTest.run("function gyro:arene/horde"));
        work("count", this::land);
        String[][] few = {{"touch slam explode flame", "52", "30"}, {"touch storm water lift", "90", "0"}, {"touch light storm harm", "75", "40"}, {"touch implode silence condense", "110", "0"}};
        for (String[] f : few) {
            t.then(5, () -> SelfTest.server().execute(() -> {
                var me = SelfTest.me();
                me.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, SelfTest.wand(5, f[0], "self revert"));
                me.teleportTo(level, heart.getX() + 0.5, ground(heart.getX(), heart.getZ() + 44) + 9, heart.getZ() + 44.5, 180, 14);
            }));
            t.then(4, SelfTest::fly);
            t.then(25, () -> SelfTest.server().execute(() -> LOG.info("SELFTEST arena cast {} {}", f[0], dev.gyromancy.spell.CastHandler.cast(SelfTest.me(), true))));
            t.then(Integer.parseInt(f[1]), () -> SelfTest.picture("a-" + f[0].split(" ")[1] + "-0"));
            if (!f[2].equals("0"))
                t.then(Integer.parseInt(f[2]), () -> SelfTest.picture("a-" + f[0].split(" ")[1] + "-1"));
            t.then(170, () -> {});
        }
        work("wrecked", () -> LOG.info("SELFTEST blocks wrecked: {}", land()));
        t.then(5, () -> SelfTest.run("gyromancy arena reset"));
        t.then(90, () -> {});
        work("again", () -> LOG.info("SELFTEST blocks still wrecked: {}", land()));
        t.then(5, () -> SelfTest.picture("a-reset"));
        work("confluence", () -> {
            BlockPos a = Ruins.confluence(level, o);
            place(level, "confluence", a.offset(19, 1, 6).getBottomCenter(), a.getCenter().add(0, 2.5, 0));
        });
        // The sky ruin and the deep lines come with their chunks, a few at a time.
        visit(() -> find("confluence"), 260);
        work("way back", () -> {
            Place p = find("confluence");
            barrel(BlockPos.containing(p.at).offset(1, 0, 2), of(Stuff.RADIANT_CRYSTAL.get(), 16), wand("Droite : bombe de feu  |  Gauche : rayon de foudre", "touch bolt impact self area flame", "touch beam storm"), of(Items.GOLDEN_APPLE, 8));
            level.setBlockAndUpdate(BlockPos.containing(p.at).relative(Direction.EAST, 2).below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        });
        visit(() -> find("ciel"), 60);
        work("island tree", () -> run("place feature minecraft:cherry " + xyz(islandTree)));
        work("deep", this::deep);
        visit(() -> find("domaine"), 40);
        t.then(5, () -> SelfTest.run("reload"));
        t.then(80, () -> {});
        for (int[] at : new int[][] {{-30, 0}, {-60, 0}, {0, 0}})
            work("machines", () -> {
                SelfTest.me().teleportTo(level, o.getX() + at[0], o.getY() + 1, o.getZ() + at[1], 90, 0);
                for (String f : new String[] {"champ", "laiton", "mine", "jardin", "creatures", "cibles"})
                    if (at[1] == 0 && at[0] == 0 || at[0] == -60 && f.equals("cibles") || at[0] == -30 && (f.equals("creatures") || f.equals("mine")))
                        run("function gyro:" + f);
            });
        t.then(60, () -> {});
        work("bearings", () -> bearings.forEach(q -> {
            if (level.getBlockEntity(q) instanceof MechanicalBearingBlockEntity bearing && !bearing.isRunning())
                bearing.assemble();
            LOG.info("SELFTEST bearing {} {}", q, level.getBlockEntity(q) instanceof MechanicalBearingBlockEntity m && m.isRunning());
        }));
        // A look at each place, once.
        String[] ids = {"vent", "maree", "profondeurs", "ciel", "braise", "vide", "camp", "pierres", "atelier", "observatoire", "balise", "confluence", "nexus", "arene"};
        for (String id : ids) {
            visit(() -> find(id), 70);
            if (List.of("vent", "maree", "profondeurs", "ciel", "braise", "vide").contains(id))
                t.then(1, () -> SelfTest.run("item replace entity @p weapon.offhand with gyromancy:current_lens"));
            t.then(30, () -> SelfTest.picture("t-" + id));
            t.then(1, () -> SelfTest.run("item replace entity @p weapon.offhand with air"));
        }
        double[][] looks = {{34, 1.6, 0, 90, 0}, {30, 16, 34, 125, 24}, {24, 1, -4, 180, 4}, {6, 1.5, -5, 180, 4}, {-12, 2, -4.5, 180, 8}, {-30, 1, -4, 180, 0}, {-48, 1, -4, 180, 0}, {24, 1, 9.5, 0, 0}, {6, 2, 6, 0, 10}, {-12, 1, 6, 0, 4}, {-30, 2, 4, 0, 12}, {-48, 2, 4, 0, 0}, {-62, 1.5, 0, 90, 2}, {-90, 22, -30, -55, 26}};
        for (int i = 0; i < looks.length; i++) {
            double[] l = looks[i];
            int n = i;
            t.then(2, () -> {
                SelfTest.server().execute(() -> SelfTest.me().teleportTo(level, o.getX() + 0.5 + l[0], o.getY() + l[1], o.getZ() + 0.5 + l[2], (float) l[3], (float) l[4]));
                SelfTest.fly();
            });
            t.then(i < 2 ? 80 : 30, () -> {});
            t.when(() -> Minecraft.getInstance().levelRenderer.hasRenderedAllSections());
            t.then(20, () -> SelfTest.picture("e-" + String.format("%02d", n)));
        }
        visit(() -> find("domaine"), 40);
        for (boolean back : new boolean[] {false, true}) {
            work("press", () -> {
                var me = SelfTest.me();
                ServerLevel in = me.serverLevel();
                BlockPos.betweenClosedStream(back ? me.blockPosition().offset(-6, -5, -6) : gate, back ? me.blockPosition().offset(6, 5, 6) : gate)
                        .filter(q -> in.getBlockState(q).getBlock() instanceof ButtonBlock).findFirst()
                        .ifPresentOrElse(q -> ((ButtonBlock) in.getBlockState(q).getBlock()).press(in.getBlockState(q), in, q, me), () -> LOG.error("SELFTEST no button"));
            });
            t.then(60, () -> LOG.info("SELFTEST pressed: now in {} at {}", SelfTest.me().serverLevel().dimension().location(), SelfTest.me().position()));
        }
        t.then(60, () -> {});
        work("goodbye", () -> {
            var me = SelfTest.me();
            // Grazing animals would stand in the way.
            for (var a : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, net.minecraft.world.phys.AABB.encapsulatingFullBlocks(b(WEST - 20, -10, -SIDE - 20), b(EAST + 20, 40, SIDE + 20))))
                if (!a.getTags().contains("enclos"))
                    a.discard();
            me.getInventory().clearContent();
            me.getInventory().setItem(0, wand("Droite : bombe de feu  |  Gauche : minage et ramassage", "touch bolt impact self area flame", "pair touch area break gather"));
            me.getInventory().setItem(1, of(Stuff.CURRENT_LENS.get(), 1));
            me.getInventory().setItem(2, of(Gyromancy.GRIMOIRE.get(), 1));
            me.getInventory().setItem(3, of(Gyromancy.RUNE_CHISEL.get(), 1));
            me.teleportTo(level, o.getX() + 34.5, o.getY() + 1, o.getZ() + 0.5, 90, 0);
            run("time set 1500");
        });
        t.then(60, () -> {});
    }
}
