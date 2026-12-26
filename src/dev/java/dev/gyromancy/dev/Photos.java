package dev.gyromancy.dev;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.CouplingBlock;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.world.Current;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Pictures for the page, taken in the presentation map. The map itself is a copy, and is thrown away afterwards. */
final class Photos {
    private static final Minecraft MC = Minecraft.getInstance();
    private final SelfTest t;
    private final Showcase show;
    private final BlockPos o = new BlockPos(204, 70, -908);

    Photos(SelfTest test) {
        t = test;
        show = new Showcase(test);
    }

    private Vec3 v(double x, double y, double z) {
        return new Vec3(o.getX() + x, o.getY() + y, o.getZ() + z);
    }

    private static ServerLevel level() {
        return SelfTest.server().overworld();
    }

    private void run(int wait, String... commands) {
        t.then(wait, () -> SelfTest.run(commands));
    }

    private void view(String name, int time, int wait, Vec3 from, Vec3 to) {
        run(2, "time set " + time);
        t.then(3, () -> show.look(from, to));
        t.then(wait, () -> {});
        t.when(() -> MC.levelRenderer.hasRenderedAllSections());
        t.then(20, () -> Showcase.still(name));
    }

    /** From one of the teleporters of the map, a little higher and turned a little. */
    private void place(String name, String id, int time, double up, float yaw, float pitch) {
        run(2, "function gyro:tp/" + id, "time set " + time);
        t.then(40, SelfTest::fly);
        t.then(2, () -> SelfTest.server().execute(() -> {
            var me = SelfTest.me();
            me.teleportTo(me.serverLevel(), me.getX(), me.getY() + up, me.getZ(), me.getYRot() + yaw, me.getXRot() + pitch);
        }));
        t.then(2, SelfTest::fly);
        t.then(110, () -> {});
        t.when(() -> MC.levelRenderer.hasRenderedAllSections());
        t.then(20, () -> Showcase.still(name));
    }

    /** Who casts in the pictures: seen here, while the server casts for them. */
    private RemotePlayer actor;

    private void actor(Vec3 at, Vec3 to, String ring) {
        if (actor != null)
            actor.discard();
        actor = null;
        if (at == null)
            return;
        actor = new RemotePlayer(MC.level, new GameProfile(UUID.nameUUIDFromBytes("gyromancer".getBytes()), "gyromancer"));
        Vec3 d = to.subtract(at.add(0, 1.62, 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        actor.moveTo(at.x, at.y, at.z, yaw, pitch);
        actor.yRotO = actor.yHeadRot = actor.yHeadRotO = actor.yBodyRot = actor.yBodyRotO = yaw;
        actor.xRotO = pitch;
        actor.setItemSlot(EquipmentSlot.MAINHAND, SelfTest.wand(5, ring, ""));
        for (var worn : java.util.Map.of(EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, EquipmentSlot.FEET, Items.LEATHER_BOOTS).entrySet()) {
            ItemStack cloth = new ItemStack(worn.getValue());
            cloth.set(DataComponents.DYED_COLOR, new DyedItemColor(worn.getKey() == EquipmentSlot.CHEST ? 0x6A4BB0 : 0x2F2350, false));
            actor.setItemSlot(worn.getKey(), cloth);
        }
        if (ring.startsWith("self"))
            actor.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Stuff.KEEPER_HALO.get()));
        MC.level.addEntity(actor);
    }

