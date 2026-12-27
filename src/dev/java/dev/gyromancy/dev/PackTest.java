package dev.gyromancy.dev;

import com.mojang.logging.LogUtils;
import dev.gyromancy.world.Ruins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/** Plays with all the mods of the pack: opens the presentation map, then travels through a new world. */
final class PackTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();
    private final SelfTest t;

    PackTest(SelfTest test) {
        t = test;
    }

    private static void state(String what) {
        System.gc();
        Runtime r = Runtime.getRuntime();
        LOG.info("SELFTEST {} memory {} MB, tick {} ms, fps {}, mods {}", what, (r.totalMemory() - r.freeMemory()) >> 20, String.format("%.1f", SelfTest.server().getAverageTickTimeNanos() / 1e6), MC.getFps(), ModList.get().size());
    }

    void map() {
        t.then(20, () -> MC.options.renderDistance().set(12));
        t.then(100, () -> SelfTest.run("function gyro:tp/domaine", "time set 6000"));
        t.then(200, () -> {});
        t.then(20, () -> SelfTest.picture("k-map"));
        t.then(5, () -> state("map"));
    }

    private void look(String name, int x, int z) {
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel level = SelfTest.server().overworld();
            level.getChunk(x >> 4, z >> 4);
            SelfTest.me().teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 14, z + 0.5, 45, 20);
        }));
        t.then(3, SelfTest::fly);
        t.then(240, () -> {});
        t.then(20, () -> {
            SelfTest.picture("k-" + name);
            SelfTest.server().execute(() -> {
                ServerLevel level = SelfTest.server().overworld();
                int top = 0, high = 0, all = 0;
                for (int i = -10; i <= 10; i++)
                    for (int j = -10; j <= 10; j++) {
                        var chunk = level.getChunkSource().getChunkNow((x >> 4) + i, (z >> 4) + j);
                        for (int k = 0; chunk != null && k < 256; k += 5) {
                            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, k & 15, k >> 4);
                            all++;
                            top = Math.max(top, y);
                            if (y >= 190)
                                high++;
                        }
                    }
                LOG.info("SELFTEST place {} at {} {}: {} top {} above190 {} of {}", name, x, z, level.getBiome(new BlockPos(x, 80, z)).unwrapKey().map(b -> b.location().toString()).orElse("?"), top, high, all);
            });
        });
        t.then(5, () -> state(name));
    }

    void travel() {
        t.then(20, () -> {
            MC.options.renderDistance().set(12);
            MC.options.hideGui = false;
            SelfTest.run("gamemode spectator @p", "gamerule doDaylightCycle false", "time set 3000", "weather clear", "gamerule sendCommandFeedback false");
        });
        look("spawn", 0, 0);
        for (int i = 1; i <= 5; i++)
            look("far-" + i, (int) (Math.cos(i * 0.8) * i * 450), (int) (Math.sin(i * 0.8) * i * 450));
        // The highest biomes there are.
        for (String biome : new String[] {"minecraft:jagged_peaks", "terralith:scarlet_mountains", "terralith:skylands"})
            t.then(5, () -> SelfTest.server().execute(() -> {
                ServerLevel level = SelfTest.server().overworld();
                var found = level.findClosestBiome3d(b -> b.unwrapKey().filter(k -> k.location().toString().equals(biome)).isPresent(), new BlockPos(0, 100, 0), 6400, 64, 64);
                LOG.info("SELFTEST biome {} {}", biome, found == null ? null : found.getFirst());
                if (found != null)
                    SelfTest.me().teleportTo(level, found.getFirst().getX(), 230, found.getFirst().getZ(), 45, 25);
            }));
        BlockPos[] ruin = new BlockPos[1];
        t.then(5, () -> SelfTest.server().execute(() -> {
            ruin[0] = Ruins.confluence(SelfTest.server().overworld(), new BlockPos(0, 0, 0));
            SelfTest.me().teleportTo(SelfTest.server().overworld(), ruin[0].getX() + 34, ruin[0].getY() + 16, ruin[0].getZ() + 12, 110, 24);
        }));
        t.then(3, SelfTest::fly);
        t.then(300, () -> {});
        t.then(20, () -> {
            SelfTest.picture("k-ruin");
            LOG.info("SELFTEST ruin {} above {} is {}", ruin[0], SelfTest.server().overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, ruin[0].getX() + 40, ruin[0].getZ()), SelfTest.server().overworld().getBlockState(ruin[0]));
        });
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel level = SelfTest.server().overworld();
            long start = System.nanoTime();
            int moved = 0, all = 0, worst = 0;
            for (int i = -4; i <= 4; i++)
                for (int j = -4; j <= 4; j++) {
                    BlockPos p = Ruins.confluence(level, new BlockPos(i * 2400 + 1200, 226, j * 2400 + 1200));
                    var random = net.minecraft.util.RandomSource.create(level.getSeed() ^ i * 341873128712L ^ j * 132897987541L ^ 0x434F4E46L);
                    int x = i * 2400 + 200 + random.nextInt(2000), z = j * 2400 + 200 + random.nextInt(2000), top = 0;
                    for (int a = -24; a <= 24; a += 12)
                        for (int b = -24; b <= 24; b += 12)
                            top = Math.max(top, level.getChunkSource().getGenerator().getBaseHeight(p.getX() + a, p.getZ() + b, Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState()));
                    all++;
                    worst = Math.max(worst, top);
                    if (p.getX() != x || p.getZ() != z)
                        moved++;
                }
            LOG.info("SELFTEST sites {}: moved or nearer {}, highest land below {}, {} ms", all, moved, worst, (System.nanoTime() - start) / 1000000);
        }));
        // What a player opens every minute.
        t.then(5, () -> SelfTest.run("gamemode survival @p", "give @p sophisticatedbackpacks:iron_backpack", "give @p gyromancy:grimoire", "give @p gyromancy:andesite_coupling 3", "give @p waystones:waystone", "give @p railways:track_acacia 4"));
        t.then(20, () -> MC.setScreen(new InventoryScreen(MC.player)));
        t.then(60, () -> SelfTest.picture("k-inventory"));
        t.then(3, () -> MC.setScreen(null));
        t.then(20, () -> state("end"));
    }
}
