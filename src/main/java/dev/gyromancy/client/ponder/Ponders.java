package dev.gyromancy.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.HelmReaderBlock;
import dev.gyromancy.block.NexusBlock;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.block.SpiritLanternBlock;
import dev.gyromancy.client.fx.Deferred;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.item.CollarItem;
import dev.gyromancy.item.PlateItem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Current;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Create's animated scenes for everything in the mod: hold W over an item. What they say is in the language files. */
public class Ponders implements PonderPlugin {
    private static final ResourceLocation MAGIC = Gyromancy.id("gyromancy"), CURRENTS = Gyromancy.id("currents");
    private static final ItemStack WRENCH = com.simibubi.create.AllItems.WRENCH.asStack();

    @Override
    public String getModId() {
        return Gyromancy.ID;
    }

    private static ResourceLocation[] ids(Object... items) {
        List<ResourceLocation> list = new ArrayList<>();
        for (Object o : items)
            if (o instanceof Iterable<?> many)
                many.forEach(i -> list.add(BuiltInRegistries.ITEM.getKey(((ItemLike) i).asItem())));
            else
                list.add(BuiltInRegistries.ITEM.getKey(((ItemLike) o).asItem()));
        return list.toArray(ResourceLocation[]::new);
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> h) {
        h.forComponents(ids(Gyromancy.WAND, Stuff.PRECISION_CAROUSEL, Stuff.STURDY_CAROUSEL)).addStoryBoard("cast", Ponders::cast, MAGIC);
        h.forComponents(ids(Gyromancy.SINGING_STAND, Gyromancy.WAND, Gyromancy.GEARS.values(), Gyromancy.HANDLES.values(), Gyromancy.JEWELS.values())).addStoryBoard("stand", Ponders::assemble, MAGIC);
        h.forComponents(ids(Gyromancy.SINGING_STAND, Gyromancy.WAND, Gyromancy.RUNE_CHISEL, Gyromancy.GRIMOIRE, Gyromancy.BLANK_RUNE, Gyromancy.RUNE, Stuff.RUNE_STAMP)).addStoryBoard("stand", Ponders::write, MAGIC);
        h.forComponents(ids(Gyromancy.SINGING_STAND, Stuff.RESONANT_CRYSTAL, Stuff.RADIANT_CRYSTAL, Stuff.SOVEREIGN_CRYSTAL)).addStoryBoard("stand", Ponders::sing, MAGIC);
        h.forComponents(ids(Gyromancy.HUBS.values(), Gyromancy.READER, Gyromancy.RUNE)).addStoryBoard("wheel", Ponders::wheel, MAGIC).addStoryBoard("wheel", Ponders::turn, MAGIC);
        h.forComponents(ids(Stuff.COPPER_COUPLING)).addStoryBoard("copper", Ponders::copper, CURRENTS);
        h.forComponents(ids(Stuff.ANDESITE_COUPLING, Stuff.COPPER_COUPLING, Stuff.CURRENT_LENS)).addStoryBoard("coupling", Ponders::coupling, CURRENTS);
        h.forComponents(ids(Stuff.PYLONS.values(), Stuff.CURRENT_LENS)).addStoryBoard("pylon", Ponders::pylon, CURRENTS);
        h.forComponents(ids(Stuff.PYLONS.get(PylonBlock.Size.BRASS), Stuff.PYLONS.get(PylonBlock.Size.STURDY))).addStoryBoard("blend", Ponders::blend, CURRENTS);
        h.forComponents(ids(Stuff.PYLONS.get(PylonBlock.Size.PORTAL))).addStoryBoard("portal", Ponders::portal, CURRENTS);
        h.forComponents(ids(Stuff.WELLSPRING, Stuff.VANES)).addStoryBoard("wellspring", Ponders::wellspring, CURRENTS);
        h.forComponents(ids(Stuff.SEEDER, Stuff.COLORED.values())).addStoryBoard("seeder", Ponders::seeder, CURRENTS);
        h.forComponents(ids(Stuff.RESONANT_ANDESITE, Stuff.RESONANT_COPPER, Stuff.RESONANT_BRASS, Stuff.AMETHYST_DUST, Stuff.LIQUID_AMETHYST_BUCKET)).addStoryBoard("resonate", Ponders::resonate, CURRENTS);
        h.forComponents(ids(Stuff.SPIRIT_LANTERN, Stuff.SPIRIT_CRYSTAL)).addStoryBoard("lantern", Ponders::lantern, MAGIC);
        h.forComponents(ids(Stuff.HELM_READER)).addStoryBoard("helm", Ponders::helm, MAGIC);
        h.forComponents(ids(Stuff.NEXUS.values(), Stuff.HEARTGLASS)).addStoryBoard("nexus", Ponders::nexus, CURRENTS);
        h.forComponents(ids(Stuff.PLATES.values())).addStoryBoard("plate", Ponders::plate, MAGIC);
        h.forComponents(ids(Stuff.COLLARS.values())).addStoryBoard("collar", Ponders::collar, MAGIC);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> h) {
        h.registerTag(MAGIC).addToIndex().item(Gyromancy.SINGING_STAND.get(), true, false).title("Gyromancy").description("Wands, runes and spell wheels").register();
        h.registerTag(CURRENTS).addToIndex().item(Stuff.CURRENT_LENS.get(), true, false).title("Currents").description("Finding, bending and making lines").register();
        var magic = h.addToTag(MAGIC);
        for (ResourceLocation id : ids(Gyromancy.SINGING_STAND, Gyromancy.WAND, Gyromancy.RUNE_CHISEL, Gyromancy.RUNE, Gyromancy.HUBS.values(), Gyromancy.READER, Stuff.SPIRIT_LANTERN, Stuff.HELM_READER,
                Stuff.PLATES.get(PlateItem.Grade.ETCHED), Stuff.COLLARS.get(CollarItem.Grade.BRASS)))
            magic.add(id);
        var currents = h.addToTag(CURRENTS);
        for (ResourceLocation id : ids(Stuff.CURRENT_LENS, Stuff.ANDESITE_COUPLING, Stuff.COPPER_COUPLING, Stuff.PYLONS.values(), Stuff.WELLSPRING, Stuff.SEEDER, Stuff.WARD_STONE, Stuff.NEXUS.values()))
            currents.add(id);
    }