    private static void cast(String ring, Vec3 at, Vec3 to) {
        SelfTest.server().execute(() -> {
            var caster = FakePlayerFactory.get(level(), new GameProfile(UUID.randomUUID(), "gyromancer"));
            caster.setGameMode(GameType.CREATIVE);
            caster.moveTo(at.x, at.y, at.z, 0, 0);
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, to);
            caster.setItemInHand(InteractionHand.MAIN_HAND, SelfTest.wand(5, ring, ""));
            CastHandler.cast(caster, true);
        });
    }

    /** Middle of the floor of the Confluence. */
    private static final BlockPos RUIN = new BlockPos(-807, 226, -1671);

    private static Vec3 r(double x, double y, double z) {
        return new Vec3(RUIN.getX() + x, RUIN.getY() + y, RUIN.getZ() + z);
    }

    private static final double[][] CROWD = {{5.4, -1.4}, {4.6, 2.2}, {6.2, 5}, {2.6, 6.4}, {3.4, -5.2}};

    /** The player casts in the ruin above the clouds, with the evening sky behind. */
    private void magic(String name, String ring, int time, Vec3 eye, Vec3 to, Vec3 from, Vec3 at, int after, int enemies) {
        prepare(ring, time, eye, to, from, at, enemies);
        t.then(30, () -> cast(ring, eye, to));
        t.then(after, () -> Showcase.still(name));
        t.then(30, () -> actor(null, null, null));
    }

    private void prepare(String ring, int time, Vec3 eye, Vec3 to, Vec3 from, Vec3 at, int enemies) {
        run(2, "kill @e[type=!player]", "fill -827 226 -1691 -787 232 -1651 air replace fire", "time set " + time);
        for (int i = 0; i < enemies; i++) {
            Vec3 p = r(CROWD[i][0], 1, CROWD[i][1]);
            run(1, "summon minecraft:husk " + p.x + " " + p.y + " " + p.z + " {PersistenceRequired:1b,NoAI:1b,Rotation:[-90f,0f]}");
        }
        t.then(2, () -> show.look(from, at));
        t.then(4, () -> actor(eye, to, ring));
    }

    void take() {
        t.then(20, () -> {
            MC.options.renderDistance().set(16);
            MC.options.fov().set(62);
            MC.options.bobView().set(false);
            MC.options.hideGui = true;
        });
        run(10, "effect clear @p", "gamerule doMobSpawning false", "gamerule mobGriefing false", "kill @e[type=item]", "effect give @p minecraft:regeneration infinite 4 true");
        if (PARTS.contains("estate"))
            estate();
        if (PARTS.contains("flowers"))
            flowers();
        if (PARTS.contains("ruin"))
            ruin();
        if (PARTS.contains("places"))
            places();
        if (PARTS.contains("water"))
            water();
        if (PARTS.contains("icons"))
            show.icons();
    }

    /** What to take pictures of: estate, flowers, ruin, places, water, icons. */
    private static final String PARTS = "estate flowers ruin places water icons";

    private void estate() {

        view("n-avenue", 12650, 120, v(33.5, 3.1, 0.5), v(0, 4.2, 0.5));
        run(5, "function gyro:champ", "function gyro:laiton");
        view("n-power", 13050, 60, v(-5.4, 4.0, -5.2), v(-12.6, 1.5, -15));
        view("n-bloom", 13150, 40, v(-8.1, 2.35, -8.3), v(-9.75, 1.45, -10.9));
        view("n-source", 14200, 40, v(-25.6, 1.5, -8.6), v(-30.4, 6.4, -15.5));
        view("n-wheel", 12750, 120, v(9.6, 3.0, -8.4), v(5.4, 2.6, -15));
        view("n-spirits", 13250, 60, v(7.9, 2.6, 10.6), v(5.9, 1.4, 15.4));
        view("n-stand", 13100, 40, v(25.6, 3.5, -10.2), v(23.6, 2.95, -13.6));
        view("n-deck", 12700, 40, v(-43.2, 5.2, 9.2), v(-48.6, 3.4, 15.4));
    }

    private void flowers() {
        t.then(1, () -> MC.options.gamma().set(0.8));
        run(5, "kill @e[type=!player]");
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel l = level();
            for (int x = -12; x <= 6; x++)
                for (int z = -11; z <= 11; z++) {
                    BlockPos p = o.offset(-74 + x, 1, z);
                    for (int y = 0; y < 5; y++)
                        l.setBlock(p.above(y), Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            for (int z = -7; z <= 7; z++)
                for (int x = -1; x <= 0; x++)
                    l.setBlock(o.offset(-74 + x, 1, z), (Math.abs(z) == 7 ? Blocks.WAXED_CUT_COPPER : (z & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2 | 16);
            BlockPos[] six = new BlockPos[6];
            for (int i = 0; i < 6; i++) {
                six[i] = o.offset(-82 + (i % 2) * 3, 1, -10 + i * 4);
                Showcase.pylon(l, six[i], PylonBlock.Size.STURDY, Current.PURE[i]);
            }
            BlockPos a = o.offset(-77, 1, -10), b = o.offset(-77, 1, 10);
            Showcase.pylon(l, a, PylonBlock.Size.STURDY, null, six);
            Showcase.pylon(l, b, PylonBlock.Size.STURDY, null, a);
            for (int i = 0; i < 6; i++) {
                BlockPos p = o.offset(-74, 2, -5 + i * 2);
                l.setBlockAndUpdate(p, (i % 2 == 0 ? Stuff.ANDESITE_COUPLING : Stuff.COPPER_COUPLING).get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
                l.setBlockAndUpdate(p.west(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
                CouplingBlock.tint(l, p, Current.PURE[i]);
            }
        }));
        view("n-six", 12900, 160, v(-68.2, 3.4, -4.4), v(-74, 2.2, 0.6));
        view("n-six-close", 12950, 10, v(-71.5, 2.95, -4.6), v(-73.9, 2.5, -0.8));
        // One flower wakes up.
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel l = level();
            for (int i = 0; i < 6; i++)
                for (int x = 0; x < 2; x++)
                    l.removeBlock(o.offset(-74 - x, 2, -5 + i * 2), false);
            for (int z = -10; z <= 10; z++)
                for (int x = -82; x <= -77; x++)
                    if (l.getBlockEntity(o.offset(x, 1, z)) instanceof PylonBlockEntity)
                        l.removeBlock(o.offset(x, 1, z), false);
            Showcase.pylon(l, o.offset(-76, 1, -4), PylonBlock.Size.STURDY, null);
            Showcase.pylon(l, o.offset(-76, 1, 5), PylonBlock.Size.STURDY, null, o.offset(-76, 1, -4));
            l.setBlockAndUpdate(o.offset(-74, 2, 0), Stuff.COPPER_COUPLING.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            CouplingBlock.tint(l, o.offset(-74, 2, 0), Current.EMBER);
        }));
        run(20, "time set 13150", "kill @e[type=!player]");
        t.then(3, () -> show.look(v(-71.5, 3.2, -1.3), v(-73.7, 2.6, 0.3)));
        t.then(80, () -> {});
        show.film("f-wake", 74, k -> {
            if (k >= 8 && k < 58 && k % 5 == 3)
                SelfTest.server().execute(() -> ((PylonBlockEntity) level().getBlockEntity(o.offset(-76, 1, -4))).hold(Current.EMBER));
        });
        // A geode wakes up.
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel l = level();
            l.removeBlock(o.offset(-74, 2, 0), false);
            l.removeBlock(o.offset(-76, 1, 5), false);
            l.setBlockAndUpdate(o.offset(-74, 2, -2), Stuff.SEEDER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            for (int z = -1; z <= 1; z++)
                l.setBlockAndUpdate(o.offset(-74, 2, z), Blocks.CALCITE.defaultBlockState());
        }));
        run(2, "time set 13300", "kill @e[type=!player]");
        t.then(3, () -> show.look(v(-67.2, 3.9, -4.2), v(-74, 3.7, 0.6)));
        t.then(60, () -> {});
        show.film("f-geode", 64, k -> {
            if (k >= 4 && k <= 12 && k % 4 == 0)
                SelfTest.server().execute(() -> level().setBlockAndUpdate(o.offset(-74, 2, k / 4 - 2), Blocks.BUDDING_AMETHYST.defaultBlockState()));
            if (k > 16 && k % 2 == 0)
                SelfTest.server().execute(() -> {
                    for (int z = -1; z <= 1; z++)
                        for (Direction d : Direction.values()) {
                            BlockPos q = o.offset(-74, 2, z).relative(d);
                            if (level().isEmptyBlock(q) && level().random.nextInt(9) == 0)
                                level().setBlockAndUpdate(q, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, d));
                        }
                });
            if (k == 34)
                Showcase.still("n-geode");
        });
        t.then(5, () -> SelfTest.server().execute(() -> {
            ServerLevel l = level();
            for (int z = -8; z <= 8; z++)
                for (int x = -80; x <= -72; x++)
                    for (int y = 1; y <= 4; y++)
                        l.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2 | 16);
        }));
    }

    private void ruin() {
        // Magic, above the clouds, in the evening.
        run(5, "function gyro:tp/confluence", "item replace entity @p weapon.mainhand with air");
        t.then(200, () -> {});
        t.when(() -> MC.levelRenderer.hasRenderedAllSections());
        t.then(1, () -> MC.options.gamma().set(0.8));
        Vec3 me = r(13, 1, 1), side = r(18.4, 2.5, 5.2), front = r(5, 1, 1);
        Vec3 view = r(6, 2.4, -0.4), low = r(17.4, 1.9, -3.4);
        magic("n-zenith", "touch area area stronger storm", 12950, me, front, side, r(5, 4.6, -0.6), 25, 3);
        magic("n-meteor", "touch area slam explode gentle", 12950, me, front, low, r(5, 4.2, 2), 5, 3);
        magic("n-beam", "touch beam area storm", 13050, me, r(5.4, 2.2, -1.4), side, view, 3, 3);
        magic("n-chain", "touch bolt storm chain chain", 13050, me, r(4.6, 2.2, 2.2), side, view, 9, 5);
        magic("n-singularity", "touch bolt impact self storm implode", 13050, me, r(4.6, 2, 2.2), side, view, 24, 5);
        magic("n-rain", "touch area area longer flame", 13000, me, front, low, r(5, 3.6, 2), 80, 3);
        magic("n-wall", "touch area area faster frost", 12950, me, r(8, 1, 1), side, view, 26, 3);
        magic("n-burst", "self area area flame push", 13050, r(9, 1, 1), r(3, 2.2, 1), r(16.4, 2.6, 5.4), r(7, 2.2, 0), 6, 3);
        magic("n-dome", "self area longer shield", 12950, r(9, 1, 1), r(16, 2.4, 4), r(16.6, 1.7, 4.4), r(8.4, 2.9, 0.6), 46, 0);
        magic("n-orbit", "self orbit split shield", 13050, r(9, 1, 1), r(16, 2.4, 3), r(13.4, 1.7, 3.4), r(8.6, 2.1, 0.8), 24, 0);
        magic("n-portal", "touch beam blink", 12950, r(15, 1, 1), r(1, 6, -9), r(19.6, 2.4, 4.6), r(9, 2.8, -2), 30, 0);
        // One spell, from the wand to the blast.
        prepare("touch bolt impact self area flame push", 13050, me, r(4.6, 2, 2.2), side, view, 5);
        t.then(30, () -> {});
        show.film("f-blast", 40, k -> {
            if (k == 5)
                cast("touch bolt impact self area flame push", me, r(4.6, 2, 2.2));
        });
        t.then(2, () -> {
            actor(null, null, null);
            MC.options.gamma().set(0.5);
        });
    }

    private void places() {
        // The currents, in the wild.
        run(5, "kill @e[tag=cible]", "item replace entity @p weapon.offhand with gyromancy:current_lens", "item replace entity @p weapon.mainhand with air");
        place("n-wind", "vent", 23500, 1.5, 0, -4);
        place("n-deep", "profondeurs", 6000, 0.6, 0, 6);
        place("n-ember", "braise", 6000, 1, 0, 0);
        place("n-void", "vide", 6000, 1, 0, 4);
        place("n-nexus", "nexus", 13300, 2.2, 0, 14);
        run(5, "item replace entity @p weapon.offhand with air");
        place("n-beacon", "balise", 12950, 0.4, 0, 0);
        place("n-observatory", "observatoire", 6000, 0.2, 0, 0);
        // The Keeper.
        place("n-arena", "confluence", 13000, 3, 0, 4);
        t.then(5, () -> SelfTest.server().execute(() -> {
            var me = SelfTest.me();
            me.teleportTo(me.serverLevel(), me.getX(), me.getY() - 3, me.getZ(), me.getYRot(), me.getXRot());
        }));
        run(4, "time set 13700", "effect give @p minecraft:resistance infinite 4 true", "effect give @p minecraft:regeneration infinite 4 true", "gamemode survival @p", "execute at @p run summon gyromancy:keeper ^ ^6 ^17");
        t.then(120, () -> {});
        for (int i = 0; i < 4; i++) {
            int n = i;
            if (i == 2)
                run(2, "data modify entity @e[type=gyromancy:keeper,limit=1] Health set value 110f");
            t.then(2, () -> SelfTest.server().execute(() -> {
                var keeper = level().getEntitiesOfClass(dev.gyromancy.entity.Keeper.class, SelfTest.me().getBoundingBox().inflate(60)).stream().findFirst().orElse(null);
                if (keeper != null) {
                    double a = n * 0.9;
                    Vec3 c = keeper.position(), from = new Vec3(c.x + Math.cos(a) * 14, SelfTest.me().getY(), c.z + Math.sin(a) * 14);
                    show.look(from.add(0, 1.62, 0), keeper.getBoundingBox().getCenter().add(0, -1.2, 0));
                }
            }));
            t.then(i == 2 ? 110 : 62, () -> Showcase.still("n-keeper-" + n));
        }
        t.then(60, () -> {});
    }

    /** The Sky and the Tide. */
    private void water() {
        run(5, "item replace entity @p weapon.offhand with gyromancy:current_lens", "item replace entity @p weapon.mainhand with air");
        place("n-sky", "ciel", 12900, 4, -44, 10);
        place("n-sky-side", "ciel", 23400, 3, 30, 6);
        place("n-tide", "maree", 12900, 0.6, 0, 3);
        place("n-tide-below", "maree", 6000, -3.4, 0, 2);
        run(5, "item replace entity @p weapon.offhand with air");
    }
}
