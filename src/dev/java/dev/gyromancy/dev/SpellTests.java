package dev.gyromancy.dev;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Reaction;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/** Automatic in-game tests, run by ./gradlew runGameTestServer. The floor of the test room is at height 1. */
@GameTestHolder(Gyromancy.ID)
@PrefixGameTestTemplate(false)
public final class SpellTests {
    private static final Logger LOG = LogUtils.getLogger();
    private static final WandParts BEST = new WandParts(Handle.HEARTGLASS, Jewel.HEARTGLASS, Gear.PLAIN);

    /** A player at the west end of the room, looking east at a point, with a wand that holds one spell. */
    private static ServerPlayer caster(GameTestHelper test, WandParts parts, boolean sunwise, String ring, Vec3 look) {
        return ready(test, FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "gyromancer")), parts, sunwise, ring, look);
    }

    /** Someone with a body of their own, for spells that are about Self. */
    private static ServerPlayer someone(GameTestHelper test, WandParts parts, String ring, Vec3 look) {
        ServerPlayer player = caster(test, parts, true, ring, look);
        player.addTag("gyromancy_person");
        return player;
    }

    private static ServerPlayer ready(GameTestHelper test, ServerPlayer player, WandParts parts, boolean sunwise, String ring, Vec3 look) {
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = test.absoluteVec(new Vec3(1.5, 2, 5.5));
        player.moveTo(at.x, at.y, at.z, 0, 0);
        player.lookAt(Anchor.EYES, test.absoluteVec(look));
        ItemStack wand = WandItem.assemble(parts);
        List<Glyph> glyphs = Arrays.stream(ring.toUpperCase(Locale.ROOT).split(" ")).map(Glyph::valueOf).toList();
        wand.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(sunwise, glyphs));
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        return player;
    }

    private static boolean cast(GameTestHelper test, boolean sunwise, String ring, Vec3 look) {
        return CastHandler.cast(caster(test, BEST, sunwise, ring, look), sunwise);
    }

    private static final Vec3 AHEAD = new Vec3(9.5, 3, 5.5);

    private static Husk husk(GameTestHelper test) {
        return test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 5));
    }

    // ------------------------------------------------------------------ the wand

    @GameTest(template = "platform")
    public static void flameBoltBurnsAndCostsCharge(GameTestHelper test) {
        Husk husk = husk(test);
        float health = husk.getHealth();
        ServerPlayer player = caster(test, WandParts.FIRST, true, "touch bolt flame", AHEAD);
        test.assertTrue(CastHandler.cast(player, true), "the spell should leave the wand");
        test.assertValueEqual(WandItem.charge(player.getMainHandItem()), 288, "charge after one basic spell");
        test.succeedWhen(() -> {
            test.assertTrue(husk.getHealth() < health && husk.isOnFire(), "the husk should burn");
            test.assertEntityNotPresent(Gyromancy.SPELL_BOLT.get());
        });
    }

    @GameTest(template = "platform")
    public static void mistakesAreFree(GameTestHelper test) {
        for (String ring : List.of("flame bolt touch", "touch", "touch bolt grow", "touch bolt flame impact", "touch area bolt flame", "touch flame push", "touch flame push grow", "touch burst")) {
            ServerPlayer player = caster(test, WandParts.FIRST, true, ring, AHEAD);
            test.assertFalse(CastHandler.cast(player, true), ring + " shouldn't cast");
            test.assertValueEqual(WandItem.charge(player.getMainHandItem()), 300, "charge after " + ring);
        }
        test.succeed();
    }

    @GameTest(template = "platform")
    public static void oneTurnOneSpell(GameTestHelper test) {
        ServerPlayer player = someone(test, BEST, "touch light self hasten", AHEAD);
        CastHandler.cast(player, true);
        test.assertFalse(player.hasEffect(MobEffects.MOVEMENT_SPEED), "the second spell should wait for the next circle");
        player.getCooldowns().removeCooldown(Gyromancy.WAND.get());
        CastHandler.cast(player, true);
        test.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "the second circle casts the second spell");
        ServerPlayer twin = someone(test, new WandParts(Handle.HEARTGLASS, Jewel.HEARTGLASS, Gear.TWIN), "touch light self hasten", AHEAD);
        CastHandler.cast(twin, true);
        test.assertTrue(twin.hasEffect(MobEffects.MOVEMENT_SPEED), "a twin gear casts both");
        test.succeed();
    }

    // ------------------------------------------------------------------ a few spells that players will rely on

    @GameTest(template = "platform")
    public static void breakAreaDigsAndGathers(GameTestHelper test) {
        for (int y = 1; y < 4; y++)
            for (int z = 3; z < 8; z++)
                test.setBlock(6, y + 1, z, Blocks.STONE);
        cast(test, false, "pair touch area break gather", new Vec3(6, 3.5, 5.5));
        test.succeedWhen(() -> {
            test.assertBlockPresent(Blocks.AIR, new BlockPos(6, 3, 5));
            test.assertBlockPresent(Blocks.AIR, new BlockPos(6, 3, 4));
            test.assertBlockPresent(Blocks.AIR, new BlockPos(6, 4, 5));
        });
    }

    @GameTest(template = "platform")
    public static void growAreaGrowsCrops(GameTestHelper test) {
        for (int x = 3; x < 7; x++)
            for (int z = 4; z < 7; z++) {
                test.setBlock(x, 1, z, Blocks.FARMLAND);
                test.setBlock(x, 2, z, Blocks.WHEAT);
            }
        cast(test, true, "touch area crops grow", new Vec3(4.5, 2, 5.5));
        test.succeedWhen(() -> test.assertTrue(test.getBlockState(new BlockPos(4, 2, 5)).getValue(CropBlock.AGE) > 0, "wheat should grow"));
    }

    @GameTest(template = "platform")
    public static void yieldHarvestsWithoutUprooting(GameTestHelper test) {
        test.setBlock(4, 1, 5, Blocks.FARMLAND);
        test.setBlock(new BlockPos(4, 2, 5), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        cast(test, true, "touch yield", new Vec3(4.5, 2.2, 5.5));
        test.succeedWhen(() -> {
            test.assertValueEqual(test.getBlockState(new BlockPos(4, 2, 5)).getValue(CropBlock.AGE), 0, "age");
            test.assertItemEntityPresent(Items.WHEAT);
        });
    }

    @GameTest(template = "platform")
    public static void blinkTeleports(GameTestHelper test) {
        // The test player can't be teleported, but the creature it trades places with can.
        Husk husk = husk(test);
        double from = husk.getX();
        cast(test, true, "touch blink", husk.getEyePosition().subtract(test.absoluteVec(Vec3.ZERO)));
        test.succeedWhen(() -> test.assertTrue(husk.getX() < from - 3, "the husk should have moved"));
    }

    @GameTest(template = "platform")
    public static void impactReleasesTheNextSpell(GameTestHelper test) {
        Husk husk = husk(test);
        cast(test, true, "touch bolt impact self area flame", AHEAD);
        test.succeedWhen(() -> test.assertTrue(husk.isOnFire(), "the burst should happen where the empty bolt lands"));
    }

    /** Touch · Longer keeps on looking: what comes before the eyes later is hit too, and each thing once. */
    @GameTest(template = "platform", timeoutTicks = 60)
    public static void aLongerGazeTakesWhatPasses(GameTestHelper test) {
        Husk late = test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 9));
        float health = late.getHealth();
        ServerPlayer player = someone(test, BEST, "touch longer harm", AHEAD);
        test.assertTrue(CastHandler.cast(player, true), "the gaze should start");
        test.runAfterDelay(6, () -> {
            test.assertTrue(late.getHealth() == health, "nothing was in front yet");
            player.lookAt(Anchor.EYES, late.getEyePosition());
        });
        float[] once = {0};
        test.runAfterDelay(12, () -> {
            test.assertTrue(late.getHealth() < health, "the gaze should reach what it turns to");
            once[0] = late.getHealth();
        });
        test.runAfterDelay(30, () -> {
            test.assertTrue(late.getHealth() == once[0], "the gaze should hit each thing once");
            test.succeed();
        });
    }

    /** After a trigger, Self is what the bolt hit and Closest is what stands nearest to it. */
    @GameTest(template = "platform", timeoutTicks = 60)
    public static void aTriggerMovesSelf(GameTestHelper test) {
        Husk hit = husk(test), near = test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 8));
        ServerPlayer player = caster(test, BEST, true, "touch bolt impact pair self slow closest flame", AHEAD);
        CastHandler.cast(player, true);
        test.succeedWhen(() -> {
            test.assertTrue(hit.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the creature that was hit should be slowed");
            test.assertTrue(near.isOnFire(), "the one next to it should burn");
            test.assertFalse(player.isOnFire(), "the caster should be left alone");
        });
    }

    /** Three budding amethyst in front of a sower become a geode, and the Deep starts there. */
    @GameTest(template = "platform", timeoutTicks = 200)
    public static void aSowerWakesAGeode(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos pylon = new BlockPos(2, 2, 3), sower = new BlockPos(2, 2, 6);
        test.setBlock(pylon, dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.STURDY).get());
        ((dev.gyromancy.block.PylonBlockEntity) test.getBlockEntity(pylon)).hold(dev.gyromancy.world.Current.WIND);
        test.setBlock(sower, dev.gyromancy.Stuff.SEEDER.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.EAST));
        for (int x = 3; x < 6; x++)
            test.setBlock(new BlockPos(x, 2, 6), Blocks.BUDDING_AMETHYST);
        BlockPos heart = test.absolutePos(new BlockPos(4, 2, 6));
        test.succeedWhen(() -> {
            test.assertTrue(dev.gyromancy.world.Currents.hasGeode(level, heart), "a geode should wake up");
            var flow = dev.gyromancy.world.Flows.only(level, heart, 6, dev.gyromancy.world.Current.DEEP);
            test.assertTrue(flow != null && flow.strength() > 0.9F, "the Deep should start there: " + flow);
        });
    }

    /** With an amethyst in its heart, a bloom takes one current out of a braid, and its share of the strength. */
    @GameTest(template = "platform", timeoutTicks = 100)
    public static void aTintedBloomPicksOneCurrent(GameTestHelper test) {
        var size = dev.gyromancy.block.PylonBlock.Size.STURDY;
        var level = test.getLevel();
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(1, 2, 9), c = new BlockPos(4, 2, 5), at = new BlockPos(4, 2, 7);
        for (BlockPos p : List.of(a, b, c))
            test.setBlock(p, dev.gyromancy.Stuff.PYLONS.get(size).get());
        java.util.function.Function<BlockPos, dev.gyromancy.block.PylonBlockEntity> pylon = p -> (dev.gyromancy.block.PylonBlockEntity) test.getBlockEntity(p);
        pylon.apply(a).hold(dev.gyromancy.world.Current.TIDE);
        pylon.apply(b).hold(dev.gyromancy.world.Current.SKY);
        pylon.apply(c).link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), test.absolutePos(a)));
        pylon.apply(c).link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), test.absolutePos(b)));
        test.setBlock(at, dev.gyromancy.Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.EAST));
        ServerPlayer player = someone(test, BEST, "touch light", AHEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dev.gyromancy.Stuff.COLORED.get(dev.gyromancy.world.Current.TIDE).get(), 2));
        test.useBlock(at, player);
        test.assertValueEqual(player.getMainHandItem().getCount(), 1, "amethyst left in the hand");
        test.succeedWhen(() -> {
            var bloom = (dev.gyromancy.block.CouplingBlockEntity) test.getBlockEntity(at);
            test.assertTrue(bloom.tint == dev.gyromancy.world.Current.TIDE && bloom.braid.pures().equals(List.of(dev.gyromancy.world.Current.TIDE)), "it should drink the Tide alone: " + bloom.braid);
            test.assertTrue(Math.abs(bloom.getSpeed()) == dev.gyromancy.world.Current.TIDE.rpm, "at the speed of the Tide: " + bloom.getSpeed());
        });
    }

    /** An area opens where the eyes rest, even far away, and grass in between doesn't stop it. */
    @GameTest(template = "platform", timeoutTicks = 60)
    public static void anAreaOpensWhereEyesRest(GameTestHelper test) {
        test.setBlock(new BlockPos(9, 1, 5), Blocks.GRASS_BLOCK);
        test.setBlock(new BlockPos(8, 1, 5), Blocks.GRASS_BLOCK);
        test.setBlock(new BlockPos(8, 2, 5), Blocks.SHORT_GRASS);
        Husk there = test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 2, 7)), here = test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 2, 7));
        test.assertTrue(CastHandler.cast(someone(test, BEST, "touch area slow", new Vec3(9.5, 2, 5.5)), true), "the spell should leave the wand");
        test.succeedWhen(() -> {
            test.assertTrue(there.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the one beside the place that was looked at should be slowed");
            test.assertFalse(here.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the one half way should be left alone");
        });
    }

    @GameTest(template = "platform", timeoutTicks = 60)
    public static void aShotAloneHurts(GameTestHelper test) {
        Husk husk = husk(test);
        float health = husk.getHealth();
        cast(test, true, "touch beam", husk.getEyePosition().subtract(test.absoluteVec(Vec3.ZERO)));
        test.succeedWhen(() -> test.assertTrue(husk.getHealth() < health, "a beam hurts by itself"));
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void pylonsHeatBasinsNearby(GameTestHelper test) {
        BlockPos pylon = new BlockPos(3, 2, 3), basin = new BlockPos(6, 2, 5), far = new BlockPos(10, 2, 10);
        test.setBlock(pylon, dev.gyromancy.Stuff.PYLONS.get(dev.gyromancy.block.PylonBlock.Size.STURDY).get());
        ((dev.gyromancy.block.PylonBlockEntity) test.getBlockEntity(pylon)).hold(dev.gyromancy.world.Current.EMBER);
        test.setBlock(basin, com.simibubi.create.AllBlocks.BASIN.get());
        test.succeedWhen(() -> {
            test.assertTrue(dev.gyromancy.block.PylonBlockEntity.heatNear(test.getLevel(), test.absolutePos(basin)) != com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE, "a basin four blocks away should be warm");
            test.assertTrue(dev.gyromancy.block.PylonBlockEntity.heatNear(test.getLevel(), test.absolutePos(far)) == com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE, "one too far stays cold");
            try {
                var level = com.simibubi.create.content.processing.basin.BasinBlockEntity.class.getDeclaredMethod("getHeatLevel");
                level.setAccessible(true);
                test.assertTrue(level.invoke(test.getBlockEntity(basin)) != com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE, "the basin itself should know");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Two currents held by one pylon go on together, and their power adds up. */
    @GameTest(template = "platform", timeoutTicks = 100)
    public static void braidsAddUpAndFeedCouplings(GameTestHelper test) {
        var size = dev.gyromancy.block.PylonBlock.Size.STURDY;
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(1, 2, 9), c = new BlockPos(4, 2, 5), d = new BlockPos(10, 2, 5), coupling = new BlockPos(7, 2, 5);
        for (BlockPos p : List.of(a, b, c, d))
            test.setBlock(p, dev.gyromancy.Stuff.PYLONS.get(size).get());
        var level = test.getLevel();
        java.util.function.Function<BlockPos, dev.gyromancy.block.PylonBlockEntity> at = p -> (dev.gyromancy.block.PylonBlockEntity) test.getBlockEntity(p);
        at.apply(a).hold(dev.gyromancy.world.Current.TIDE);
        at.apply(b).hold(dev.gyromancy.world.Current.EMBER);
        at.apply(c).link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), test.absolutePos(a)));
        at.apply(c).link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), test.absolutePos(b)));
        at.apply(d).link(level.getServer(), net.minecraft.core.GlobalPos.of(level.dimension(), test.absolutePos(c)));
        test.setBlock(coupling, dev.gyromancy.Stuff.ANDESITE_COUPLING.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.EAST));
        test.succeedWhen(() -> {
            var last = at.apply(d);
            test.assertTrue(last.braid.has(dev.gyromancy.world.Current.TIDE) && last.braid.has(dev.gyromancy.world.Current.EMBER), "both should arrive: " + last.braid);
            test.assertTrue(last.stress > 4000, "their power should add up: " + last.stress);
            var machine = (dev.gyromancy.block.CouplingBlockEntity) test.getBlockEntity(coupling);
            float power = Math.abs(machine.getSpeed()) * machine.calculateAddedStressCapacity();
            test.assertTrue(power > 4000, "the coupling should give all of it: " + power + " SU at " + machine.getSpeed());
        });
    }

    @GameTest(template = "platform")
    public static void spellsTravelAsText(GameTestHelper test) {
        List<Glyph> ring = List.of(Glyph.TOUCH, Glyph.AREA, Glyph.ENEMIES, Glyph.STORM);
        test.assertValueEqual(dev.gyromancy.client.gui.SpellCode.read(dev.gyromancy.client.gui.SpellCode.write(ring)), ring, "a spell written and read again");
        test.assertTrue(dev.gyromancy.client.gui.SpellCode.read("hello there").isEmpty(), "other text is no spell");
        test.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void veiledBlocksComeBack(GameTestHelper test) {
        BlockPos pos = new BlockPos(4, 3, 5);
        test.setBlock(pos, Blocks.DEEPSLATE);
        cast(test, false, "touch veil", new Vec3(4.5, 3.5, 5.5));
        test.assertBlockPresent(Gyromancy.VEILED_BLOCK.get(), pos);
        test.runAfterDelay(110, () -> {
            test.assertBlockPresent(Blocks.DEEPSLATE, pos);
            test.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void itemsAreProcessedLikeInCreate(GameTestHelper test) {
        record Case(String ring, boolean sunwise, net.minecraft.world.item.Item in, int n, String out) {}
        List<Case> cases = List.of(new Case("self area items flame", true, Items.RAW_IRON, 1, "minecraft:iron_ingot"),
                new Case("self area items slam", false, Items.IRON_INGOT, 1, "create:iron_sheet"),
                new Case("self area items condense", false, Items.IRON_NUGGET, 9, "minecraft:iron_ingot"),
                new Case("self area items water", true, BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("create:crushed_raw_iron")), 1, "minecraft:iron_nugget"));
        for (Case c : cases) {
            ItemEntity item = test.spawnItem(c.in, 2.5F, 2.2F, 5.5F);
            item.getItem().setCount(c.n);
            cast(test, c.sunwise, c.ring, AHEAD);
            var out = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(c.out));
            boolean made = test.getLevel().getEntitiesOfClass(ItemEntity.class, test.getBounds().inflate(1)).stream().anyMatch(e -> e.getItem().is(out));
            test.assertTrue(made, c.ring + " should turn " + c.in + " into " + c.out);
            test.getLevel().getEntitiesOfClass(ItemEntity.class, test.getBounds().inflate(1)).forEach(ItemEntity::discard);
        }
        test.succeed();
    }

    // ------------------------------------------------------------------ everything else, to be sure nothing breaks

    private static void scene(GameTestHelper test) {
        for (int x = 0; x < 11; x++)
            for (int z = 0; z < 11; z++)
                test.setBlock(x, 1, z, Blocks.STONE);
        test.setBlock(4, 1, 5, Blocks.GRASS_BLOCK);
        test.setBlock(5, 1, 5, Blocks.FARMLAND);
        test.setBlock(5, 2, 5, Blocks.WHEAT);
        test.setBlock(8, 2, 5, Blocks.OAK_LOG);
        test.setBlock(8, 3, 5, Blocks.IRON_ORE);
        test.setBlock(7, 2, 3, Blocks.CHEST);
        test.setBlock(7, 2, 7, Blocks.FURNACE);
        test.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 5));
        test.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(5, 2, 7));
        test.spawnItem(Items.RAW_IRON, 4.5F, 2.2F, 4.5F);
    }

    /** Casts many spells, a few per tick, and fails with the name of the first one that throws. */
    private static void castAll(GameTestHelper test, List<String> rings) {
        int perTick = 3;
        for (int i = 0; i < rings.size(); i += perTick) {
            List<String> some = rings.subList(i, Math.min(rings.size(), i + perTick));
            test.runAfterDelay(1 + i / perTick, () -> {
                scene(test);
                for (String r : some) {
                    boolean sunwise = r.charAt(0) == 's';
                    try {
                        test.assertTrue(cast(test, sunwise, r.substring(2), new Vec3(7.5, 2.6, 5.5)) || r.contains("closest") || r.contains("touch orbit"), r + " should cast");
                    } catch (RuntimeException e) {
                        throw new IllegalStateException("Spell " + r, e);
                    }
                }
                test.getLevel().getEntitiesOfClass(LivingEntity.class, test.getBounds().inflate(20), e -> !(e instanceof ServerPlayer)).stream().skip(40).forEach(LivingEntity::discard);
                test.getLevel().getEntitiesOfClass(ItemEntity.class, test.getBounds().inflate(20)).stream().skip(60).forEach(ItemEntity::discard);
            });
        }
        test.runAfterDelay(rings.size() / perTick + 320, () -> {
            LOG.info("Cast {} different spells without a problem", rings.size());
            test.succeed();
        });
    }

    private static String line(Glyph... glyphs) {
        StringBuilder s = new StringBuilder();
        for (Glyph g : glyphs)
            s.append(' ').append(g.getSerializedName());
        return s.toString();
    }

    private static final String[] FORMS = {"TOUCH", "TOUCH LONGER", "TOUCH AREA", "TOUCH AREA LONGER", "TOUCH AREA FASTER", "TOUCH AREA STRONGER", "SELF", "SELF LONGER", "SELF AREA", "SELF AREA LONGER", "SELF FASTER",
            "CLOSEST", "CLOSEST AREA", "CLOSEST AREA LONGER", "CLOSEST AREA STRONGER", "TOUCH BOLT", "TOUCH BEAM", "SELF ORBIT", "TOUCH ORBIT", "TOUCH BOLT IMPACT SELF", "TOUCH BOLT IMPACT CLOSEST", "TOUCH BOLT IMPACT TOUCH", "TOUCH BEAM TIMER SELF AREA"};

    private static void add(List<String> rings, String ring) {
        if (Ring.read(Arrays.stream(ring.split(" ")).map(Glyph::valueOf).toList()).works())
            rings.add("s " + ring.toLowerCase(Locale.ROOT));
    }

    @GameTest(template = "platform", timeoutTicks = 2000, batch = "all1")
    public static void everyEffectInEveryForm(GameTestHelper test) {
        List<String> rings = new ArrayList<>();
        for (Glyph e : Glyph.awake())
            if (e.isEffect())
                for (String f : FORMS)
                    add(rings, f + " " + e.name());
        test.assertTrue(rings.size() > 600, "only " + rings.size() + " of them can be written");
        castAll(test, rings);
    }

    @GameTest(template = "platform", timeoutTicks = 2000, batch = "all2")
    public static void everyCombinationAndSetting(GameTestHelper test) {
        List<String> rings = new ArrayList<>();
        for (Reaction r : Reaction.values()) {
            int before = rings.size();
            for (String f : new String[] {"TOUCH", "SELF", "CLOSEST"})
                add(rings, f + " " + r.first.name() + " " + r.second.name());
            test.assertTrue(rings.size() > before, r + " can't be written");
        }
        for (Glyph m : Glyph.awake())
            if (m.kind == Glyph.Kind.MODIFIER || m.kind == Glyph.Kind.FILTER)
                for (String f : FORMS)
                    for (String e : new String[] {"", " FLAME", " STORM", " GROW", " BREAK"}) {
                        add(rings, f + " " + m.name() + e);
                        add(rings, f + e + " " + m.name());
                    }
        castAll(test, rings);
    }

    /** A ring that has a good chance to mean something. */
    static List<Glyph> chance(Random random) {
        List<Glyph> all = Glyph.awake(), ring = new ArrayList<>();
        for (int n = random.nextInt(1, 4); n > 0; n--) {
            if (random.nextInt(8) == 0)
                ring.add(random.nextBoolean() ? Glyph.PAIR : Glyph.TRIO);
            for (Glyph.Kind k : new Glyph.Kind[] {Glyph.Kind.TARGET, Glyph.Kind.MODIFIER, Glyph.Kind.MODIFIER, Glyph.Kind.FILTER, Glyph.Kind.PROJECTILE, Glyph.Kind.MODIFIER, Glyph.Kind.EFFECT, Glyph.Kind.MODIFIER, Glyph.Kind.TRIGGER}) {
                if (k != Glyph.Kind.TARGET && random.nextInt(k == Glyph.Kind.EFFECT ? 6 : 3) != 0 != (k == Glyph.Kind.EFFECT))
                    continue;
                List<Glyph> of = all.stream().filter(g -> g.kind == k).toList();
                ring.add(of.get(random.nextInt(of.size())));
            }
        }
        return ring;
    }

    @GameTest(template = "platform", timeoutTicks = 3000, batch = "all3")
    public static void randomRings(GameTestHelper test) {
        Random random = new Random(7);
        List<String> rings = new ArrayList<>();
        while (rings.size() < 1200) {
            List<Glyph> ring = chance(random);
            if (ring.size() <= 12 && Ring.read(ring).works())
                rings.add("s" + line(ring.toArray(new Glyph[0])));
        }
        castAll(test, rings);
    }

    @GameTest(template = "platform", timeoutTicks = 60)
    public static void mendMakesToolsOnTheGroundLikeNew(GameTestHelper test) {
        test.setBlock(new BlockPos(4, 1, 5), Blocks.STONE);
        net.minecraft.world.item.ItemStack pick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        pick.setDamageValue(200);
        net.minecraft.world.phys.Vec3 at = test.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2.1, 5.5));
        var item = new net.minecraft.world.entity.item.ItemEntity(test.getLevel(), at.x, at.y, at.z, pick, 0, 0, 0);
        test.getLevel().addFreshEntity(item);
        cast(test, true, "touch items mend", new net.minecraft.world.phys.Vec3(4.5, 2, 5.5));
        test.succeedWhen(() -> test.assertTrue(item.getItem().getDamageValue() == 0, "still worn: " + item.getItem().getDamageValue()));
    }

    @GameTest(template = "platform")
    public static void touchTakesOneThing(GameTestHelper test) {
        Husk near = test.spawn(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(4, 2, 5)), other = test.spawn(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(7, 2, 6));
        near.setNoAi(true);
        other.setNoAi(true);
        float health = other.getHealth();
        cast(test, false, "touch enemies harm", near.getEyePosition().subtract(test.absoluteVec(net.minecraft.world.phys.Vec3.ZERO)));
        test.runAfterDelay(5, () -> {
            test.assertTrue(near.getHealth() < near.getMaxHealth(), "the one looked at is untouched");
            test.assertTrue(other.getHealth() == health, "Touch reached a second creature");
            test.succeed();
        });
    }

    @GameTest(template = "platform")
    public static void recipesLoad(GameTestHelper test) {
        for (String r : List.of("grimoire", "singing_stand", "plain_gear", "andesite_handle", "amethyst_jewel", "copper_handle", "resonant_jewel", "brass_handle",
                "radiant_jewel", "steady_gear", "precision_handle", "geared_jewel", "twin_gear", "sturdy_handle", "sovereign_jewel", "turning_gear", "heartglass_handle", "heartglass_jewel", "current_lens", "andesite_nexus", "brass_nexus", "nexus_core"))
            test.assertTrue(test.getLevel().getRecipeManager().byKey(Gyromancy.id(r)).isPresent(), "recipe " + r);
        test.succeed();
    }

    /** Every glyph must be tied to an achievement that exists. */
    @GameTest(template = "platform")
    public static void everyGlyphCanBeUnlocked(GameTestHelper test) {
        for (Glyph g : Glyph.awake())
            test.assertTrue(test.getLevel().getServer().getAdvancements().get(g.advancement) != null, g + " needs " + g.advancement);
        test.succeed();
    }

    private SpellTests() {}
}