    // ------------------------------------------------------------------ a stage

    private static final class Stage {
        final CreateSceneBuilder s;
        final SceneBuildingUtil u;

        Stage(SceneBuilder builder, SceneBuildingUtil util, String id, int size) {
            s = new CreateSceneBuilder(builder);
            u = util;
            s.title(id, id);
            s.addInstruction(scene -> scene.addElement(new Deferred.Lights()));
            s.configureBasePlate(0, 0, size);
            s.showBasePlate();
            s.idle(8);
        }

        static BlockPos at(int x, int y, int z) {
            return new BlockPos(x, y, z);
        }

        Selection sel(BlockPos... all) {
            Selection sum = u.select().position(all[0]);
            for (BlockPos p : all)
                sum = sum.add(u.select().position(p));
            return sum;
        }

        void show(BlockPos... all) {
            for (BlockPos p : all) {
                s.world().showSection(u.select().position(p), Direction.DOWN);
                s.idle(4);
            }
            s.idle(6);
        }

        /** The next sentence of the scene, beside a point. */
        void say(Vec3 at) {
            s.overlay().showText(90).text("...").pointAt(at).placeNearTarget().attachKeyFrame();
            s.idle(100);
        }

        void say(BlockPos p) {
            say(u.vector().blockSurface(p, Direction.WEST));
        }

        void use(BlockPos p, ItemLike item) {
            use(p, new ItemStack(item));
        }

        void use(BlockPos p, ItemStack item) {
            s.overlay().showControls(u.vector().topOf(p), Pointing.DOWN, 26).rightClick().withItem(item);
            s.idle(12);
        }

        void speed(float rpm, BlockPos... all) {
            s.world().setKineticSpeed(sel(all), rpm);
        }

        <T extends BlockEntity> void change(BlockPos p, Class<T> type, Consumer<T> how) {
            s.world().modifyBlockEntity(p, type, how);
        }

        void flow(BlockPos p, Current kind, BlockPos... from) {
            change(p, PylonBlockEntity.class, be -> be.pretend(kind, from));
        }

        void sparkle(Vec3 at, int color, int ticks) {
            s.effects().emitParticles(at, s.effects().simpleParticleEmitter(new GlowOptions(GlowOptions.Look.SPARK, color, 0.1F, 24), new Vec3(0, 0.06, 0)), 1.5F, ticks);
        }

        void end() {
            s.markAsFinished();
        }
    }

