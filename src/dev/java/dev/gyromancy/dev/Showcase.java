package dev.gyromancy.dev;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.ReaderBlock;
import dev.gyromancy.block.ReaderBlockEntity;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.block.SpiritLanternBlock;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Ruins;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

/** Sets the stage for the pictures of the mod's page. Everything in them is the real game. */
final class Showcase {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();
    private final SelfTest t;
    /** Middle of the stage, at the height of the floor. The camera stands to the east and looks west. */
    BlockPos o = BlockPos.ZERO;

    Showcase(SelfTest test) {
        t = test;
        // Once the visible parts are chosen, the game must forget it was given them, or it draws their outline.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent event) -> {
            if (wide != null && event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES)
                try {
                    field("capturedFrustum").set(MC.levelRenderer, null);
                } catch (ReflectiveOperationException e) {
                    LOG.error("SELFTEST frustum", e);
                }
        });
    }

    void play(String scene) {
        t.then(5, () -> {
            MC.options.renderDistance().set(scene.equals("icons") ? 6 : 14);
            MC.options.fov().set(62);
            MC.options.bobView().set(false);
        });
        switch (scene) {
            case "icons" -> icons();
            case "workshop" -> workshop();
            case "wilds" -> wilds();
            case "casts" -> casts();
            case "more" -> more();
            default -> heights();
        }
    }

    // ------------------------------------------------------------------ the camera

    /** Paints the world several times larger than the window, one tile after the other. No interface, only the world and the hand. */
    static void big(String name, int times) {
        RenderTarget main = MC.getMainRenderTarget();
        int w = main.width, h = main.height;
        NativeImage all = new NativeImage(w * times, h * times, false);
        MC.gameRenderer.setRenderBlockOutline(false);
        MC.gameRenderer.setRenderHand(hand);
        try {
            // What is visible was worked out for the whole picture in the last frame. A single tile would confuse that.
            if (times > 1) {
                var pos = MC.gameRenderer.getMainCamera().getPosition();
                ((org.joml.Vector3d) field("frustumPos").get(MC.levelRenderer)).set(pos.x, pos.y, pos.z);
                wide = field("cullingFrustum").get(MC.levelRenderer);
            }
            for (int i = 0; i < times; i++)
                for (int j = 0; j < times; j++) {
                    zoom("zoom", times);
                    zoom("zoomX", times - 1 - 2F * j);
                    zoom("zoomY", times - 1 - 2F * i);
                    main.bindWrite(true);
                    if (times > 1)
                        field("capturedFrustum").set(MC.levelRenderer, wide);
                    MC.gameRenderer.renderLevel(DeltaTracker.ONE);
                    try (NativeImage tile = Screenshot.takeScreenshot(main)) {
                        for (int y = 0; y < h; y++)
                            for (int x = 0; x < w; x++)
                                all.setPixelRGBA(j * w + x, i * h + y, tile.getPixelRGBA(x, y));
                    }
                }
            field("capturedFrustum").set(MC.levelRenderer, null);
            zoom("zoom", 1);
            zoom("zoomX", 0);
            zoom("zoomY", 0);
        } catch (ReflectiveOperationException e) {
            LOG.error("SELFTEST zoom", e);
        }
        MC.gameRenderer.setRenderBlockOutline(true);
        MC.gameRenderer.setRenderHand(true);
        net.minecraft.Util.ioPool().execute(() -> {
            try (all) {
                File file = new File(MC.gameDirectory, "screenshots/" + name + ".png");
                file.getParentFile().mkdirs();
                all.writeToFile(file);
            } catch (IOException e) {
                LOG.error("SELFTEST picture {}", name, e);
            }
        });
    }

    private static boolean hand;
    private static Object wide;

    private static java.lang.reflect.Field field(String name) throws ReflectiveOperationException {
        var f = net.minecraft.client.renderer.LevelRenderer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static void zoom(String field, float value) throws ReflectiveOperationException {
        var f = net.minecraft.client.renderer.GameRenderer.class.getDeclaredField(field);
        f.setAccessible(true);
        f.setFloat(MC.gameRenderer, value);
    }

    static void still(String name) {
        big(name, 3);
    }

    /** A point of the stage: to the right, up and away from the camera. */
    Vec3 at(double right, double up, double away) {
        return new Vec3(o.getX() + 0.5 - away, o.getY() + up, o.getZ() + 0.5 - right);
    }

    BlockPos b(int right, int up, int away) {
        return new BlockPos(o.getX() - away, o.getY() + up, o.getZ() - right);
    }

    void look(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        float yaw = (float) Math.toDegrees(Mth.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        SelfTest.server().execute(() -> SelfTest.me().teleportTo(SelfTest.me().serverLevel(), from.x, from.y - 1.62, from.z, yaw, pitch));
        SelfTest.fly();
    }

    void film(String name, int frames, Consumer<Integer> each) {
        for (int i = 0; i < frames; i++) {
            int k = i;
            t.then(1, () -> {
                each.accept(k);
                big(name + "-" + String.format("%03d", k), 1);
            });
        }
    }

    // ------------------------------------------------------------------ the place

    private void find(ResourceKey<Biome> biome, int skip) {
        t.then(10, () -> SelfTest.run("gamerule doFireTick false", "gamerule mobGriefing false", "gamerule randomTickSpeed 0", "weather clear", "time set 6000"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            var found = level.findClosestBiome3d(h -> h.is(biome), p.offset(skip, 0, 0), 6400, 32, 64);
            LOG.info("SELFTEST {} at {}", biome.location(), found);
            if (found != null)
                SelfTest.me().teleportTo(level, found.getFirst().getX(), 200, found.getFirst().getZ(), 90, 30);
        }));
        t.then(2, () -> SelfTest.fly());
        t.then(260, () -> SelfTest.build((level, p) -> {
            double best = 1.0E9;
            for (int dx = -72; dx <= 72; dx += 4)
                for (int dz = -72; dz <= 72; dz += 4) {
                    BlockPos c = p.offset(dx, 0, dz);
                    int y = ground(level, c);
                    double cost = level.getBiome(c.atY(y)).is(biome) ? 0 : 200;
                    for (int i = 0; i < 24; i++) {
                        double a = i * Math.PI / 12;
                        int near = ground(level, c.offset((int) (Math.cos(a) * 9), 0, (int) (Math.sin(a) * 9)));
                        cost += Math.abs(near - y);
                    }
                    // Nothing high in front, and nothing between the camera and the stage.
                    for (int f = 12; f <= 56; f += 4)
                        cost += Math.max(0, ground(level, c.offset(-f, 0, 0)) - y - 3) * 1.5;
                    for (int f = 8; f <= 16; f += 4)
                        cost += Math.max(0, ground(level, c.offset(f, 0, 0)) - y - 1) * 2;
                    if (level.getFluidState(c.atY(y)).isEmpty() && cost < best) {
                        best = cost;
                        o = c.atY(y);
                    }
                }
            LOG.info("SELFTEST stage {} cost {}", o, best);
        }));
        t.then(5, () -> look(at(0, 6, -9), at(0, 1, 6)));
        t.then(60, () -> {});
    }

    static int ground(ServerLevel level, BlockPos p) {
        level.getChunk(p.getX() >> 4, p.getZ() >> 4); // the height of a chunk that isn't there is the bottom of the world
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) - 1;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(p.getX(), y, p.getZ());
        while (y > 40 && (level.getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS) || level.getBlockState(q).is(net.minecraft.tags.BlockTags.LEAVES) || level.getBlockState(q).canBeReplaced()))
            q.setY(--y);
        return y;
    }

    static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2 | 16);
    }

    static void set(ServerLevel level, BlockPos p, Block b) {
        set(level, p, b.defaultBlockState());
    }

    static <T> T entity(ServerLevel level, BlockPos p, Class<T> kind) {
        return kind.cast(level.getBlockEntity(p));
    }

    /** A round terrace of stone, wood and copper, with grass around it. */
    void terrace(ServerLevel level, BlockPos c, int radius, boolean paved) {
        for (int x = -radius - 5; x <= radius + 5; x++)
            for (int z = -radius - 5; z <= radius + 5; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > radius + 4)
                    continue;
                for (int y = 1; y < 20; y++)
                    if (r <= radius + 1 || y < 9 && r <= radius + 4 && !level.getBlockState(c.offset(x, y, z)).is(net.minecraft.tags.BlockTags.LOGS) && !level.getBlockState(c.offset(x, y, z)).is(net.minecraft.tags.BlockTags.LEAVES))
                        set(level, c.offset(x, y, z), Blocks.AIR);
                for (int y = -1; y > -9; y--)
                    if (level.getBlockState(c.offset(x, y, z)).canBeReplaced())
                        set(level, c.offset(x, y, z), Blocks.DIRT);
                Block floor = Blocks.GRASS_BLOCK;
                if (paved && r <= radius + 0.3)
                    floor = r > radius - 0.9 ? (x * 5 + z * 3 & 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.POLISHED_DEEPSLATE : Math.abs(r - 4) < 0.55 ? Blocks.WAXED_CUT_COPPER : r < 4 ? (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES
                            : (x * 7 + z * 13 & 7) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES;
                set(level, c.offset(x, 0, z), floor);
            }
    }

    private static void drops() {
        SelfTest.run("kill @e[type=item]");
    }

    // ------------------------------------------------------------------ pieces of machinery

    static void motor(ServerLevel level, BlockPos p, Direction to, int speed) {
        level.setBlockAndUpdate(p, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, to));
        if (level.getBlockEntity(p) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity m) {
            try {
                var f = com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity.class.getDeclaredField("generatedSpeed");
                f.setAccessible(true);
                ((com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour) f.get(m)).setValue(speed);
            } catch (ReflectiveOperationException e) {
                LOG.error("SELFTEST motor", e);
            }
        }
    }

    private BlockPos stand;

    void stand(ServerLevel level, BlockPos p, int age, Gear gear, String sunwise, String widdershins) {
        level.setBlockAndUpdate(p, Gyromancy.SINGING_STAND.get().defaultBlockState());
        SingingStandBlockEntity s = entity(level, p, SingingStandBlockEntity.class);
        s.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.values()[age]).get());
        s.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.values()[age]).get());
        s.gear = new ItemStack(Gyromancy.GEARS.get(gear).get());
        Rings rings = Rings.EMPTY;
        if (!sunwise.isEmpty())
            rings = rings.with(true, SelfTest.glyphs(sunwise));
        if (!widdershins.isEmpty())
            rings = rings.with(false, SelfTest.glyphs(widdershins));
        s.gear.set(Gyromancy.RINGS.get(), rings);
        s.tight = 1;
        s.notifyUpdate();
        stand = p;
    }

    static void wheel(ServerLevel level, BlockPos p, SpellHubBlock.Size size, Direction.Axis axis, Direction reader, int far, String runes) {
        level.setBlockAndUpdate(p, Gyromancy.HUBS.get(size).get().defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
        SpellHubBlockEntity hub = entity(level, p, SpellHubBlockEntity.class);
        for (Glyph g : SelfTest.glyphs(runes))
            hub.place(g);
        hub.notifyUpdate();
        BlockPos at = p.relative(reader, far);
        level.setBlockAndUpdate(at, Gyromancy.READER.get().defaultBlockState().setValue(ReaderBlock.FACING, reader));
        entity(level, at, ReaderBlockEntity.class).input.insertItem(0, new ItemStack(Items.AMETHYST_SHARD, 64), false);
        entity(level, at, ReaderBlockEntity.class).input.insertItem(0, new ItemStack(Items.AMETHYST_SHARD, 64), false);
    }

    static PylonBlockEntity pylon(ServerLevel level, BlockPos p, PylonBlock.Size size, Current holds, BlockPos... from) {
        level.setBlockAndUpdate(p, Stuff.PYLONS.get(size).get().defaultBlockState());
        PylonBlockEntity e = entity(level, p, PylonBlockEntity.class);
        if (holds != null)
            e.hold(holds);
        for (BlockPos f : from)
            e.link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), f));
        return e;
    }

    static void lantern(ServerLevel level, BlockPos p, String... spells) {
        level.setBlockAndUpdate(p, Stuff.SPIRIT_LANTERN.get().defaultBlockState());
        var lantern = entity(level, p, SpiritLanternBlock.Entity.class);
        for (int i = 0; i < spells.length; i++) {
            ItemStack s = new ItemStack(Stuff.SPIRIT_CRYSTAL.get());
            s.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, SelfTest.glyphs(spells[i])));
            lantern.spirits.set(i, s);
        }
        level.sendBlockUpdated(p, lantern.getBlockState(), lantern.getBlockState(), 2);
    }

    // ------------------------------------------------------------------ the workshop

    private void workshop() {
        find(Biomes.CHERRY_GROVE, 0);
        t.then(5, () -> SelfTest.build((level, p) -> {
            BlockPos c = b(0, 0, 7);
            terrace(level, c, 10, true);
            // In the middle, a wand waits for its spells.
            motor(level, c, Direction.UP, 16);
            stand(level, c.above(), 4, Gear.TWIN, "touch bolt impact self area flame push", "touch area gather break");
            // On the left, a wheel turns.
            BlockPos hub = b(-5, 3, 9);
            for (int y = 1; y <= 3; y++)
                set(level, b(-5, y, 11), AllBlocks.ANDESITE_CASING.getDefaultState());
            motor(level, b(-5, 3, 10), Direction.EAST, 8);
            wheel(level, hub, SpellHubBlock.Size.BRASS, Direction.Axis.X, Direction.NORTH, 2, "self items gather touch light self hasten");
            level.setBlockAndUpdate(b(-3, 1, 9), AllBlocks.METAL_GIRDER.getDefaultState());
            level.setBlockAndUpdate(b(-3, 2, 9), AllBlocks.METAL_GIRDER.getDefaultState());
            // Behind and to the right, two currents cross.
            BlockPos tide = b(-9, 1, 17), ember = b(11, 1, 14), both = b(5, 1, 9);
            for (BlockPos q : List.of(tide, ember))
                for (int y = 0; y > -6; y--)
                    set(level, q.offset(0, y - 1, 0), Blocks.CALCITE);
            pylon(level, tide, PylonBlock.Size.STURDY, Current.TIDE);
            pylon(level, ember, PylonBlock.Size.STURDY, Current.EMBER);
            pylon(level, both, PylonBlock.Size.BRASS, null, tide, ember);
            // Furniture.
            set(level, b(7, 1, 6), AllBlocks.BRASS_CASING.getDefaultState());
            set(level, b(7, 2, 6), Blocks.LANTERN);
            set(level, b(8, 1, 7), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            set(level, b(-7, 1, 5), Blocks.CHISELED_BOOKSHELF);
            set(level, b(-8, 1, 6), Blocks.BOOKSHELF);
            set(level, b(-8, 2, 6), Blocks.LANTERN);
            set(level, b(-7, 1, 6), Blocks.BOOKSHELF);
            set(level, b(3, 1, 12), Blocks.BUDDING_AMETHYST);
            set(level, b(3, 2, 12), Blocks.AMETHYST_CLUSTER);
            set(level, b(-2, 1, 13), Blocks.AMETHYST_BLOCK);
            set(level, b(-2, 2, 13), Blocks.AMETHYST_CLUSTER);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4, r = 11.5 + i % 3;
                BlockPos q = c.offset((int) (Math.cos(a) * r), 1, (int) (Math.sin(a) * r));
                if (level.getBlockState(q.below()).is(Blocks.GRASS_BLOCK) && level.getBlockState(q).isAir())
                    set(level, q, i % 4 == 0 ? Blocks.ALLIUM : i % 4 == 1 ? Blocks.SHORT_GRASS : Blocks.PINK_PETALS);
            }
        }));
        t.then(5, () -> SelfTest.run("time set 12750"));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(0.7, 3.1, 2.0), at(-0.7, 2.9, 8)));
        t.then(100, () -> still("a-workshop-1"));
        t.then(5, () -> SelfTest.run("time set 13100"));
        t.then(5, () -> look(at(-2.0, 2.6, 1.6), at(0.9, 2.8, 8.4)));
        t.then(60, () -> still("a-workshop-2"));
        // The wheel, close.
        t.then(5, () -> look(at(-2.6, 3.9, 4.6), at(-4.5, 3.5, 9)));
        t.then(60, () -> still("a-wheel"));
        // The crossing.
        t.then(5, () -> look(at(3.4, 2.9, 4.6), at(5.2, 2.2, 10.4)));
        t.then(60, () -> still("a-crossing"));
        // Writing, close.
        t.then(5, () -> hand = true);
        t.then(5, () -> SelfTest.hold(new ItemStack(Gyromancy.RUNE_CHISEL.get())));
        t.then(5, () -> look(at(0, 2.9, 4.35), at(0, 3, 7)));
        t.then(30, () -> SelfTest.gaze(stand, 0, 0));
        t.then(10, () -> still("a-write"));
        trace(Glyph.STRONGER);
        SelfTest h = t;
        h.then(5, () -> hand = false);
    }

    /** Films a glyph that is traced with the gaze. */
    private void trace(Glyph g) {
        int n = g.path.length / 2;
        double s = 0.19;
        t.then(5, () -> SelfTest.gaze(stand, Glyph.gridX(g.path[0], g.path[1]) * s, -Glyph.gridY(g.path[1]) * s));
        t.then(4, () -> SelfTest.run("tick rate 6"));
        film("f-trace-a", 6, k -> {});
        t.then(1, () -> SelfTest.press(true));
        int per = 6;
        film("f-trace-b", (n - 1) * per, k -> {
            int i = k / per + 1;
            double f = (k % per + 1) / (double) per;
            SelfTest.gaze(stand, Mth.lerp(f, Glyph.gridX(g.path[i * 2 - 2], g.path[i * 2 - 1]), Glyph.gridX(g.path[i * 2], g.path[i * 2 + 1])) * s,
                    -Mth.lerp(f, Glyph.gridY(g.path[i * 2 - 1]), Glyph.gridY(g.path[i * 2 + 1])) * s);
        });
        t.then(1, () -> SelfTest.press(false));
        film("f-trace-c", 22, k -> {});
        t.then(1, () -> SelfTest.run("tick rate 20"));
        t.then(5, () -> LOG.info("SELFTEST ring {}", MC.level.getBlockEntity(stand) instanceof SingingStandBlockEntity e ? e.ring() : null));
    }

    // ------------------------------------------------------------------ the open land

    static void bearing(ServerLevel level, BlockPos p, Current kind, int width, int grade) {
        motor(level, p, Direction.UP, 24);
        level.setBlockAndUpdate(p.above(), AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(p.above(2), Stuff.WELLSPRING.get().defaultBlockState().setValue(dev.gyromancy.block.WellspringBlock.KIND, kind));
        for (Direction d : Direction.Plane.HORIZONTAL)
            for (int i = 1; i <= width; i++)
                level.setBlockAndUpdate(p.above(2).relative(d, i), Stuff.VANES.get(grade).get().defaultBlockState());
    }

    private void wilds() {
        // A field, and the spirits that tend it.
        find(Biomes.FLOWER_FOREST, 0);
        t.then(5, () -> SelfTest.build((level, p) -> {
            BlockPos c = b(0, 0, 7);
            terrace(level, c, 11, false);
            for (int r = -6; r <= 6; r++)
                for (int f = 1; f <= 13; f++) {
                    if (Math.abs(r) <= 1)
                        continue;
                    if (Math.abs(r) == 4)
                        set(level, b(r, 0, f), Blocks.WATER);
                    else {
                        set(level, b(r, 0, f), Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                        set(level, b(r, 1, f), (r > 0 ? Blocks.WHEAT : Blocks.CARROTS).defaultBlockState().setValue(BlockStateProperties.AGE_7, Math.clamp(7 - Math.abs(f - 7) + (r * 3 + f * 5 & 1), 1, 7)));
                    }
                }
            for (int f = 0; f <= 14; f++)
                for (int r = -1; r <= 1; r++)
                    set(level, b(r, 0, f), Blocks.DIRT_PATH);
            set(level, b(0, 0, 7), AllBlocks.BRASS_CASING.getDefaultState());
            lantern(level, b(0, 1, 7), "self area grow", "touch light", "self area gather", "self area allies mend");
            pylon(level, b(0, 1, 13), PylonBlock.Size.BRASS, Current.TIDE);
        }));
        t.then(5, () -> SelfTest.run("time set 12900"));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(2.3, 3.3, 0.2), at(-0.6, 1.1, 8)));
        t.then(90, () -> still("b-farm-1"));
        t.then(25, () -> still("b-farm-2"));
        // Rotation out of a line.
        t.then(5, () -> SelfTest.run("time set 12350"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, true);
            pylon(level, b(-7, 1, 10), PylonBlock.Size.BRASS, Current.EMBER);
            pylon(level, b(7, 1, 12), PylonBlock.Size.BRASS, null, b(-7, 1, 10));
            level.setBlockAndUpdate(b(0, 1, 8), Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            for (int f = 7; f >= 6; f--)
                level.setBlockAndUpdate(b(0, 1, f), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(b(0, 1, 5), AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(b(1, 2, 5), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(b(-1, 2, 5), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            for (int r : new int[] {-3, 3}) {
                set(level, b(r, 1, 7), AllBlocks.ANDESITE_CASING.getDefaultState());
                set(level, b(r, 2, 7), Blocks.LANTERN);
            }
            LOG.info("SELFTEST coupling {}", level.getBlockState(b(0, 1, 8)));
        }));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(2.7, 2.9, 0.8), at(-0.3, 1.5, 7.5)));
        t.then(60, () -> still("b-coupling"));
        // A line made from nothing.
        t.then(5, () -> SelfTest.run("time set 12900"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, true);
            bearing(level, b(0, 1, 8), Current.VOID, 3, 2);
            pylon(level, b(6, 1, 12), PylonBlock.Size.BRASS, null);
        }));
        t.then(20, () -> SelfTest.build((level, p) -> entity(level, b(0, 2, 8), com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity.class).assemble()));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(1.6, 3.4, -0.6), at(0, 5.6, 8)));
        t.then(5, () -> SelfTest.run("item replace entity @p weapon.offhand with gyromancy:current_lens"));
        t.then(130, () -> still("b-wellspring"));
        t.then(2, () -> SelfTest.run("item replace entity @p weapon.offhand with air"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            for (var e : level.getEntitiesOfClass(com.simibubi.create.content.contraptions.AbstractContraptionEntity.class, new net.minecraft.world.phys.AABB(b(0, 2, 8)).inflate(8)))
                e.discard();
        }));
        // The nexus.
        t.then(5, () -> SelfTest.run("time set 13050"));
        t.then(5, () -> SelfTest.run("kill @e[type=!player]"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, true);
            BlockPos core = b(0, 1, 8);
            set(level, core.below(), Blocks.CHISELED_DEEPSLATE);
            level.setBlockAndUpdate(core, Stuff.NEXUS.get(dev.gyromancy.block.NexusBlock.Size.HEARTGLASS).get().defaultBlockState());
            for (int i = 0; i < 6; i++) {
                double a = (i + 0.5) * Math.PI / 3;
                pylon(level, core.offset((int) Math.round(Math.cos(a) * 5.5), 0, (int) Math.round(Math.sin(a) * 5.5)), PylonBlock.Size.STURDY, Current.PURE[i]);
            }
        }));
        t.then(5, () -> look(at(1.2, 3.6, 0.2), at(0, 2.1, 8)));
        t.then(120, () -> still("b-nexus"));
    }

    private void casts() {
        find(Biomes.FLOWER_FOREST, 700);
        // Spells, cast by someone who is not in the picture.
        t.then(5, () -> SelfTest.build((level, p) -> terrace(level, b(0, 0, 7), 11, false)));
        t.then(5, () -> SelfTest.run("time set 12850"));
        spell("c-chain", "touch storm chain chain", p(-7, 1, 2), p(2, 1.8, 10), 9, "husk", p(-1, 1, 7), p(3, 1, 10), p(6, 1, 9), p(4, 1, 6));
        spell("c-dome", "self area longer shield", p(0, 1, 8), p(4, 2, 12), 46, "sheep", p(-1, 1, 8), p(1.4, 1, 7));
        spell("c-zenith", "touch area stronger storm", p(0, 1, 1), p(0, 1, 11), 25);
        spell("c-beam", "touch beam storm", p(-9, 1, 9), p(9, 2.2, 9), 4, "husk", p(3, 1, 9), p(5, 1, 9));
        spell("c-burst", "self area flame push", p(0, 1, 9), p(0, 1.6, 14), 6, "husk", p(-3, 1, 8), p(3, 1, 9), p(0.6, 1, 12));
        // Your own circle.
        t.then(5, () -> hand = true);
        t.then(5, () -> SelfTest.run("kill @e[type=!player]"));
        t.then(5, () -> SelfTest.hold(SelfTest.wand(4, "touch bolt impact self area flame push", "touch area gather break")));
        t.then(5, () -> look(at(0, 2.62, -1), at(0, 2.0, 12)));
        t.then(10, () -> mobs("husk", at(0, 1, 10), at(-2.4, 1, 12), at(2.6, 1, 12)));
        t.then(20, () -> SelfTest.run("tick rate 6"));
        t.then(3, () -> MC.options.keyUse.setDown(true));
        film("f-cast", 40, k -> {
            if (k < 14)
                SelfTest.circle(k * 0.085, (k + 1) * 0.085);
            if (k == 17)
                MC.options.keyUse.setDown(false);
        });
        t.then(1, () -> SelfTest.run("tick rate 20"));
    }

    /** The rest: a wheel over its field, rotation from a line, the nexus, and a circle drawn by hand. */
    private void more() {
        find(Biomes.FLOWER_FOREST, 0);
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, false);
            for (int r = -5; r <= 5; r++)
                for (int f = 3; f <= 12; f++) {
                    boolean water = Math.abs(r) == 3 && (f == 5 || f == 10);
                    set(level, b(r, 0, f), water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                    if (!water && !(r == 0 && f >= 8 && f <= 10))
                        set(level, b(r, 1, f), Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 1 + Math.floorMod(r * 5 + f * 3, 3)));
                }
            for (int y = 1; y <= 4; y++)
                set(level, b(0, y, 10), AllBlocks.METAL_GIRDER.getDefaultState());
            motor(level, b(0, 4, 9), Direction.EAST, -16);
            set(level, b(0, 1, 9), AllBlocks.METAL_GIRDER.getDefaultState());
            set(level, b(0, 0, 8), AllBlocks.ANDESITE_CASING.getDefaultState());
            wheel(level, b(0, 4, 8), SpellHubBlock.Size.BRASS, Direction.Axis.X, Direction.DOWN, 2, "self area area longer crops grow");
            for (int k = -1; k <= 1; k += 2) {
                set(level, b(k * 6, 1, 4), Blocks.OAK_FENCE);
                set(level, b(k * 6, 2, 4), Blocks.LANTERN);
                set(level, b(k * 6, 1, 11), Blocks.OAK_FENCE);
                set(level, b(k * 6, 2, 11), Blocks.LANTERN);
            }
        }));
        t.then(5, () -> SelfTest.run("time set 12750"));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(1.9, 4.2, 0.6), at(-0.1, 2.5, 8)));
        t.then(50, () -> still("d-field-0"));
        t.then(5, () -> SelfTest.run("tick rate 8"));
        film("f-field", 76, k -> {});
        t.then(1, () -> SelfTest.run("tick rate 20"));
        t.then(5, () -> SelfTest.run("time set 12350"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, true);
            pylon(level, b(-6, 1, 9), PylonBlock.Size.BRASS, Current.EMBER);
            pylon(level, b(6, 1, 10), PylonBlock.Size.BRASS, null, b(-6, 1, 9));
            level.setBlockAndUpdate(b(0, 1, 8), Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            level.setBlockAndUpdate(b(1, 1, 8), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(b(2, 1, 8), AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(b(-1, 1, 8), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(b(-2, 1, 8), AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            for (int r : new int[] {-4, 4}) {
                set(level, b(r, 1, 6), AllBlocks.ANDESITE_CASING.getDefaultState());
                set(level, b(r, 2, 6), Blocks.LANTERN);
            }
            LOG.info("SELFTEST coupling {}", level.getBlockState(b(0, 1, 8)));
        }));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(1.6, 2.9, 2.6), at(0, 1.5, 8)));
        t.then(60, () -> still("d-coupling"));
        t.then(5, () -> SelfTest.run("time set 13000"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 7), 11, true);
            BlockPos core = b(0, 1, 8);
            set(level, core.below(), Blocks.CHISELED_DEEPSLATE);
            level.setBlockAndUpdate(core, Stuff.NEXUS.get(dev.gyromancy.block.NexusBlock.Size.HEARTGLASS).get().defaultBlockState());
            for (int i = 0; i < 6; i++) {
                double a = (i + 0.5) * Math.PI / 3;
                pylon(level, core.offset((int) Math.round(Math.cos(a) * 4.5), 0, (int) Math.round(Math.sin(a) * 4.5)), PylonBlock.Size.STURDY, Current.PURE[i]);
            }
        }));
        t.then(5, () -> look(at(0.9, 3.4, 1.2), at(0, 2, 8)));
        t.then(120, () -> still("d-nexus"));
        // Your own circle, with everything a player sees.
        t.then(5, () -> SelfTest.build((level, p) -> terrace(level, b(0, 0, 7), 11, false)));
        t.then(5, () -> SelfTest.run("time set 12850", "effect clear @p", "kill @e[type=!player]"));
        t.then(5, () -> SelfTest.hold(SelfTest.wand(4, "touch bolt impact self area flame push", "touch area gather break")));
        t.then(5, () -> look(at(0, 2.62, 0), at(0, 2.2, 9)));
        t.then(10, () -> mobs("husk", at(0, 1, 9), at(-2.2, 1, 10), at(2.4, 1, 10)));
        t.then(150, () -> SelfTest.run("tick rate 6"));
        t.then(6, () -> MC.options.keyUse.setDown(true));
        for (int i = 0; i < 46; i++) {
            int k = i;
            t.then(1, () -> {
                if (k >= 3 && k < 17)
                    SelfTest.circle((k - 3) * 0.08, (k - 2) * 0.08);
                if (k == 19)
                    MC.options.keyUse.setDown(false);
                SelfTest.picture("f-hand-" + String.format("%03d", k));
            });
        }
        t.then(1, () -> SelfTest.run("tick rate 20"));
        t.then(20, () -> {});
    }

    private static void mobs(String kind, Vec3... where) {
        for (Vec3 v : where)
            SelfTest.run(String.format(java.util.Locale.ROOT, "summon minecraft:%s %.2f %.2f %.2f {NoAI:1b,Rotation:[%df,0f]}", kind, v.x, v.y, v.z, -90 + (int) (v.z * 7 % 40)));
    }

    private record P(double right, double up, double away) {}

    private static P p(double right, double up, double away) {
        return new P(right, up, away);
    }

    private Vec3 at(P p) {
        return at(p.right, p.up, p.away);
    }

    private void spell(String name, String ring, P start, P end, int after, Object... mobs) {
        t.then(20, () -> SelfTest.run("kill @e[type=!player]"));
        t.then(3, () -> look(at(1, 3.2, -2.5), at(0, 1.8, 9)));
        t.then(5, () -> {
            if (mobs.length > 0)
                mobs((String) mobs[0], java.util.Arrays.stream(mobs).skip(1).map(m -> at((P) m)).toArray(Vec3[]::new));
        });
        t.then(20, () -> SelfTest.server().execute(() -> {
            var level = SelfTest.me().serverLevel();
            Vec3 from = at(start), to = at(end);
            var caster = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "gyromancer"));
            caster.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            caster.moveTo(from.x, from.y, from.z, 0, 0);
            caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, to);
            caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, SelfTest.wand(5, ring, ""));
            LOG.info("SELFTEST {} {}", ring, dev.gyromancy.spell.CastHandler.cast(caster, true));
        }));
        t.then(after, () -> still(name));
    }

    // ------------------------------------------------------------------ the sky, and old places

    private void heights() {
        t.then(10, () -> SelfTest.run("gamerule doFireTick false", "gamerule mobGriefing false", "gamerule doMobLoot false", "weather clear", "time set 12650"));
        t.then(10, () -> SelfTest.build((level, p) -> {
            o = Ruins.confluence(level, p);
            // From the south-east, towards the sunset.
            Vec3 from = new Vec3(o.getX() + 44, o.getY() + 13, o.getZ() + 16);
            SelfTest.me().teleportTo(level, from.x, from.y, from.z, 110, 14);
        }));
        t.then(3, () -> SelfTest.fly());
        t.then(280, () -> look(new Vec3(o.getX() + 37, o.getY() + 11, o.getZ() + 9), new Vec3(o.getX() + 2, o.getY() + 0.5, o.getZ())));
        t.then(60, () -> still("s-confluence-1"));
        t.then(5, () -> look(new Vec3(o.getX() + 40, o.getY() - 9, o.getZ() + 26), new Vec3(o.getX() + 2, o.getY() + 1, o.getZ())));
        t.then(60, () -> still("s-confluence-2"));
        // The Keeper on its seat.
        t.then(5, () -> SelfTest.run("time set 13200"));
        t.then(5, () -> look(new Vec3(o.getX() + 9.5, o.getY() + 5.2, o.getZ() + 2.6), new Vec3(o.getX() + 0.5, o.getY() + 6.9, o.getZ() + 0.5)));
        t.then(20, () -> SelfTest.server().execute(() -> {
            ServerLevel level = SelfTest.me().serverLevel();
            var keeper = Stuff.KEEPER.get().create(level);
            keeper.moveTo(o.getX() + 0.5, o.getY() + 8, o.getZ() + 0.5, -90, 0);
            keeper.settle(o.above(8));
            level.addFreshEntity(keeper);
        }));
        t.then(60, () -> still("s-keeper-0"));
        t.then(5, () -> SelfTest.run("gamemode survival @p", "effect give @p minecraft:resistance infinite 4 true", "effect give @p minecraft:levitation infinite 0 true"));
        t.then(2, () -> SelfTest.run("gamemode adventure @p", "tick rate 6"));
        film("f-keeper", 90, k -> {});
        t.then(1, () -> SelfTest.run("tick rate 20", "gamemode creative @p", "effect clear @p"));
        t.then(2, () -> SelfTest.fly());
        t.then(2, () -> look(new Vec3(o.getX() + 8.5, o.getY() + 4.4, o.getZ() - 3.6), new Vec3(o.getX() + 0.5, o.getY() + 7, o.getZ() + 0.5)));
        t.then(5, () -> SelfTest.run("damage @e[type=gyromancy:keeper,limit=1] 40 minecraft:magic"));
        for (int i = 0; i < 4; i++)
            t.then(12, () -> SelfTest.run("damage @e[type=gyromancy:keeper,limit=1] 40 minecraft:magic"));
        t.then(20, () -> still("s-keeper-1"));
        for (int i = 0; i < 9; i++)
            t.then(12, () -> SelfTest.run("damage @e[type=gyromancy:keeper,limit=1] 40 minecraft:magic"));
        t.then(30, () -> still("s-keeper-2"));
        t.then(5, () -> SelfTest.run("kill @e[type=!player]"));
        // Old places, and what lives near them.
        find(Biomes.MEADOW, 0);
        t.then(5, () -> SelfTest.build((level, p) -> Ruins.show(level, o.offset(0, -30, 0), "OBSERVATORY")));
        t.then(5, () -> look(new Vec3(o.getX() + 0.5, o.getY() - 26.9, o.getZ() - 3.9), new Vec3(o.getX() + 0.5, o.getY() - 28.2, o.getZ() + 2)));
        t.then(60, () -> still("s-observatory"));
        t.then(5, () -> SelfTest.run("time set 12500"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 8), 9, false);
            Ruins.show(level, b(0, 1, 8), "STONE");
        }));
        t.then(10, Showcase::drops);
        t.then(5, () -> look(at(2.4, 2.4, 2.8), at(-0.2, 2.1, 8)));
        t.then(60, () -> still("s-stones"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 8), 9, false);
            for (int i = 0; i < 26; i++) {
                double a = i * 2.4, r = 3.6 + i * 0.2;
                BlockPos q = b((int) Math.round(Math.cos(a) * r), 0, 8 + (int) Math.round(Math.sin(a) * r));
                set(level, q, i % 3 == 0 ? Blocks.CALCITE : i % 3 == 1 ? Blocks.AMETHYST_BLOCK : Blocks.SMOOTH_BASALT);
                if (i % 3 == 1)
                    set(level, q.above(), Blocks.AMETHYST_CLUSTER);
            }
        }));
        t.then(5, () -> SelfTest.run("time set 11600"));
        t.then(5, Showcase::drops);
        t.then(5, () -> look(at(0.3, 2.3, 2.3), at(0.2, 1.7, 7)));
        t.then(5, () -> SelfTest.run(String.format(java.util.Locale.ROOT, "summon gyromancy:crystal_grazer %.2f %.2f %.2f {NoAI:1b,Rotation:[-60f,0f]}", at(-1.5, 1, 6.2).x, at(0, 1, 6).y, at(-1.5, 1, 6.2).z),
                String.format(java.util.Locale.ROOT, "summon gyromancy:crystal_grazer %.2f %.2f %.2f {NoAI:1b,Rotation:[-130f,0f]}", at(1.9, 1, 7.4).x, at(0, 1, 8).y, at(1.9, 1, 7.4).z)));
        t.then(40, () -> still("s-grazer"));
        t.then(5, () -> SelfTest.run("kill @e[type=!player]", "time set 13300"));
        t.then(5, () -> SelfTest.build((level, p) -> {
            terrace(level, b(0, 0, 8), 9, false);
            for (int x = -7; x <= 7; x++)
                for (int z = 2; z <= 14; z++)
                    if ((x * 31 + z * 17 & 7) < 5 && x * x + (z - 8) * (z - 8) < 44)
                        set(level, b(x, 0, z), Stuff.SCORCHED_GROUND.get());
            pylon(level, b(4, 1, 11), PylonBlock.Size.PORTAL, Current.EMBER);
        }));
        t.then(5, () -> look(at(0.4, 2.5, 2.2), at(0.6, 1.9, 8)));
        t.then(5, () -> SelfTest.run(String.format(java.util.Locale.ROOT, "summon gyromancy:hollow %.2f %.2f %.2f {NoAI:1b,Rotation:[-80f,0f]}", at(-0.8, 1, 6).x, at(0, 1, 6).y, at(-0.8, 1, 6).z),
                String.format(java.util.Locale.ROOT, "summon gyromancy:hollow %.2f %.2f %.2f {NoAI:1b,Rotation:[-120f,0f]}", at(2, 1, 9).x, at(0, 1, 9).y, at(2, 1, 9).z)));
        t.then(20, Showcase::drops);
        t.then(20, () -> still("s-hollow"));
        t.then(20, () -> {});
    }

    // ------------------------------------------------------------------ icons

    void icons() {
        String[] others = {"create:andesite_alloy", "create:andesite_casing", "create:brass_casing", "create:cogwheel", "create:electron_tube", "create:fluid_tank", "create:precision_mechanism", "create:shaft",
                "create:sturdy_sheet", "create:golden_sheet", "create:iron_sheet", "create:brass_sheet", "create:copper_sheet", "create:mechanical_mixer", "create:spout", "create:millstone", "create:deployer", "create:encased_fan",
                "create:mechanical_press", "create:mechanical_bearing", "create:hand_crank", "create:wrench", "create:basin", "create:crushing_wheel", "minecraft:amethyst_block", "minecraft:amethyst_shard", "minecraft:book", "minecraft:calcite",
                "minecraft:crying_obsidian", "minecraft:ender_pearl", "minecraft:glass_pane", "minecraft:iron_ingot", "minecraft:lantern", "minecraft:lapis_lazuli", "minecraft:smooth_stone", "minecraft:smooth_stone_slab", "minecraft:stick",
                "minecraft:water_bucket", "minecraft:budding_amethyst", "minecraft:amethyst_cluster", "minecraft:smithing_table", "minecraft:iron_chestplate"};
        t.then(20, () -> {
            for (var item : BuiltInRegistries.ITEM)
                if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Gyromancy.ID))
                    icon(BuiltInRegistries.ITEM.getKey(item).getPath(), new ItemStack(item));
            for (String id : others)
                icon(id.replace(':', '.'), new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))));
            for (int i = 0; i < 6; i++)
                icon("wand_" + (i + 1), WandItem.assemble(new WandParts(Handle.values()[i], Jewel.values()[i], new Gear[] {Gear.PLAIN, Gear.PLAIN, Gear.STEADY, Gear.TWIN, Gear.TURNING, Gear.TWIN}[i])));
            for (Glyph g : Glyph.awake())
                icon("rune_" + g.name().toLowerCase(java.util.Locale.ROOT), RuneItem.of(g));
        });
        String[] who = {"crystal_grazer", "hollow", "glyph_sentinel", "keeper"};
        float[] scale = {5.4F, 5.6F, 4.7F, 2.1F};
        for (int i = 0; i < who.length; i++) {
            int k = i;
            t.then(5, () -> {
                if (BuiltInRegistries.ENTITY_TYPE.get(Gyromancy.id(who[k])).create(MC.level) instanceof LivingEntity e) {
                    e.tickCount = 40;
                    for (int ground : new int[] {0, 1})
                        paint("e_" + who[k] + (ground == 0 ? "_black" : "_white"), 1024, 0, ground, g -> InventoryScreen.renderEntityInInventory(g, 8, 8, scale[k], new Vector3f(0, e.getBbHeight() / 2, 0),
                                new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.2F).rotateY((float) Math.PI - 0.5F), null, e));
                }
            });
        }
        t.then(40, () -> {});
    }

    private static void icon(String name, ItemStack stack) {
        paint("i_" + name, 256, 2, -1, g -> g.renderItem(stack, 0, 0));
    }

    /** Paints on a square of 16 by 16 units, with some room around it. Ground: -1 for none, 0 for black, 1 for white. */
    private static void paint(String name, int size, float room, int ground, Consumer<GuiGraphics> how) {
        RenderTarget target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
        target.setClearColor(Math.max(0, ground), Math.max(0, ground), Math.max(0, ground), ground < 0 ? 0 : 1);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-room, 16 + room, 16 + room, -room, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.translation(0, 0, -11000);
        RenderSystem.applyModelViewMatrix();
        GuiGraphics g = new GuiGraphics(MC, MC.renderBuffers().bufferSource());
        try {
            how.accept(g);
            g.flush();
        } catch (RuntimeException e) {
            LOG.error("SELFTEST icon {}", name, e);
        }
        try (NativeImage image = new NativeImage(size, size, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, ground >= 0);
            image.flipY();
            File file = new File(MC.gameDirectory, "screenshots/" + name + ".png");
            file.getParentFile().mkdirs();
            image.writeToFile(file);
        } catch (IOException e) {
            LOG.error("SELFTEST icon {}", name, e);
        }
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        target.destroyBuffers();
        MC.getMainRenderTarget().bindWrite(true);
    }
}
