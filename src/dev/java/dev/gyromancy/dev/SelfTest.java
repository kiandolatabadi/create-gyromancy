package dev.gyromancy.dev;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.client.CastInput;
import dev.gyromancy.client.gui.GrimoireScreen;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Currents;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.slf4j.Logger;

/**
 * Starts the real game, plays a scene, takes pictures, and quits.
 * Only active with ./gradlew runSelfTest -Pscene=..., and never part of the jar.
 */
@Mod(value = Gyromancy.ID, dist = Dist.CLIENT)
public final class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();

    private record Step(int pause, Runnable run) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private boolean asked, started, hidden, second;
    private int wait;
    private final String scene = System.getProperty("gyromancy.selftest", "");

    public SelfTest() {
        if ((List.of("map", "look", "photos", "pack").contains(scene)) && MC != null && MC.getWindow() != null)
            MC.execute(() -> org.lwjgl.glfw.GLFW.glfwHideWindow(MC.getWindow().getWindow()));
        if (!scene.isEmpty())
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private void tick() {
        // Building the map is nothing to look at: no window, no sound.
        if ((List.of("map", "look", "photos", "pack").contains(scene)) && !hidden) {
            hidden = true;
            org.lwjgl.glfw.GLFW.glfwHideWindow(MC.getWindow().getWindow());
            MC.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            MC.options.pauseOnLostFocus = false;
            MC.options.enableVsync().set(false);
        }
        if (!asked && MC.screen instanceof TitleScreen && MC.getOverlay() == null) {
            asked = true;
            if (List.of("look", "photos").contains(scene) || scene.equals("pack") && !second) {
                MC.createWorldOpenFlows().openWorld("Gyromancy - Presentation", () -> LOG.error("SELFTEST the world didn't open"));
                return;
            }
            String name = scene.equals("map") ? "Gyromancy - Presentation" : "selftest-" + System.currentTimeMillis();
            boolean flat = !List.of("geode", "sky", "workshop", "wilds", "casts", "more", "heights", "round", "map", "pack", "legends").contains(scene);
            MC.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(),
                    WorldDataConfiguration.DEFAULT), new WorldOptions(5, true, false), access -> access.registryOrThrow(Registries.WORLD_PRESET)
                    .getHolderOrThrow(flat ? WorldPresets.FLAT : WorldPresets.NORMAL).value().createWorldDimensions(), MC.screen);
        }
        // Other mods may greet the player with a screen of their own.
        if (scene.equals("pack") && !started && MC.player != null && MC.screen != null && MC.player.tickCount > 60) {
            LOG.info("SELFTEST screen {}", MC.screen.getClass().getName());
            MC.setScreen(null);
        }
        if (MC.player == null || MC.getSingleplayerServer() == null || !started && MC.screen != null)
            return;
        if (!started) {
            started = true;
            if (scene.equals("pack")) {
                if (second)
                    new PackTest(this).travel();
                else
                    new PackTest(this).map();
                then(10, second ? MC::stop : () -> {
                    second = true;
                    asked = started = false;
                    MC.level.disconnect();
                    MC.disconnect(new TitleScreen());
                });
                return;
            }
            if (List.of("look", "photos").contains(scene)) {
                if (scene.equals("look"))
                    look();
                else
                    new Photos(this).take();
                then(10, MC::stop);
                return;
            }
            then(10, () -> run("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
                    "weather clear", "time set 5000", "kill @e[type=!player]"));
            switch (scene) {
                case "wands" -> wands();
                case "book" -> book();
                case "journal" -> journal();
                case "legends" -> legends();
                case "round" -> round();
                case "map" -> new ShowMap(this).build();
                case "geode" -> geode();
                case "new" -> fresh();
                case "ponder" -> ponder();
                case "sky" -> sky();
                case "ruins" -> ruins();
                case "jei" -> jei();
                case "icons", "workshop", "wilds", "casts", "more", "heights" -> new Showcase(this).play(scene);
                default -> spells(scene.equals("night"));
            }
            then(10, MC::stop);
        }
        if (--wait > 0 || steps.isEmpty())
            return;
        Step s = steps.poll();
        s.run.run();
        wait = steps.isEmpty() ? 0 : steps.peek().pause;
    }

    /** Opens the map that was built before, and looks at a few places in it. */
    private void look() {
        then(20, () -> {
            MC.options.renderDistance().set(10);
            MC.options.hideGui = true;
            run("item replace entity @p weapon.offhand with gyromancy:current_lens");
        });
        BlockPos o = new BlockPos(204, 70, -908), bud = o.offset(30, 1, 0);
        then(5, () -> run("execute in minecraft:overworld run tp @p 196.5 72 -908"));
        then(60, () -> {});
        then(5, () -> server().execute(() -> {
            var level = server().overworld();
            ShowMap.blooms(level, o);
            level.setBlockAndUpdate(bud, dev.gyromancy.Stuff.COPPER_COUPLING.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.WEST));
            if (level.getBlockEntity(o.offset(-54, 2, 4)) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign)
                sign.updateText(t -> t.setMessage(1, net.minecraft.network.chat.Component.literal("La barre")).setMessage(2, net.minecraft.network.chat.Component.literal("enchantée")), true);
            else
                LOG.error("SELFTEST no sign");
        }));
        String[][] places = {{"bloom", "194.5 71.4 -915.6 180 22", "90"}, {"tide", "196.2 71.1 -917.2 131 16", "20"}, {"west", "191.6 71.6 -919.4 48 28", "20"}, {"mixer", "196.7 71 -917.6 178 6", "20"}, {"all", "192.5 74 -911.5 180 20", "40"}, {"bud", "236.6 71.2 -906.6 128 24", "40"}};
        for (String[] p : places) {
            then(5, () -> run("tp @p " + p[1]));
            then(Integer.parseInt(p[2]), () -> {});
            when(() -> MC.levelRenderer.hasRenderedAllSections());
            then(20, () -> picture("l-" + p[0]));
        }
        then(2, () -> server().execute(() -> server().overworld().removeBlock(bud, false)));
        then(2, () -> {
            run("kill @e[type=item]", "item replace entity @p weapon.offhand with air", "item replace entity @p hotbar.0 with gyromancy:andesite_coupling", "item replace entity @p hotbar.1 with gyromancy:copper_coupling", "item replace entity @p hotbar.2 with gyromancy:seeder", "item replace entity @p hotbar.3 with gyromancy:helm_reader");
            MC.options.hideGui = false;
        });
        then(30, () -> picture("l-items"));
        scenes("andesite_coupling:330");
        then(5, () -> MC.setScreen(net.createmod.ponder.foundation.ui.PonderUI.of(new ItemStack(dev.gyromancy.Stuff.COPPER_COUPLING.get()))));
        then(420, () -> picture("p-copper"));
        then(3, () -> MC.setScreen(null));
    }

    /** Goes on only when something is true, however long the server takes. */
    void when(java.util.function.BooleanSupplier ready) {
        then(1, new Runnable() {
            @Override
            public void run() {
                if (!ready.getAsBoolean())
                    steps.addFirst(new Step(5, this));
            }
        });
    }

    void then(int ticks, Runnable run) {
        steps.add(new Step(ticks, run));
    }

    static MinecraftServer server() {
        return MC.getSingleplayerServer();
    }

    static void run(String... commands) {
        server().execute(() -> {
            for (String c : commands)
                server().getCommands().performPrefixedCommand(server().createCommandSourceStack().withPosition(server().getPlayerList().getPlayers().get(0).position())
                        .withLevel(server().getPlayerList().getPlayers().get(0).serverLevel()).withEntity(server().getPlayerList().getPlayers().get(0)), c);
        });
    }

    static void picture(String name) {
        Screenshot.grab(MC.gameDirectory, name + ".png", MC.getMainRenderTarget(), message -> {});
    }

    static List<Glyph> glyphs(String ring) {
        return Arrays.stream(ring.toUpperCase(Locale.ROOT).split(" ")).map(Glyph::valueOf).toList();
    }

    static ItemStack wand(int age, String sunwise, String widdershins) {
        ItemStack wand = WandItem.assemble(new WandParts(Handle.values()[age], Jewel.values()[age], Gear.values()[Math.min(3, Math.max(0, age - 1))]));
        Rings rings = Rings.EMPTY;
        if (!sunwise.isEmpty())
            rings = rings.with(true, glyphs(sunwise));
        if (!widdershins.isEmpty())
            rings = rings.with(false, glyphs(widdershins));
        wand.set(Gyromancy.RINGS.get(), rings);
        return wand;
    }

    static void hold(ItemStack stack) {
        server().execute(() -> server().getPlayerList().getPlayers().get(0).setItemInHand(InteractionHand.MAIN_HAND, stack));
    }

    /** Someone invisible casts, seven blocks in front of the camera, facing it or sideways. */
    static void cast(boolean sunwise, String ring, double dx, double dz, Vec3 look) {
        server().execute(() -> {
            ServerPlayer me = server().getPlayerList().getPlayers().get(0);
            ServerPlayer caster = FakePlayerFactory.get(me.serverLevel(), new GameProfile(UUID.randomUUID(), "gyromancer"));
            caster.setGameMode(GameType.CREATIVE);
            caster.moveTo(me.getX() + dx, me.getY(), me.getZ() + dz, 0, 0);
            caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, me.position().add(look));
            ItemStack wand = wand(5, sunwise ? ring : "", sunwise ? "" : ring);
            caster.setItemInHand(InteractionHand.MAIN_HAND, wand);
            boolean ok = CastHandler.cast(caster, sunwise);
            LOG.info("SELFTEST cast {} {}", ring, ok);
        });
    }

    private void shot(String name, boolean sunwise, String ring, double dx, double dz, Vec3 look, int after, String... before) {
        then(30, () -> run("kill @e[type=!player]"));
        then(3, () -> run(before));
        then(8, () -> cast(sunwise, ring, dx, dz, look));
        then(after, () -> picture(name));
    }

    private void spells(boolean night) {
        String p = night ? "n-" : "d-";
        then(20, () -> run("execute as @a at @s run tp @s ~ ~ ~ 0 8", "gamerule doFireTick false", "gamerule mobGriefing false", "time set " + (night ? 14500 : 5000)));
        then(5, () -> hold(wand(2, "touch bolt flame", "self area frost")));
        String husks = "execute at @p run summon husk ~ ~ ~9 {NoAI:1b,Rotation:[180f,0f]}";
        // First person: the circle, then the shot.
        then(30, () -> run(husks));
        then(10, () -> MC.options.keyUse.setDown(true));
        then(8, () -> circle(0, 0.72));
        then(1, () -> picture(p + "01-circle"));
        then(1, () -> circle(0.72, 1.12));
        then(3, () -> picture(p + "02-cast"));
        then(3, () -> picture(p + "03-bolt"));
        then(4, () -> MC.options.keyUse.setDown(false));
        Vec3 right = new Vec3(8, 1, 8);
        shot(p + "04-beam", true, "touch beam storm", -5, 7, new Vec3(12, 1.4, 9), 4);
        shot(p + "05-burst", true, "self area flame", 0, 9, right, 6, "execute at @p run summon sheep ~ ~ ~9 {NoAI:1b}");
        shot(p + "06-area", true, "touch area area grow", 0, 9, new Vec3(0, 0, 9.2), 11);
        shot(p + "07-aura", true, "self longer mend hasten", 0, 9, right, 50, "execute at @p run summon armor_stand ~ ~ ~9");
        shot(p + "08-dome", true, "self area longer shield", 0, 11, right, 50, "execute at @p run summon armor_stand ~ ~ ~11");
        shot(p + "09-wall", false, "touch area faster longer frost", 0, 5, new Vec3(0, 0, 10), 40);
        shot(p + "10-rain", true, "touch area longer grow", 0, 6, new Vec3(0, 0, 13), 50);
        shot(p + "11-orbit", false, "self orbit harm", 0, 7, right, 40, "execute at @p run summon armor_stand ~ ~ ~7");
        shot(p + "12-zenith", true, "touch area stronger storm", 0, 5, new Vec3(0, 0, 14), 16);
        shot(p + "13-pillar", true, "touch area stronger storm", 0, 5, new Vec3(0, 0, 14), 25);
        shot(p + "14-blink", true, "touch blink", 0, 7, new Vec3(2, 0, 9), 4);
        shot(p + "15-singularity", false, "touch storm implode", 0, 4, new Vec3(0, 1, 12), 24, "execute at @p run summon sheep ~2 ~ ~11", "execute at @p run summon sheep ~-2 ~ ~12");
        shot(p + "16-chain", true, "touch storm chain chain", 0, 3, new Vec3(0, 1, 9), 9, husks, "execute at @p run summon husk ~3 ~ ~11 {NoAI:1b}",
                "execute at @p run summon husk ~-3 ~ ~11 {NoAI:1b}", "execute at @p run summon husk ~5 ~ ~9 {NoAI:1b}");
        shot(p + "17-fail", true, "touch bolt flame grow", 0, 4, new Vec3(0, 1.7, 0), 9);
        shot(p + "18-ward", true, "touch area shield", 0, 4, new Vec3(0, 0, 8), 12);
    }

    static void circle(double from, double to) {
        for (double t = from; t < to; t += 0.02)
            CastInput.feed(-Math.sin(t * Math.PI * 2) * 12, Math.cos(t * Math.PI * 2) * 12);
    }

    private void wands() {
        then(20, () -> run("execute as @a at @s run tp @s ~ ~ ~ 0 20"));
        for (int age = 0; age < 6; age++) {
            int a = age;
            then(4, () -> hold(wand(a, new String[] {"touch bolt flame", "touch bolt frost", "touch bolt light", "touch beam storm", "self orbit shield", "touch bolt blink"}[a], "")));
            then(16, () -> picture("w-" + (a + 1)));
        }
        then(5, () -> server().execute(() -> {
            ServerPlayer me = server().getPlayerList().getPlayers().get(0);
            for (int i = 0; i < 6; i++) {
                me.getInventory().setItem(i, wand(i, "touch bolt flame", ""));
                me.getInventory().setItem(9 + i, new ItemStack(Gyromancy.HANDLES.get(Handle.values()[i]).get()));
                me.getInventory().setItem(18 + i, new ItemStack(Gyromancy.JEWELS.get(Jewel.values()[i]).get()));
                if (i < 4)
                    me.getInventory().setItem(27 + i, new ItemStack(Gyromancy.GEARS.get(Gear.values()[i]).get()));
            }
            me.getInventory().setItem(6, new ItemStack(Gyromancy.GRIMOIRE.get()));
            me.getInventory().setItem(7, new ItemStack(Gyromancy.SINGING_STAND.get()));
            me.getInventory().selected = 2;
            ServerLevel level = me.serverLevel();
            for (int i = 0; i < 2; i++) {
                BlockPos at = me.blockPosition().offset(i * 2 - 1, 1, 3);
                level.setBlockAndUpdate(at.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.UP));
                level.setBlockAndUpdate(at, Gyromancy.SINGING_STAND.get().defaultBlockState());
                if (level.getBlockEntity(at) instanceof SingingStandBlockEntity stand) {
                    stand.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.values()[1 + i * 2]).get());
                    stand.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.values()[1 + i * 2]).get());
                    stand.gear = new ItemStack(Gyromancy.GEARS.get(Gear.values()[i * 2]).get());
                    stand.tight = i == 0 ? 0.1F : 0.6F;
                    stand.notifyUpdate();
                }
            }
        }));
        then(14, () -> picture("w-stand"));
        then(3, () -> MC.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(MC.player, MC.player.connection.enabledFeatures(), false)));
        then(2, () -> run("gamemode survival @p"));
        then(4, () -> MC.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(MC.player)));
        then(12, () -> picture("w-inventory"));
        then(3, () -> MC.setScreen(null));
        then(3, () -> MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        then(12, () -> picture("w-player"));
    }

    /** Goes to the closest place where something runs, and looks along it. */
    private void visit(String what, double up, float pitch, String picture, int after) {
        then(10, () -> server().execute(() -> {
            ServerPlayer me = me();
            Current kind = Current.valueOf(what.toUpperCase(Locale.ROOT));
            for (int tries = 0; tries < 1; tries++) {
                var flows = dev.gyromancy.world.Flows.near(me.serverLevel(), me.blockPosition(), 60);
                LOG.info("SELFTEST {} near {}: {}", what, me.blockPosition(), flows.stream().map(f -> f.braid() + " " + Math.round(Math.sqrt(f.point().distanceToSqr(me.position())))).toList());
            }
        }));
        then(5, () -> server().execute(() -> {
            ServerPlayer me = me();
            for (var f : dev.gyromancy.world.Flows.near(me.serverLevel(), me.blockPosition(), 90))
                if (f.has(Current.valueOf(what.toUpperCase(Locale.ROOT)))) {
                    Vec3 back = f.along().scale(-9), side = new Vec3(-f.along().z, 0, f.along().x).scale(5), at = f.point().add(back).add(side).add(0, up, 0);
                    float yaw = (float) Math.toDegrees(Math.atan2(-(f.along().x - side.x * 0.06), f.along().z - side.z * 0.06));
                    me.teleportTo(me.serverLevel(), at.x, at.y, at.z, yaw, pitch);
                    return;
                }
        }));
        then(3, SelfTest::fly);
        then(after, () -> picture(picture));
    }

    /** Everything that is new in 0.9: the lens, braids, a nexus, forms and charms, a mistake, and the grimoire. */
    private void round() {
        then(20, () -> run("gamemode creative @p", "effect give @p night_vision 1 0 true"));
        then(5, SelfTest::fly);
        then(5, () -> MC.options.renderDistance().set(12));
        then(3, () -> MC.options.hideGui = true);
        then(5, () -> server().execute(() -> {
            var found = me().serverLevel().findClosestBiome3d(h -> h.unwrapKey().get().location().getPath().equals("plains"), me().blockPosition(), 6400, 32, 64);
            if (found != null)
                me().teleportTo(me().serverLevel(), found.getFirst().getX() + 24, 130, found.getFirst().getZ() + 24, 40, 20);
        }));
        then(3, SelfTest::fly);
        then(200, () -> server().execute(() -> {
            BlockPos p = me().blockPosition();
            me().teleportTo(me().serverLevel(), p.getX(), me().serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) + 5, p.getZ(), 40, 12);
        }));
        visit("wind", 3.5, 14, "r-01-without-lens", 50);
        then(5, () -> hold(new ItemStack(Stuff.CURRENT_LENS.get())));
        then(60, () -> picture("r-02-with-lens"));
        then(3, () -> MC.options.hideGui = false);
        then(3, () -> press(true));
        then(30, () -> picture("r-03-through-lens"));
        then(3, () -> press(false));
        then(3, () -> hold(ItemStack.EMPTY));
        then(3, () -> MC.options.hideGui = true);
        // A stage in the sky.
        then(3, () -> run("tp @p ~ 150 ~ 0 12", "fill ~-14 148 ~2 ~14 148 ~26 minecraft:deepslate_tiles"));
        then(3, SelfTest::fly);
        then(5, () -> build((level, p) -> {
            var pylons = Stuff.PYLONS;
            java.util.function.BiFunction<int[], dev.gyromancy.block.PylonBlock.Size, dev.gyromancy.block.PylonBlockEntity> put = (at, size) -> {
                BlockPos b = new BlockPos(p.getX() + at[0], 149, p.getZ() + at[1]);
                level.setBlockAndUpdate(b, pylons.get(size).get().defaultBlockState());
                return (dev.gyromancy.block.PylonBlockEntity) level.getBlockEntity(b);
            };
            var sturdy = dev.gyromancy.block.PylonBlock.Size.STURDY;
            var a = put.apply(new int[] {-9, 18}, sturdy);
            var b = put.apply(new int[] {-3, 20}, sturdy);
            var c = put.apply(new int[] {-6, 12}, sturdy);
            var d = put.apply(new int[] {3, 14}, sturdy);
            a.hold(Current.TIDE);
            b.hold(Current.EMBER);
            for (var from : List.of(a, b))
                c.link(server(), net.minecraft.core.GlobalPos.of(level.dimension(), from.getBlockPos()));
            d.link(server(), net.minecraft.core.GlobalPos.of(level.dimension(), c.getBlockPos()));
            int i = 0;
            for (var size : dev.gyromancy.block.NexusBlock.Size.values())
                level.setBlockAndUpdate(new BlockPos(p.getX() + 6 + 3 * i++, 149, p.getZ() + 9), Stuff.NEXUS.get(size).get().defaultBlockState());
        }));
        then(60, () -> picture("r-04-braid"));
        then(5, () -> run("tp @p ~-1.5 151.2 ~9.5 -62 14"));
        then(40, () -> picture("r-04-close"));
        then(5, () -> run("tp @p ~1.5 151 ~-9.5 0 12"));
        then(5, () -> run("tp @p ~7 151 ~2 0 12"));
        then(60, () -> picture("r-05-nexus"));
        then(5, () -> server().execute(() -> LOG.info("SELFTEST breath here: {}", dev.gyromancy.world.Breath.felt(me()))));
        then(5, () -> run("tp @p ~-7 149 ~-2 0 8", "fill ~-14 149 ~2 ~14 153 ~26 minecraft:air", "effect clear @p"));
        Vec3 right = new Vec3(8, 1, 8);
        shot("r-10-star", true, "touch bolt light", -4, 6, new Vec3(12, 2, 9), 8);
        shot("r-11-fireflies", true, "self orbit light", 0, 7, right, 40, "execute at @p run summon armor_stand ~ ~ ~7");
        shot("r-12-ward", true, "self orbit shield", 0, 7, right, 40, "execute at @p run summon armor_stand ~ ~ ~7");
        shot("r-13-portal", true, "touch beam blink", -4, 7, new Vec3(9, 1.5, 9), 20);
        shot("r-14-updraft", true, "touch beam lift", 0, 5, new Vec3(0, 0, 11), 20);
        shot("r-15-wall", true, "touch area faster longer frost", 0, 4, new Vec3(0, 0, 10), 40);
        shot("r-16-rain", true, "touch area longer grow", 0, 6, new Vec3(0, 0, 13), 50);
        shot("r-17-zenith", true, "touch area stronger storm", 0, 5, new Vec3(0, 0, 14), 20);
        shot("r-18-mistake", true, "touch bolt flame grow", 0, 5, new Vec3(0, 1.6, 0), 9);
        // The stand with a mistake, and one without.
        then(5, () -> run("kill @e[type=!player]"));
        then(5, () -> build((level, p) -> {
            for (int i = 0; i < 2; i++) {
                BlockPos at = p.offset(i * 3 - 1, 0, 3);
                level.setBlockAndUpdate(at, Gyromancy.SINGING_STAND.get().defaultBlockState());
                if (level.getBlockEntity(at) instanceof SingingStandBlockEntity s) {
                    s.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.BRASS).get());
                    s.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.GEARED).get());
                    s.gear = new ItemStack(Gyromancy.GEARS.get(Gear.PLAIN).get());
                    s.gear.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, glyphs(i == 0 ? "touch bolt flame grow" : "touch bolt impact self area flame")));
                    s.tight = 1;
                    s.notifyUpdate();
                }
            }
        }));
        then(5, () -> run("tp @p ~0.5 149 ~0.4 0 -4"));
        then(3, () -> hold(new ItemStack(Gyromancy.RUNE_CHISEL.get())));
        then(3, () -> MC.options.hideGui = false);
        then(40, () -> picture("r-20-stands"));
        // The grimoire.
        then(3, () -> hold(wand(4, "touch bolt impact self area flame", "touch storm grow")));
        then(5, () -> MC.setScreen(new GrimoireScreen()));
        then(12, () -> picture("r-book-0"));
        double[][] clicks = {{60, 26}, {29, 57}, {19 + 2 * 20 + 8, 26}, {29, 57}, {344, 26}, {19 + 5 * 20 + 8, 26}, {19 + 6 * 20 + 8, 26}, {19 + 7 * 20 + 8, 26}, {24, 106}};
        for (int i = 0; i < clicks.length; i++) {
            int n = i;
            then(4, () -> click(clicks[n][0], clicks[n][1]));
            then(10, () -> picture("r-book-" + (n + 1)));
        }
        then(5, () -> MC.setScreen(null));
        then(5, () -> run("gamemode survival @p"));
        then(3, () -> server().execute(() -> {
            Knowledge k = Knowledge.NONE;
            for (Glyph g : List.of(Glyph.FLAME, Glyph.TOUCH, Glyph.BOLT, Glyph.SELF, Glyph.PUSH))
                k = k.unlock(g).ink(g);
            me().setData(Gyromancy.KNOWLEDGE, k);
        }));
        then(8, () -> MC.setScreen(new GrimoireScreen()));
        then(4, () -> click(19 + 2 * 20 + 8, 26));
        then(4, () -> click(29, 57));
        then(10, () -> picture("r-book-young"));
        then(5, () -> MC.setScreen(null));
    }

    private static void click(double x, double y) {
        var screen = MC.screen;
        float s = Math.min(1, Math.min(screen.width / 392F, screen.height / 252F));
        screen.mouseClicked((screen.width - 384 * s) / 2 + x * s, (screen.height - 244 * s) / 2 + y * s, 0);
        screen.mouseReleased((screen.width - 384 * s) / 2 + x * s, (screen.height - 244 * s) / 2 + y * s, 0);
    }

    /** Every Legend once, cast by the player, then what the grimoire says while it is being discovered. */
    private void legends() {
        then(10, () -> run("gamerule keepInventory true", "difficulty hard", "time set 9000", "effect give @p minecraft:resistance infinite 4 true", "item replace entity @p armor.head with minecraft:turtle_helmet"));
        then(40, () -> run("execute as @p at @s run tp @s ~ ~ ~ 0 8"));
        Object[][] all = {{"SKYFALL", "touch slam explode flame", 0, new int[] {45, 24, 20}}, {"BLACK_HOLE", "touch implode silence condense", 0, new int[] {60, 60, 78}}, {"GREAT_WHEEL", "touch light storm harm", 0, new int[] {30, 40, 60}},
                {"TEMPEST", "touch storm water lift", 0, new int[] {60, 60}}, {"GENESIS", "touch grow water generate", 0, new int[] {60, 120}}, {"THOUSAND_BLADES", "self harm light scatter", 2, new int[] {30, 40}},
                {"LAST_WORD", "touch harm wither strip", 0, new int[] {42, 22}}, {"HELD_BREATH", "self slow silence frost", 0, new int[] {20}}, {"REWIND", "self revert slow mend", 2, new int[] {16, 20}}, {"APOTHEOSIS", "self shield hasten light", 1, new int[] {14, 40}},
                {"COLOSSUS", "self grow slam shield", 1, new int[] {30}}, {"DRAGON_CALL", "self summon flame lift", 1, new int[] {40, 30}}, {"SONIC_FLIGHT", "self lift push hasten", 1, new int[] {12, 30, 40}}};
        for (Object[] one : all) {
            String name = ((String) one[0]).toLowerCase(Locale.ROOT);
            then(10, () -> run("effect clear @p", "effect give @p minecraft:resistance infinite 4 true", "kill @e[type=!player]", "execute as @p at @s positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 " + (one[2].equals(0) ? 9 : 4)));
            then(6, () -> server().execute(() -> {
                ServerPlayer me = me();
                for (int i = 0; i < 12; i++) {
                    int x = me.getBlockX() - 9 + i % 4 * 6, z = me.getBlockZ() + 18 + i / 4 * 7;
                    var husk = net.minecraft.world.entity.EntityType.HUSK.create(me.serverLevel());
                    husk.moveTo(x, me.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z, 180, 0);
                    husk.setPersistenceRequired();
                    me.serverLevel().addFreshEntity(husk);
                }
                me.setItemInHand(InteractionHand.MAIN_HAND, wand(5, (String) one[1], "self revert"));
            }));
            then(4, () -> MC.options.setCameraType((int) one[2] == 0 ? net.minecraft.client.CameraType.FIRST_PERSON : (int) one[2] == 1 ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            then(14, () -> server().execute(() -> {
                ServerPlayer me = me();
                if (name.equals("last_word"))
                    me.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, me.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, me.getBoundingBox().inflate(60)).stream().min(java.util.Comparator.comparingDouble(me::distanceToSqr)).map(h -> h.getBoundingBox().getCenter()).orElse(me.getEyePosition()));
                LOG.info("SELFTEST {} cast: {}", name, CastHandler.cast(me, true));
            }));
            int[] when = (int[]) one[3];
            for (int i = 0; i < when.length; i++) {
                int n = i;
                if (name.equals("dragon_call") && i == 0)
                    then(10, () -> MC.options.keyUp.setDown(true));
                if (name.equals("dragon_call") && i == 1)
                    then(1, () -> MC.options.keyAttack.setDown(true));
                then(when[i], () -> picture("l-" + name + "-" + n));
            }
            then(8, () -> {
                MC.options.keyUp.setDown(false);
                MC.options.keyAttack.setDown(false);
                LOG.info("SELFTEST {} left {} husks, player at {}", name, me().serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, me().getBoundingBox().inflate(90)).size(), me().position());
            });
            if (name.equals("black_hole") || name.equals("genesis") || name.equals("skyfall")) {
                then(name.equals("skyfall") ? 40 : 60, () -> server().execute(() -> {
                    me().getCooldowns().removeCooldown(me().getMainHandItem().getItem());
                    LOG.info("SELFTEST revert after {}: {}", name, CastHandler.cast(me(), false));
                }));
                then(50, () -> picture("l-" + name + "-healed"));
            }
            then(30, () -> run("execute as @p at @s run tp @s ~70 ~ ~"));
            then(50, () -> {});
        }
        then(5, () -> MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        then(5, () -> run("kill @e[type=!player]", "gamemode survival @p", "gyromancy glyphs none"));
        then(5, () -> server().execute(() -> {
            me().setData(Gyromancy.JOURNAL, dev.gyromancy.glyph.Journal.NONE);
            Knowledge k = Knowledge.NONE;
            for (Glyph g : List.of(Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME, Glyph.SELF, Glyph.PULL, Glyph.FROST, Glyph.BEAM))
                k = k.unlock(g).ink(g);
            me().setData(Gyromancy.KNOWLEDGE, k);
            dev.gyromancy.glyph.Journal.learn(me(), List.of("spell.fire_bolt", "current.wind", "current.tide", "feat.skyfall", "feat.black_hole", "legend.black_hole"));
        }));
        then(40, () -> MC.setScreen(new GrimoireScreen()));
        double[][] clicks = {{29, 26}, {128, 26}, {110, 65}, {30, 77}, {148, 26}, {30, 105}, {168, 26}, {30, 68}, {30, 90}};
        for (int i = 0; i < clicks.length; i++) {
            int n = i;
            then(4, () -> click(clicks[n][0], clicks[n][1]));
            then(8, () -> picture("l-book-" + n));
        }
        then(5, () -> MC.setScreen(null));
    }

    /** The journal at the bottom of the grimoire, unread, half read and read. */
    private void journal() {
        then(5, () -> run("gamemode survival @p"));
        then(3, () -> server().execute(() -> {
            for (String deed : List.of("stand", "wand", "pylon"))
                server().getCommands().performPrefixedCommand(server().createCommandSourceStack(), "advancement grant @a only gyromancy:deeds/" + deed);
            for (String id : List.of("singing_stand", "rune_chisel", "andesite_coupling", "andesite_pylon", "brass_pylon", "resonant_crystal", "andesite_hub", "andesite_handle"))
                me().getInventory().add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Gyromancy.id(id))));
        }));
        then(30, () -> picture("j-toast"));
        then(2, () -> LOG.info("SELFTEST journal: {}", dev.gyromancy.glyph.Journal.of(MC.player).open()));
        then(5, () -> MC.setScreen(new GrimoireScreen()));
        double[][] clicks = {{30, 232}, {60, 74}, {60, 102}, {90, 232}, {60, 68}, {60, 82}, {120, 232}, {180, 232}};
        for (int i = 0; i < clicks.length; i++) {
            int n = i;
            then(4, () -> click(clicks[n][0], clicks[n][1]));
            then(8, () -> picture("j-" + n));
        }
        then(5, () -> run("gamemode creative @p"));
        double[][] all = {{180, 232}, {60, 124}, {60, 68}, {150, 232}, {120, 232}, {60, 96}, {60, 26}};
        for (int i = 0; i < all.length; i++) {
            int n = i;
            then(4, () -> click(all[n][0], all[n][1]));
            then(8, () -> picture("j-all-" + n));
        }
        then(5, () -> MC.setScreen(null));
        // The quests, when their mod is there.
        then(10, () -> {
            try {
                Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile").getMethod("openGui").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOG.info("SELFTEST no quests: {}", e.toString());
            }
        });
        then(30, () -> picture("j-quests"));
        then(5, () -> MC.setScreen(null));
    }

    private void book() {
        then(10, () -> hold(wand(5, "touch bolt impact self area flame self area grow", "pair touch area break gather")));
        then(10, () -> MC.setScreen(new GrimoireScreen()));
        then(30, () -> picture("b-1"));
        then(3, () -> run("gamemode survival @p"));
        then(3, () -> server().execute(() -> {
            Knowledge k = Knowledge.NONE;
            for (Glyph g : List.of(Glyph.FLAME, Glyph.GROW, Glyph.PUSH, Glyph.MEND, Glyph.TOUCH, Glyph.BOLT, Glyph.BREAK, Glyph.HARM))
                k = k.unlock(g);
            server().getPlayerList().getPlayers().get(0).setData(Gyromancy.KNOWLEDGE, k.ink(Glyph.FLAME).ink(Glyph.BOLT));
        }));
        then(5, () -> hold(wand(0, "", "")));
        then(5, () -> MC.setScreen(null));
        then(3, () -> MC.setScreen(new GrimoireScreen()));
        then(8, () -> trace(Glyph.GROW, 0.6F, false));
        then(2, () -> picture("b-2"));
        then(2, () -> trace(Glyph.GROW, 1, true));
        then(6, () -> picture("b-3"));
        then(2, () -> LOG.info("SELFTEST inked grow: {}", Knowledge.of(MC.player).inked().contains(Glyph.GROW)));
        then(20, () -> trace(Glyph.TOUCH, 1, true));
        then(10, () -> server().execute(() -> LOG.info("SELFTEST server knows: {}", Knowledge.of(server().getPlayerList().getPlayers().get(0)).inked())));
    }

    /** Draws a glyph on the board with real mouse calls. */
    private static void trace(Glyph g, float share, boolean release) {
        var screen = MC.screen;
        float left = (screen.width - 384 * Math.min(1, screen.width / 392F)) / 2, top = (screen.height - 224) / 2F, s = Math.min(1, Math.min(screen.width / 392F, screen.height / 252F));
        left = (screen.width - 384 * s) / 2;
        top = (screen.height - 244 * s) / 2;
        int n = Math.round((g.path.length / 2 - 1) * share);
        for (int i = 0; i <= n; i++) {
            double x = left + s * (57 + Glyph.gridX(g.path[i * 2], g.path[i * 2 + 1]) * 17), y = top + s * (163 + Glyph.gridY(g.path[i * 2 + 1]) * 17);
            if (i == 0)
                screen.mouseClicked(x, y, 0);
            else
                screen.mouseMoved(x, y);
        }
        if (release)
            screen.mouseReleased(0, 0, 0);
    }

    /** A normal world: flies around until a geode shows up, then looks at its trail. */
    private void geode() {
        then(20, () -> run("gamemode spectator @p", "gamerule doMobSpawning false"));
        for (int i = 1; i <= 8; i++) {
            int n = i;
            then(60, () -> {
                if (Currents.geodesOf(server().overworld()).isEmpty())
                    run("tp @p " + n * 260 + " 110 0");
            });
        }
        then(60, () -> server().execute(() -> {
            ServerLevel level = server().overworld();
            List<BlockPos> geodes = Currents.geodesOf(level);
            LOG.info("SELFTEST geodes {}", geodes);
            if (geodes.isEmpty())
                return;
            BlockPos g = geodes.getFirst();
            for (int l = 0; l < 3; l++) {
                List<BlockPos> line = Currents.lineOf(g, l);
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < line.size(); i++) {
                    int at = i;
                    if (BlockPos.betweenClosedStream(line.get(at).offset(-1, -1, -1), line.get(at).offset(1, 1, 1)).anyMatch(p -> level.isLoaded(p) && level.getBlockState(p).is(Blocks.CALCITE)))
                        s.append(i).append(' ');
                }
                LOG.info("SELFTEST line {} calcite near steps {}", l, s);
            }
            List<BlockPos> climb = Currents.lineOf(g, 0);
            BlockPos out = climb.stream().filter(p -> level.isLoaded(p) && level.canSeeSky(p.above()) && level.getBlockState(p).is(Blocks.CALCITE)).findFirst().orElse(null);
            LOG.info("SELFTEST outcrop {}", out);
            ServerPlayer me = server().getPlayerList().getPlayers().get(0);
            if (out != null)
                me.teleportTo(level, out.getX() + 0.5, out.getY() + 5, out.getZ() - 7.5, 0, 32);
        }));
        then(60, () -> picture("g-outcrop"));
        then(5, () -> server().execute(() -> {
            ServerLevel level = server().overworld();
            if (Currents.geodesOf(level).isEmpty())
                return;
            BlockPos g = Currents.geodesOf(level).getFirst();
            List<BlockPos> line = Currents.lineOf(g, 1);
            // Dig a corridor along the line, as a miner following it would.
            for (int i = 14; i < 40; i++)
                for (BlockPos p : BlockPos.betweenClosed(line.get(i).offset(-1, 0, -1), line.get(i).offset(1, 2, 1)))
                    if (!level.getBlockState(p).is(Blocks.CALCITE))
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            ServerPlayer me = server().getPlayerList().getPlayers().get(0);
            Vec3 at = line.get(38).getCenter(), to = line.get(20).getCenter();
            me.teleportTo(level, at.x, at.y - 0.3, at.z, 0, 0);
            me.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, to);
            me.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 9999, 0, false, false));
        }));
        then(90, () -> picture("g-tunnel"));
    }

    // ------------------------------------------------------------------ everything after the wheels

    static ServerPlayer me() {
        return server().getPlayerList().getPlayers().get(0);
    }

    static void build(java.util.function.BiConsumer<ServerLevel, BlockPos> how) {
        server().execute(() -> how.accept(me().serverLevel(), me().blockPosition()));
    }

    static void press(boolean down) {
        MC.options.keyUse.setDown(down);
        if (down)
            net.minecraft.client.KeyMapping.click(MC.options.keyUse.getKey());
    }

    /** Looks at a point of the ring above a stand, x to the right and y up, in blocks from its middle. */
    static void gaze(BlockPos stand, double x, double y) {
        Vec3 eye = MC.player.getEyePosition(), to = new Vec3(eye.x - stand.getX() - 0.5, 0, eye.z - stand.getZ() - 0.5).normalize();
        Vec3 at = new Vec3(stand.getX() + 0.5, stand.getY() + 1.98, stand.getZ() + 0.5).add(to.scale(0.42)).add(new Vec3(to.z, 0, -to.x).scale(x)).add(0, y, 0);
        MC.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    static void fly() {
        MC.player.getAbilities().flying = true;
        MC.player.onUpdateAbilities();
    }

    private BlockPos stand;

    private void fresh() {
        then(20, () -> run("execute as @a at @s run tp @s ~ ~ ~ 0 0"));
        then(5, () -> build((level, o) -> {
            BlockPos at = o.offset(0, 0, 3);
            level.setBlockAndUpdate(at.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.UP));
            level.setBlockAndUpdate(at, Gyromancy.SINGING_STAND.get().defaultBlockState());
            if (level.getBlockEntity(at) instanceof SingingStandBlockEntity s) {
                s.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.BRASS).get());
                s.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.GEARED).get());
                s.gear = new ItemStack(Gyromancy.GEARS.get(Gear.PLAIN).get());
                s.gear.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(false, glyphs("touch bolt flame longer")).with(true, glyphs("touch bolt impact self area push")));
                s.tight = 1;
                s.notifyUpdate();
            }
            stand = at;
        }));
        then(5, () -> hold(new ItemStack(Gyromancy.RUNE_CHISEL.get())));
        then(20, () -> gaze(stand, 0, 0));
        then(10, () -> picture("x-01-stand"));
        // Trace Grow with the gaze.
        Glyph g = Glyph.GROW;
        int n = g.path.length / 2;
        then(5, () -> gaze(stand, Glyph.gridX(g.path[0], g.path[1]) * 0.19, -Glyph.gridY(g.path[1]) * 0.19));
        then(4, () -> press(true));
        for (int i = 1; i < n; i++) {
            int k = i;
            for (int part = 1; part <= 4; part++) {
                double f = part / 4.0;
                then(2, () -> gaze(stand, net.minecraft.util.Mth.lerp(f, Glyph.gridX(g.path[k * 2 - 2], g.path[k * 2 - 1]), Glyph.gridX(g.path[k * 2], g.path[k * 2 + 1])) * 0.19,
                        -net.minecraft.util.Mth.lerp(f, Glyph.gridY(g.path[k * 2 - 1]), Glyph.gridY(g.path[k * 2 + 1])) * 0.19));
            }
            if (i == n / 2)
                then(2, () -> picture("x-02-trace"));
        }
        then(3, () -> LOG.info("SELFTEST stroke {} wanted {}", dev.gyromancy.client.StandWriter.stroke(), Arrays.toString(g.path)));
        then(1, () -> press(false));
        then(6, () -> picture("x-03-written"));
        then(6, () -> build((level, o) -> LOG.info("SELFTEST ring after tracing: {}", level.getBlockEntity(stand) instanceof SingingStandBlockEntity s ? s.ring() : null)));
        // Currents.
        then(5, () -> run("execute as @a at @s run tp @s ~30 ~3 ~ 0 25"));
        then(2, () -> fly());
        then(10, () -> build((level, o) -> {
            BlockPos b = o.offset(0, -2, 0);
            java.util.function.BiConsumer<BlockPos, net.minecraft.world.level.block.Block> put = (p, block) -> level.setBlockAndUpdate(b.offset(p), block.defaultBlockState());
            put.accept(new BlockPos(-6, 0, 12), dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.ANDESITE).get());
            put.accept(new BlockPos(6, 0, 12), dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.ANDESITE).get());
            put.accept(new BlockPos(0, 0, 7), dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.BRASS).get());
            put.accept(new BlockPos(3, 0, 6), dev.gyromancy.Stuff.ANDESITE_COUPLING.get());
            put.accept(new BlockPos(-3, 0, 6), dev.gyromancy.Stuff.SPIRIT_LANTERN.get());
            put.accept(new BlockPos(5, 0, 5), dev.gyromancy.Stuff.WARD_STONE.get());
            put.accept(new BlockPos(-5, 0, 5), dev.gyromancy.Stuff.SEEDER.get());
            put.accept(new BlockPos(7, 0, 7), dev.gyromancy.Stuff.WELLSPRING.get());
            put.accept(new BlockPos(8, 0, 7), dev.gyromancy.Stuff.VANES.get(2).get());
            put.accept(new BlockPos(-7, 0, 7), dev.gyromancy.Stuff.HELM_READER.get());
            var tide = (dev.gyromancy.block.PylonBlockEntity) level.getBlockEntity(b.offset(-6, 0, 12));
            var ember = (dev.gyromancy.block.PylonBlockEntity) level.getBlockEntity(b.offset(6, 0, 12));
            var both = (dev.gyromancy.block.PylonBlockEntity) level.getBlockEntity(b.offset(0, 0, 7));
            LOG.info("SELFTEST link {} {}", both.link(server(), net.minecraft.core.GlobalPos.of(level.dimension(), tide.getBlockPos())), both.link(server(), net.minecraft.core.GlobalPos.of(level.dimension(), ember.getBlockPos())));
            tide.hold(dev.gyromancy.world.Current.TIDE);
            ember.hold(dev.gyromancy.world.Current.EMBER);
            if (level.getBlockEntity(b.offset(-3, 0, 6)) instanceof dev.gyromancy.block.SpiritLanternBlock.Entity lantern) {
                for (int i = 0; i < 3; i++) {
                    ItemStack s = new ItemStack(dev.gyromancy.Stuff.SPIRIT_CRYSTAL.get());
                    s.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, glyphs(new String[] {"self area grow", "touch light", "touch flame"}[i])));
                    lantern.spirits.set(i, s);
                }
                level.sendBlockUpdated(lantern.getBlockPos(), lantern.getBlockState(), lantern.getBlockState(), 2);
            }
        }));
        then(60, () -> picture("x-04-currents"));
        then(2, () -> hold(new ItemStack(dev.gyromancy.Stuff.CURRENT_LENS.get())));
        then(60, () -> picture("x-05-lens"));
        then(5, () -> build((level, o) -> LOG.info("SELFTEST coupling speed {}", level.getBlockEntity(o.offset(3, -2, 6)) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k ? k.getSpeed() : null)));
        // Late blocks.
        then(5, () -> run("execute as @a at @s run tp @s ~30 ~2 ~ 0 25"));
        then(2, () -> fly());
        then(10, () -> build((level, o) -> {
            BlockPos b = o.offset(0, -4, 0);
            level.setBlockAndUpdate(b.offset(4, 0, 9), dev.gyromancy.Stuff.NEXUS.get(dev.gyromancy.block.NexusBlock.Size.HEARTGLASS).get().defaultBlockState());
            for (int i = 0; i < 6; i++) {
                BlockPos p = b.offset(4 + (int) Math.round(Math.sin(i * Math.PI / 3) * 5), 0, 9 - (int) Math.round(Math.cos(i * Math.PI / 3) * 5));
                level.setBlockAndUpdate(p, dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.STURDY).get().defaultBlockState());
                ((dev.gyromancy.block.PylonBlockEntity) level.getBlockEntity(p)).hold(dev.gyromancy.world.Current.PURE[i]);
            }
            level.setBlockAndUpdate(b.offset(0, 0, 6), dev.gyromancy.Stuff.STANDING_STONE.get().defaultBlockState());
            level.setBlockAndUpdate(b.offset(0, 0, 13), dev.gyromancy.Stuff.SKY_BEACON.get().defaultBlockState());
        }));
        then(80, () -> picture("x-06-late"));
        // Creatures.
        then(3, () -> hold(ItemStack.EMPTY));
        then(5, () -> run("execute as @a at @s run tp @s ~40 ~-5 ~ 0 5"));
        then(10, () -> run("execute at @p run summon gyromancy:crystal_grazer ~2.6 ~ ~4 {NoAI:1b,Rotation:[230f,0f]}", "execute at @p run summon gyromancy:hollow ~ ~ ~4 {NoAI:1b,Rotation:[180f,0f]}",
                "execute at @p run summon gyromancy:glyph_sentinel ~-2.6 ~ ~4 {NoAI:1b,Rotation:[165f,0f]}"));
        then(30, () -> picture("x-09-creatures"));
        then(5, () -> run("kill @e[type=!player]", "execute at @p run summon gyromancy:keeper ~ ~4 ~14", "gamemode survival @p", "effect give @p minecraft:resistance infinite 4 true"));
        then(130, () -> picture("x-10-keeper"));
        then(24, () -> picture("x-11-keeper-cast"));
        then(5, () -> run("damage @e[type=gyromancy:keeper,limit=1] 40 minecraft:magic", "gamemode creative @p"));
        for (int i = 0; i < 12; i++)
            then(12, () -> run("damage @e[type=gyromancy:keeper,limit=1] 40 minecraft:magic"));
        then(30, () -> picture("x-12-keeper-still"));
        then(5, () -> run("execute as @a at @s run tp @s ~40 ~ ~ 0 5"));
        // Things that are worn, and the creative tab.
        then(10, () -> build((level, o) -> {
            me().setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(dev.gyromancy.Stuff.CHARGE_PACK.get()));
            me().setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(dev.gyromancy.Stuff.KEEPER_HALO.get()));
        }));
        then(5, () -> MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        then(20, () -> picture("x-13-worn"));
        then(3, () -> MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        then(5, () -> build((level, o) -> {
            var all = dev.gyromancy.Stuff.SHOWN;
            for (int i = 0; i < 27; i++)
                me().getInventory().setItem(9 + i, new ItemStack(all.get(i).get()));
        }));
        then(5, () -> run("gamemode survival @p"));
        then(8, () -> MC.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(MC.player)));
        then(12, () -> picture("x-14-items"));
        then(3, () -> build((level, o) -> {
            var all = dev.gyromancy.Stuff.SHOWN;
            for (int i = 27; i < all.size() && i < 63; i++)
                me().getInventory().setItem(i - 27 + (i < 54 ? 9 : -27), new ItemStack(all.get(i).get()));
        }));
        then(12, () -> picture("x-15-items"));
        then(3, () -> MC.setScreen(new GrimoireScreen()));
        then(12, () -> picture("x-16-book"));
        then(3, () -> MC.setScreen(null));
    }

    /** Plays every Ponder scene from start to end as fast as it goes, then looks at some of them. */
    private void ponder() {
        for (String c : new String[] {"glyphs all", "find confluence", "find wind", "find tide", "find sky", "find deep"})
            then(3, () -> run("execute as @a at @s run gyromancy " + c));
        scenes("singing_stand:150", "rune_chisel:420", "reader:360", "andesite_coupling:300", "brass_pylon:130", "wellspring_core:260", "spirit_lantern:300", "brass_nexus:260", "nexus_core:300", "wand:300", "brass_pylon:260", "etched_plate:120", "portal_pylon:300", "resonant_copper:200", "helm_reader:300", "seeder:120", "copper_coupling:330");
    }

    /** Runs every Ponder scene of the mod to its end, then shows a few. */
    private void scenes(String... looks) {
        then(20, () -> {
            if (System.getProperty("gyromancy.quick") != null)
                return;
            var access = net.createmod.ponder.foundation.PonderIndex.getSceneAccess();
            for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
                if (!id.getNamespace().equals(Gyromancy.ID) || !access.doScenesExistForId(id))
                    continue;
                int n = 0;
                for (var scene : access.compile(id)) {
                    n++;
                    try {
                        scene.begin();
                        for (int t = 0; t < 1600; t++)
                            scene.tick();
                    } catch (RuntimeException e) {
                        LOG.error("SELFTEST ponder {} scene {} failed", id, n, e);
                    }
                }
                LOG.info("SELFTEST ponder {}: {} scenes", id.getPath(), n);
            }
        });
        for (String look : looks) {
            String[] p = look.split(":");
            then(5, () -> MC.setScreen(net.createmod.ponder.foundation.ui.PonderUI.of(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Gyromancy.id(p[0]))))));
            then(Integer.parseInt(p[1]), () -> picture("p-" + p[0]));
            then(3, () -> MC.setScreen(null));
        }
    }

    /** A normal world: the Confluence, and the ruins below. */
    private void sky() {
        then(20, () -> run("gamemode spectator @p", "gamerule doMobSpawning false", "effect give @p minecraft:night_vision infinite 0 true"));
        then(20, () -> build((level, o) -> {
            BlockPos c = dev.gyromancy.world.Ruins.confluence(level, o);
            LOG.info("SELFTEST confluence {}", c);
            me().teleportTo(level, c.getX() + 0.5, c.getY() + 16, c.getZ() - 34.5, 0, 24);
        }));
        then(200, () -> picture("s-1-confluence"));
        then(5, () -> run("execute as @a at @s run tp @s ~ ~-12 ~16 0 8"));
        then(40, () -> picture("s-2-arena"));
        then(5, () -> run("execute as @a at @s run tp @s ~ ~-110 ~ 0 20"));
        then(120, () -> build((level, o) -> LOG.info("SELFTEST lines here: {}", dev.gyromancy.world.Flows.near(level, o, 60).stream().map(f -> f.braid() + " " + f.strength() + " " + BlockPos.containing(f.point())).toList())));
        for (String kind : new String[] {"CAMP", "STONE", "WHEEL", "OBSERVATORY", "BEACON"}) {
            then(5, () -> build((level, o) -> {
                BlockPos p = dev.gyromancy.world.Ruins.find(level, o, kind);
                LOG.info("SELFTEST {} {}", kind, p);
                me().teleportTo(level, p.getX() + 0.5, kind.equals("BEACON") ? 172 : 140, p.getZ() - 8.5, 0, 90);
            }));
            then(120, () -> build((level, o) -> {
                BlockPos p = o.offset(0, 0, 8);
                int y = kind.equals("BEACON") ? 166 : level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) + 4;
                me().teleportTo(level, p.getX() + 0.5, y, p.getZ() - 8.5, 0, 25);
            }));
            then(50, () -> picture("s-3-" + kind.toLowerCase(Locale.ROOT)));
        }
    }

    private void ruins() {
        String[] kinds = {"CAMP", "WHEEL", "OBSERVATORY", "BEACON"};
        then(10, () -> fly());
        then(5, () -> run("gamemode spectator @p"));
        for (int i = 0; i < kinds.length; i++) {
            String kind = kinds[i];
            then(5, () -> run("execute as @a at @s run tp @s ~40 ~ ~ 0 20"));
            then(5, () -> build((level, o) -> dev.gyromancy.world.Ruins.show(level, new BlockPos(o.getX(), kind.equals("BEACON") ? -54 : -60, o.getZ() + 8), kind)));
            then(5, () -> build((level, o) -> me().teleportTo(level, o.getX() + 0.5, kind.equals("OBSERVATORY") ? -58.5 : -57, o.getZ() + (kind.equals("OBSERVATORY") ? 3.8 : 0.5), 0, 18)));
            then(40, () -> picture("r-" + kind.toLowerCase(Locale.ROOT)));
        }
    }

    private void jei() {
        for (String kind : new String[] {"resonating", "singing", "stand", "finding"}) {
            then(20, () -> dev.gyromancy.client.compat.Jei.open(kind));
            then(20, () -> picture("j-" + kind));
        }
    }
}