    private static ItemStack wand(Glyph... ring) {
        ItemStack w = WandItem.assemble(new WandParts(Handle.COPPER, Jewel.RESONANT, Gear.PLAIN));
        w.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, Arrays.asList(ring)));
        return w;
    }

    // ------------------------------------------------------------------ wands

    private static void cast(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "cast", 5);
        BlockPos target = Stage.at(3, 2, 1);
        t.show(Stage.at(3, 1, 1), target);
        Vec3 hand = u.vector().of(1, 2, 3.5);
        t.s.overlay().showControls(hand, Pointing.DOWN, 90).rightClick().withItem(wand(Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME));
        t.say(hand);
        for (int i = 0; i < 3; i++) {
            Vec3 a = hand, z = u.vector().centerOf(target);
            t.s.effects().emitParticles(a.lerp(z, 0.3 + i * 0.3), t.s.effects().simpleParticleEmitter(new GlowOptions(GlowOptions.Look.EMBER, 0xFF8A3C, 0.14F, 20), z.subtract(a).scale(0.05)), 4, 5);
            t.s.idle(5);
        }
        t.s.effects().indicateSuccess(target);
        t.say(hand);
        t.say(hand);
        t.say(hand);
        t.end();
    }

    private static final BlockPos STAND = new BlockPos(2, 2, 2), COG = new BlockPos(2, 1, 2), BIG = new BlockPos(3, 1, 3);

    private static Stage standStage(SceneBuilder b, SceneBuildingUtil u, String id) {
        Stage t = new Stage(b, u, id, 5);
        t.show(BIG, COG, STAND);
        return t;
    }

    private static void spin(Stage t, float rpm) {
        t.speed(rpm, STAND, COG);
        t.speed(-rpm / 2, BIG);
    }

    private static void whole(SingingStandBlockEntity be) {
        be.gear = new ItemStack(Gyromancy.GEARS.get(Gear.PLAIN).get());
        be.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.COPPER).get());
        be.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.RESONANT).get());
        be.tight = be.tightBefore = 1;
    }

    private static void ring(Stage t, boolean sunwise, Glyph... ring) {
        t.change(STAND, SingingStandBlockEntity.class, be -> be.gear.set(Gyromancy.RINGS.get(), be.gear.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY).with(sunwise, Arrays.asList(ring))));
    }

    private static void assemble(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = standStage(b, u, "stand_assemble");
        t.say(STAND);
        t.use(STAND, Gyromancy.GEARS.get(Gear.PLAIN));
        t.change(STAND, SingingStandBlockEntity.class, be -> be.gear = new ItemStack(Gyromancy.GEARS.get(Gear.PLAIN).get()));
        t.s.idle(18);
        t.use(STAND, Gyromancy.HANDLES.get(Handle.COPPER));
        t.change(STAND, SingingStandBlockEntity.class, be -> be.handle = new ItemStack(Gyromancy.HANDLES.get(Handle.COPPER).get()));
        t.s.idle(18);
        t.use(STAND, Gyromancy.JEWELS.get(Jewel.RESONANT));
        t.change(STAND, SingingStandBlockEntity.class, be -> be.jewel = new ItemStack(Gyromancy.JEWELS.get(Jewel.RESONANT).get()));
        t.say(STAND);
        spin(t, -32);
        t.s.effects().rotationDirectionIndicator(COG);
        t.say(STAND);
        t.s.overlay().showControls(u.vector().topOf(STAND), Pointing.DOWN, 40).rightClick();
        t.say(STAND);
        t.s.overlay().showControls(u.vector().topOf(STAND), Pointing.DOWN, 40).rightClick().whileSneaking();
        t.say(STAND);
        t.end();
    }

    private static void write(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = standStage(b, u, "stand_write");
        t.change(STAND, SingingStandBlockEntity.class, Ponders::whole);
        spin(t, -16);
        t.say(STAND.above());
        t.s.overlay().showControls(u.vector().topOf(STAND.above()), Pointing.DOWN, 60).rightClick().withItem(new ItemStack(Gyromancy.RUNE_CHISEL.get()));
        t.say(STAND.above());
        ring(t, true, Glyph.TOUCH);
        t.s.idle(15);
        ring(t, true, Glyph.TOUCH, Glyph.BOLT);
        t.s.idle(15);
        ring(t, true, Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME);
        t.say(STAND.above());
        ring(t, true, Glyph.TOUCH, Glyph.FLAME, Glyph.BOLT);
        t.say(STAND.above());
        ring(t, true, Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME);
        t.use(STAND.above(), RuneItem.of(Glyph.LONGER));
        ring(t, true, Glyph.TOUCH, Glyph.BOLT, Glyph.FLAME, Glyph.LONGER);
        t.say(STAND.above());
        spin(t, 16);
        t.s.effects().rotationDirectionIndicator(COG);
        ring(t, false, Glyph.SELF, Glyph.AREA, Glyph.FROST);
        t.say(STAND.above());
        t.change(STAND, SingingStandBlockEntity.class, be -> {
            be.gear = be.handle = be.jewel = ItemStack.EMPTY;
            be.tight = be.tightBefore = 0;
            be.other = RuneItem.of(Glyph.GROW).copyWithCount(16);
        });
        t.say(STAND.above());
        t.end();
    }

    private static void sing(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = standStage(b, u, "stand_sing");
        BlockPos pylon = Stage.at(0, 1, 3);
        t.show(pylon);
        t.flow(pylon, Current.DEEP);
        t.change(STAND, SingingStandBlockEntity.class, be -> {
            be.other = new ItemStack(Items.AMETHYST_SHARD, 8);
            be.heard = Braid.of(Current.DEEP);
        });
        t.say(pylon);
        spin(t, -16);
        t.say(STAND);
        t.change(STAND, SingingStandBlockEntity.class, be -> be.other = new ItemStack(Stuff.RESONANT_CRYSTAL.get(), 8));
        t.s.effects().indicateSuccess(STAND);
        t.s.idle(20);
        spin(t, -48);
        t.say(STAND);
        t.change(STAND, SingingStandBlockEntity.class, be -> be.other = new ItemStack(Stuff.RADIANT_CRYSTAL.get(), 8));
        t.s.effects().indicateSuccess(STAND);
        t.flow(pylon, Current.SKY);
        t.change(STAND, SingingStandBlockEntity.class, be -> be.heard = Braid.of(Current.SKY));
        t.s.idle(20);
        spin(t, -16);
        t.say(STAND);
        t.change(STAND, SingingStandBlockEntity.class, be -> be.other = new ItemStack(Stuff.SOVEREIGN_CRYSTAL.get(), 8));
        t.s.effects().indicateSuccess(STAND);
        spin(t, -32);
        t.say(STAND);
        t.end();
    }

    // ------------------------------------------------------------------ wheels

    private static final BlockPos HUB = new BlockPos(2, 3, 2), READER = new BlockPos(2, 5, 2);
    private static final BlockPos[] AXLE = {new BlockPos(2, 3, 2), new BlockPos(2, 3, 3), new BlockPos(2, 3, 4)};

    private static Stage wheelStage(SceneBuilder b, SceneBuildingUtil u, String id) {
        Stage t = new Stage(b, u, id, 5);
        t.s.scaleSceneView(0.85F);
        t.show(Stage.at(2, 1, 3), Stage.at(2, 2, 3), AXLE[1], AXLE[2], HUB);
        return t;
    }

    private static void wheel(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = wheelStage(b, u, "wheel_build");
        t.say(HUB);
        for (Glyph g : new Glyph[] {Glyph.SELF, Glyph.AREA, Glyph.GROW}) {
            t.use(HUB, RuneItem.of(g));
            t.change(HUB, SpellHubBlockEntity.class, be -> be.place(g));
            t.s.idle(16);
        }
        t.say(HUB);
        t.show(READER);
        t.speed(-16, AXLE);
        t.say(READER);
        t.sparkle(u.vector().topOf(READER), 0x7CE08A, 50);
        t.speed(-48, AXLE);
        t.say(READER);
        t.end();
    }

    private static void turn(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = wheelStage(b, u, "wheel_turn");
        t.change(HUB, SpellHubBlockEntity.class, be -> List.of(Glyph.SELF, Glyph.AREA, Glyph.YIELD).forEach(be::place));
        t.show(READER);
        t.speed(-16, AXLE);
        t.s.effects().rotationDirectionIndicator(AXLE[2]);
        t.say(HUB);
        t.speed(16, AXLE);
        t.s.effects().rotationDirectionIndicator(AXLE[2]);
        t.say(HUB);
        t.say(HUB);
        t.show(Stage.at(4, 1, 1));
        t.say(READER);
        t.end();
    }

    // ------------------------------------------------------------------ currents

    private static void coupling(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "coupling", 7);
        BlockPos a = Stage.at(1, 1, 5), z = Stage.at(6, 1, 0), c = Stage.at(3, 1, 2);
        t.show(a, z);
        t.flow(a, Current.DEEP);
        t.flow(z, Current.DEEP, a);
        t.say(u.vector().of(3.5, 2, 3.5));
        t.show(c, Stage.at(4, 1, 2), Stage.at(5, 1, 2));
        t.change(c, dev.gyromancy.block.CouplingBlockEntity.class, be -> be.pretend(Braid.of(Current.DEEP), new Vec3(3.1, 2.3, 3.4)));
        t.speed(-16, c, Stage.at(4, 1, 2), Stage.at(5, 1, 2));
        t.s.effects().rotationSpeedIndicator(Stage.at(5, 1, 2));
        t.say(c);
        t.say(c);
        t.use(c, Stuff.COLORED.get(Current.DEEP));
        t.change(c, dev.gyromancy.block.CouplingBlockEntity.class, be -> be.tint = Current.DEEP);
        t.say(c);
        t.end();
    }

    private static void copper(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "copper_coupling", 9);
        t.s.scaleSceneView(0.8F);
        BlockPos a = Stage.at(0, 1, 7), z = Stage.at(8, 1, 1), in = Stage.at(2, 1, 5), out = Stage.at(6, 1, 3);
        t.show(a, z);
        t.flow(a, Current.WIND);
        t.flow(z, Current.WIND, a);
        t.show(in, Stage.at(2, 1, 6), Stage.at(2, 1, 7));
        t.change(in, dev.gyromancy.block.CouplingBlockEntity.class, be -> be.pretend(Braid.of(Current.WIND), new Vec3(2.4, 2.2, 5.6)));
        t.speed(32, in, Stage.at(2, 1, 6), Stage.at(2, 1, 7));
        t.say(in);
        t.s.overlay().showControls(u.vector().blockSurface(in, Direction.NORTH), Pointing.RIGHT, 50).rightClick().withItem(WRENCH);
        t.say(in);
        t.show(out, Stage.at(6, 1, 4), Stage.at(6, 1, 5));
        t.change(out, dev.gyromancy.block.CouplingBlockEntity.class, be -> be.pretend(Braid.of(Current.WIND), new Vec3(6.4, 2.2, 2.7)));
        t.speed(32, out, Stage.at(6, 1, 4), Stage.at(6, 1, 5));
        t.s.effects().rotationSpeedIndicator(Stage.at(6, 1, 5));
        t.say(out);
        t.end();
    }

    private static void pylon(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "pylon", 9);
        t.s.scaleSceneView(0.8F);
        BlockPos p = Stage.at(1, 1, 7), q = Stage.at(4, 1, 2), r = Stage.at(7, 1, 6);
        t.show(p);
        t.flow(p, Current.TIDE);
        t.say(p);
        t.show(q);
        t.use(p, WRENCH);
        t.s.idle(16);
        t.use(q, WRENCH);
        t.flow(q, Current.TIDE, p);
        t.say(q);
        t.show(r);
        t.flow(r, Current.TIDE, q);
        t.say(r);
        t.say(r);
        t.end();
    }

    private static void blend(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "blend", 7);
        BlockPos p = Stage.at(1, 1, 5), q = Stage.at(5, 1, 5), r = Stage.at(3, 1, 2);
        t.show(p, q, r);
        t.flow(p, Current.TIDE);
        t.flow(q, Current.EMBER);
        t.flow(r, Current.STEAM, p, q);
        t.say(r);
        t.show(r.above());
        t.s.world().modifyBlock(r, s -> s.setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING), false);
        t.say(r.above());
        t.say(r);
        t.end();
    }

    private static void portal(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "portal", 7);
        BlockPos p = Stage.at(3, 1, 3), ward = Stage.at(5, 1, 1);
        t.s.world().setBlocks(u.select().fromTo(0, 0, 0, 6, 0, 6), Blocks.GRASS_BLOCK.defaultBlockState(), false);
        t.show(p);
        t.flow(p, Current.EMBER);
        t.use(p, WRENCH);
        t.say(p);
        t.show(ward);
        t.sparkle(u.vector().topOf(ward), 0xFF8A3C, 90);
        t.say(ward);
        t.say(p);
        t.end();
    }

    private static void wellspring(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "wellspring", 7);
        t.s.scaleSceneView(0.85F);
        BlockPos bearing = Stage.at(3, 1, 3), core = Stage.at(3, 2, 3), top = Stage.at(3, 5, 3);
        t.show(bearing);
        ElementLink<WorldSectionElement> wheel = t.s.world().showIndependentSection(u.select().fromTo(1, 2, 1, 5, 2, 5), Direction.DOWN);
        t.s.idle(12);
        t.say(core);
        t.speed(16, bearing);
        t.s.world().rotateBearing(bearing, 360 * 6, 600);
        t.s.world().rotateSection(wheel, 0, 360 * 6, 0, 600);
        t.s.idle(20);
        t.show(top);
        t.flow(top, Current.TIDE, bearing);
        t.say(top);
        t.say(core);
        t.use(core, Stuff.COLORED.get(Current.TIDE));
        t.say(core);
        t.end();
    }

    private static void seeder(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "seeder", 5);
        BlockPos p = Stage.at(0, 1, 2), seed = Stage.at(1, 1, 2), stone = Stage.at(2, 1, 2), second = Stage.at(3, 1, 2), third = Stage.at(4, 1, 2);
        t.show(p, seed, stone, second, third);
        t.flow(p, Current.DEEP);
        t.sparkle(u.vector().centerOf(stone).add(0, 0.6, 0), 0xC79BFF, 60);
        t.say(seed);
        for (BlockPos q : new BlockPos[] {stone, second, third}) {
            t.s.world().setBlock(q, Blocks.BUDDING_AMETHYST.defaultBlockState(), true);
            t.s.idle(14);
        }
        t.s.world().setBlock(stone.above(), Blocks.LARGE_AMETHYST_BUD.defaultBlockState(), false);
        t.s.world().showSection(t.sel(stone.above()), Direction.DOWN);
        t.s.idle(20);
        t.s.world().setBlock(stone.above(), Blocks.AMETHYST_CLUSTER.defaultBlockState(), true);
        t.say(stone);
        t.sparkle(u.vector().centerOf(second).add(0, 0.6, 0), Current.DEEP.color, 90);
        t.sparkle(u.vector().centerOf(second).add(0, 0.6, 0), 0xFFFFFF, 40);
        t.say(second);
        t.s.world().destroyBlock(stone.above());
        t.s.world().createItemEntity(u.vector().centerOf(stone.above()), u.vector().of(0.05, 0.2, 0), new ItemStack(Stuff.COLORED.get(Current.DEEP).get()));
        t.say(stone);
        t.end();
    }

    private static void resonate(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "resonate", 5);
        BlockPos fan = Stage.at(0, 1, 2), gem = Stage.at(1, 1, 2), depot = Stage.at(3, 1, 2);
        t.show(fan, Stage.at(0, 1, 3), gem, depot);
        t.speed(64, fan, Stage.at(0, 1, 3));
        t.s.effects().emitParticles(u.vector().blockSurface(gem, Direction.EAST), t.s.effects().particleEmitterWithinBlockSpace(new GlowOptions(GlowOptions.Look.SHARD, 0xC79BFF, 0.07F, 26), new Vec3(0.09, 0, 0)), 1.5F, 280);
        t.say(gem);
        t.s.world().createItemOnBeltLike(depot, Direction.NORTH, com.simibubi.create.AllItems.ANDESITE_ALLOY.asStack());
        t.s.idle(40);
        t.change(depot, com.simibubi.create.content.logistics.depot.DepotBlockEntity.class, be -> be.setHeldItem(new ItemStack(Stuff.RESONANT_ANDESITE.get())));
        t.s.effects().indicateSuccess(depot);
        t.say(depot);
        t.s.overlay().showControls(u.vector().topOf(depot), Pointing.DOWN, 70).withItem(new ItemStack(Stuff.RESONANT_COPPER.get()));
        t.say(depot);
        t.end();
    }

    // ------------------------------------------------------------------ late magic

    private static void lantern(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "lantern", 7);
        BlockPos home = Stage.at(3, 1, 3), line = Stage.at(3, 1, 6);
        t.s.world().showSection(u.select().fromTo(0, 1, 0, 1, 2, 6).add(u.select().fromTo(5, 1, 0, 6, 2, 6)), Direction.DOWN);
        t.s.idle(10);
        t.show(home, line);
        t.flow(line, Current.VERDANT);
        ItemStack spirit = new ItemStack(Stuff.SPIRIT_CRYSTAL.get());
        spirit.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, List.of(Glyph.SELF, Glyph.AREA, Glyph.GROW)));
        t.use(home, spirit);
        t.change(home, SpiritLanternBlock.Entity.class, be -> be.spirits.set(0, spirit.copy()));
        t.say(home);
        ItemStack second = new ItemStack(Stuff.SPIRIT_CRYSTAL.get());
        second.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, List.of(Glyph.TOUCH, Glyph.LIGHT)));
        t.change(home, SpiritLanternBlock.Entity.class, be -> be.spirits.set(1, second));
        for (int[] c : new int[][] {{1, 2}, {5, 4}, {0, 4}}) {
            BlockPos crop = Stage.at(c[0], 2, c[1]);
            t.change(home, SpiritLanternBlock.Entity.class, be -> {
                be.goal[0] = Vec3.atCenterOf(crop).add(0, 0.8, 0);
                be.left[0] = be.getLevel().getGameTime();
            });
            t.s.idle(16);
            t.s.world().modifyBlock(crop, s -> s.setValue(CropBlock.AGE, 7), true);
            t.s.idle(40);
        }
        t.say(home);
        t.say(line);
        t.end();
    }

    private static void helm(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "helm", 7);
        BlockPos helm = Stage.at(2, 3, 3);
        ElementLink<WorldSectionElement> ship = t.s.world().showIndependentSection(u.select().fromTo(1, 2, 2, 5, 3, 4), Direction.DOWN);
        t.s.idle(15);
        t.use(helm, RuneItem.of(Glyph.SELF));
        t.change(helm, HelmReaderBlock.Entity.class, be -> be.runes.addAll(List.of(Glyph.SELF, Glyph.LONGER, Glyph.SHIELD)));
        t.say(helm);
        t.s.world().moveSection(ship, u.vector().of(0, 1.5, 0), 100);
        t.sparkle(u.vector().of(1.5, 4, 3.5), 0x7FD0FF, 90);
        t.say(helm.above());
        t.say(helm.above());
        t.end();
    }

    private static void nexus(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "nexus", 9);
        t.s.scaleSceneView(0.8F);
        BlockPos core = Stage.at(4, 1, 4);
        t.show(core);
        BlockPos[] around = {Stage.at(4, 1, 0), Stage.at(8, 1, 2), Stage.at(8, 1, 6), Stage.at(4, 1, 8), Stage.at(0, 1, 6), Stage.at(0, 1, 2)};
        for (int i = 0; i < 6; i++) {
            Current c = Current.PURE[i];
            t.show(around[i]);
            t.flow(around[i], c);
            t.change(core, NexusBlock.Entity.class, be -> be.joined = be.joined.with(Braid.of(c)));
        }
        t.s.effects().indicateSuccess(core);
        t.say(core);
        t.say(core);
        t.use(core, Stuff.SOVEREIGN_CRYSTAL);
        t.change(core, NexusBlock.Entity.class, be -> be.growing = 200);
        t.say(core);
        t.end();
    }

    private static void plate(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "plate", 5);
        BlockPos table = Stage.at(2, 1, 2);
        ItemStack plate = new ItemStack(Stuff.PLATES.get(PlateItem.Grade.ETCHED).get());
        plate.set(Gyromancy.RINGS.get(), Rings.EMPTY.with(true, List.of(Glyph.TOUCH, Glyph.FLAME, Glyph.PUSH)));
        Vec3 hand = u.vector().of(2.5, 3, 2.5);
        t.s.overlay().showControls(hand, Pointing.DOWN, 60).withItem(plate);
        t.say(hand);
        t.s.overlay().showControls(hand, Pointing.DOWN, 60).rightClick().withItem(plate);
        t.say(hand);
        t.show(table);
        t.use(table, plate);
        t.s.idle(18);
        t.use(table, Items.IRON_CHESTPLATE);
        t.s.idle(18);
        t.use(table, Stuff.AMETHYST_DUST);
        t.say(table);
        t.end();
    }

    private static void collar(SceneBuilder b, SceneBuildingUtil u) {
        Stage t = new Stage(b, u, "collar", 5);
        t.show(BIG, COG, STAND);
        t.speed(32, STAND, COG);
        t.speed(-16, BIG);
        t.use(STAND, Stuff.COLLARS.get(CollarItem.Grade.BRASS));
        t.sparkle(u.vector().topOf(STAND), 0xFFD27A, 80);
        t.say(STAND);
        t.say(STAND);
        t.end();
    }
}
