package dev.gyromancy;

import static dev.gyromancy.Gyromancy.BLOCKS;
import static dev.gyromancy.Gyromancy.BLOCK_ENTITIES;
import static dev.gyromancy.Gyromancy.COMPONENTS;
import static dev.gyromancy.Gyromancy.ENTITIES;
import static dev.gyromancy.Gyromancy.ID;
import static dev.gyromancy.Gyromancy.ITEMS;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import dev.gyromancy.block.CouplingBlock;
import dev.gyromancy.block.CouplingBlockEntity;
import dev.gyromancy.block.HelmReaderBlock;
import dev.gyromancy.block.KeeperSeatBlock;
import dev.gyromancy.block.NexusBlock;
import dev.gyromancy.block.PylonBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.SeederBlock;
import dev.gyromancy.block.SkyBeaconBlock;
import dev.gyromancy.block.SpiritLanternBlock;
import dev.gyromancy.block.StandingStoneBlock;
import dev.gyromancy.block.WardStoneBlock;
import dev.gyromancy.block.WellspringBlock;
import dev.gyromancy.entity.Grazer;
import dev.gyromancy.entity.Hollow;
import dev.gyromancy.entity.Keeper;
import dev.gyromancy.entity.Sentinel;
import dev.gyromancy.item.CarouselItem;
import dev.gyromancy.item.ChargePackItem;
import dev.gyromancy.item.CollarItem;
import dev.gyromancy.item.ColoredAmethyst;
import dev.gyromancy.item.CrystalItem;
import dev.gyromancy.item.HaloItem;
import dev.gyromancy.item.LensItem;
import dev.gyromancy.item.PlateItem;
import dev.gyromancy.item.PlatingRecipe;
import dev.gyromancy.item.Resonating;
import dev.gyromancy.item.RuneStampItem;
import dev.gyromancy.item.SpiritCrystalItem;
import dev.gyromancy.world.ColoredHarvest;
import dev.gyromancy.world.Current;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Everything beyond wands and spell wheels: materials, currents, the workshop, the world and its creatures. */
public final class Stuff {
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);
    private static final DeferredRegister<FanProcessingType> FANS = DeferredRegister.create(CreateRegistries.FAN_PROCESSING_TYPE, ID);

    /** Everything in the order of the creative tab. */
    public static final List<Supplier<? extends Item>> SHOWN = new ArrayList<>();

    // ------------------------------------------------------------------ what items remember

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> FLUID = COMPONENTS.registerComponentType("fluid",
            b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));
    /** The wands that wait in a carousel. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ItemStack>>> STORED = COMPONENTS.registerComponentType("stored_wands",
            b -> b.persistent(ItemStack.CODEC.listOf()).networkSynchronized(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list())).cacheEncoding());
    /** The plate that was fixed on armor or a tool. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PlateItem.Fixed>> PLATE = COMPONENTS.registerComponentType("plate",
            b -> b.persistent(PlateItem.Fixed.CODEC).networkSynchronized(PlateItem.Fixed.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PlateItem.Trigger>> TRIGGER = COMPONENTS.registerComponentType("trigger",
            b -> b.persistent(PlateItem.Trigger.CODEC).networkSynchronized(PlateItem.Trigger.STREAM_CODEC));
    /** The color of the jewel of a wand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Current>> TINT = COMPONENTS.registerComponentType("tint",
            b -> b.persistent(Current.CODEC).networkSynchronized(net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs.enumCodec(Current.class)));

    // ------------------------------------------------------------------ materials

    private static <T extends Item> DeferredItem<T> item(String name, Function<Item.Properties, T> make, Item.Properties properties) {
        DeferredItem<T> item = ITEMS.registerItem(name, make, properties);
        SHOWN.add(item);
        return item;
    }

    private static DeferredItem<Item> plain(String name) {
        return item(name, Item::new, new Item.Properties());
    }

    public static final DeferredItem<LensItem> CURRENT_LENS = item("current_lens", LensItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> AMETHYST_DUST = plain("amethyst_dust");
    public static final Map<Current, DeferredItem<ColoredAmethyst>> COLORED = new EnumMap<>(Current.class);

    static {
        for (Current c : Current.PURE)
            COLORED.put(c, item(c.getSerializedName() + "_amethyst", p -> new ColoredAmethyst(c, p), new Item.Properties()));
    }

    public static final DeferredItem<CrystalItem> RESONANT_CRYSTAL = item("resonant_crystal", p -> new CrystalItem(1000, p), new Item.Properties().stacksTo(16));
    public static final DeferredItem<CrystalItem> RADIANT_CRYSTAL = item("radiant_crystal", p -> new CrystalItem(5000, p), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<CrystalItem> SOVEREIGN_CRYSTAL = item("sovereign_crystal", p -> new CrystalItem(25000, p), new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
    public static final DeferredItem<Item> RESONANT_ANDESITE = plain("resonant_andesite"), RESONANT_COPPER = plain("resonant_copper"), RESONANT_BRASS = plain("resonant_brass"),
            RESONANT_MECHANISM = plain("resonant_mechanism"), RESONANT_STURDY_SHEET = plain("resonant_sturdy_sheet");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_MECHANISM = ITEMS.registerItem("incomplete_resonant_mechanism", SequencedAssemblyItem::new, new Item.Properties());
    public static final DeferredItem<Item> HEARTGLASS = item("heartglass", Item::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    // ------------------------------------------------------------------ liquid amethyst

    public static final DeferredHolder<FluidType, FluidType> LIQUID_AMETHYST_TYPE = FLUID_TYPES.register("liquid_amethyst",
            () -> new FluidType(FluidType.Properties.create().descriptionId("block.gyromancy.liquid_amethyst").lightLevel(8).density(1400).viscosity(2000)));
    public static final DeferredHolder<Fluid, FlowingFluid> LIQUID_AMETHYST = FLUIDS.register("liquid_amethyst", () -> new BaseFlowingFluid.Source(liquid()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_LIQUID_AMETHYST = FLUIDS.register("flowing_liquid_amethyst", () -> new BaseFlowingFluid.Flowing(liquid()));
    public static final DeferredBlock<LiquidBlock> LIQUID_AMETHYST_BLOCK = BLOCKS.registerBlock("liquid_amethyst", p -> new LiquidBlock(LIQUID_AMETHYST.get(), p),
            Properties.of().mapColor(MapColor.COLOR_PURPLE).replaceable().noCollission().strength(100).pushReaction(PushReaction.DESTROY).noLootTable().liquid().lightLevel(s -> 8));
    public static final DeferredItem<BucketItem> LIQUID_AMETHYST_BUCKET = item("liquid_amethyst_bucket", p -> new BucketItem(LIQUID_AMETHYST.get(), p),
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));

    private static BaseFlowingFluid.Properties liquid() {
        return new BaseFlowingFluid.Properties(LIQUID_AMETHYST_TYPE, LIQUID_AMETHYST, FLOWING_LIQUID_AMETHYST).bucket(LIQUID_AMETHYST_BUCKET).block(LIQUID_AMETHYST_BLOCK)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(15);
    }

    // ------------------------------------------------------------------ blocks

    private static <T extends Block> DeferredBlock<T> block(String name, Function<Properties, T> make, Properties properties) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, make, properties);
        SHOWN.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static Properties wood() {
        return Properties.of().mapColor(MapColor.WOOD).strength(1.5F, 6).sound(SoundType.WOOD).noOcclusion();
    }

    private static Properties metal(SoundType sound) {
        return Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6).sound(sound).noOcclusion();
    }

    public static final DeferredBlock<CouplingBlock> ANDESITE_COUPLING = block("andesite_coupling", p -> new CouplingBlock(false, p), wood());
    public static final DeferredBlock<CouplingBlock> COPPER_COUPLING = block("copper_coupling", p -> new CouplingBlock(true, p), wood());
    public static final Map<PylonBlock.Size, DeferredBlock<PylonBlock>> PYLONS = new EnumMap<>(PylonBlock.Size.class);
    public static final DeferredBlock<WellspringBlock> WELLSPRING;
    public static final List<DeferredBlock<WellspringBlock.Vane>> VANES = new ArrayList<>();

    static {
        for (PylonBlock.Size size : PylonBlock.Size.values())
            PYLONS.put(size, block(size.name().toLowerCase(Locale.ROOT) + "_pylon", p -> new PylonBlock(size, p), metal(SoundType.AMETHYST).lightLevel(s -> 7)));
        WELLSPRING = block("wellspring_core", WellspringBlock::new, metal(SoundType.AMETHYST).lightLevel(s -> 9));
        String[] names = {"andesite", "copper", "brass", "sturdy"};
        for (int i = 0; i < names.length; i++) {
            int grade = i;
            VANES.add(block(names[i] + "_vane", p -> new WellspringBlock.Vane(grade, p), metal(SoundType.COPPER)));
        }
    }

    public static final DeferredBlock<SeederBlock> SEEDER = block("seeder", SeederBlock::new, wood());
    public static final DeferredBlock<WardStoneBlock> WARD_STONE = block("ward_stone", WardStoneBlock::new, Properties.of().mapColor(MapColor.STONE).strength(3, 1200).noOcclusion().lightLevel(s -> 5));
    public static final DeferredBlock<HelmReaderBlock> HELM_READER = block("helm_reader", HelmReaderBlock::new, metal(SoundType.NETHERITE_BLOCK));
    public static final DeferredBlock<SpiritLanternBlock> SPIRIT_LANTERN = block("spirit_lantern", SpiritLanternBlock::new, metal(SoundType.LANTERN).lightLevel(s -> 13));
    public static final Map<NexusBlock.Size, DeferredBlock<NexusBlock>> NEXUS = new EnumMap<>(NexusBlock.Size.class);

    static {
        for (NexusBlock.Size size : NexusBlock.Size.values())
            NEXUS.put(size, block(size.id, p -> new NexusBlock(size, p), metal(SoundType.AMETHYST).strength(3 + size.ordinal(), 1200).lightLevel(s -> 9 + 3 * size.ordinal())));
    }

    public static final DeferredBlock<Block> SCORCHED_GROUND = block("scorched_ground", Block::new, Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6F).sound(SoundType.NETHERRACK).lightLevel(s -> 5));
    public static final DeferredBlock<Block> PALE_GROUND = block("pale_ground", Block::new, Properties.of().mapColor(MapColor.QUARTZ).strength(0.6F).sound(SoundType.SAND));
    public static final DeferredBlock<StandingStoneBlock> STANDING_STONE = block("standing_stone", StandingStoneBlock::new,
            Properties.of().mapColor(MapColor.DEEPSLATE).strength(3, 9).sound(SoundType.DEEPSLATE).noOcclusion().lightLevel(s -> 6).requiresCorrectToolForDrops());
    public static final DeferredBlock<SkyBeaconBlock> SKY_BEACON = block("sky_beacon", SkyBeaconBlock::new, metal(SoundType.AMETHYST).lightLevel(s -> 12));
    public static final DeferredBlock<KeeperSeatBlock> KEEPER_SEAT = block("keeper_seat", KeeperSeatBlock::new, metal(SoundType.AMETHYST).strength(-1, 3600000).lightLevel(s -> 9).noLootTable());

    // ------------------------------------------------------------------ block entities

    private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> entity(String name, BlockEntityType.BlockEntitySupplier<T> make, Supplier<Block[]> blocks) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(make, blocks.get()).build(null));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CouplingBlockEntity>> COUPLING_ENTITY =
            entity("coupling", CouplingBlockEntity::new, () -> new Block[] {ANDESITE_COUPLING.get(), COPPER_COUPLING.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PylonBlockEntity>> PYLON_ENTITY =
            entity("pylon", PylonBlockEntity::new, () -> PYLONS.values().stream().map(DeferredBlock::get).toArray(Block[]::new));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeederBlock.Entity>> SEEDER_ENTITY = entity("seeder", SeederBlock.Entity::new, () -> new Block[] {SEEDER.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WardStoneBlock.Entity>> WARD_STONE_ENTITY =
            entity("ward_stone", WardStoneBlock.Entity::new, () -> new Block[] {WARD_STONE.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HelmReaderBlock.Entity>> HELM_READER_ENTITY =
            entity("helm_reader", HelmReaderBlock.Entity::new, () -> new Block[] {HELM_READER.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritLanternBlock.Entity>> SPIRIT_LANTERN_ENTITY =
            entity("spirit_lantern", SpiritLanternBlock.Entity::new, () -> new Block[] {SPIRIT_LANTERN.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NexusBlock.Entity>> NEXUS_ENTITY = entity("nexus_core", NexusBlock.Entity::new, () -> NEXUS.values().stream().map(DeferredBlock::get).toArray(Block[]::new));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StandingStoneBlock.Entity>> STANDING_STONE_ENTITY =
            entity("standing_stone", StandingStoneBlock.Entity::new, () -> new Block[] {STANDING_STONE.get()});
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SkyBeaconBlock.Entity>> SKY_BEACON_ENTITY =
            entity("sky_beacon", SkyBeaconBlock.Entity::new, () -> new Block[] {SKY_BEACON.get()});

    // ------------------------------------------------------------------ tools and the workshop

    public static final DeferredItem<ChargePackItem> CHARGE_PACK = item("charge_pack", ChargePackItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<RuneStampItem> RUNE_STAMP = item("rune_stamp", RuneStampItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<CarouselItem> PRECISION_CAROUSEL = item("precision_carousel", p -> new CarouselItem(4, p), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<CarouselItem> STURDY_CAROUSEL = item("sturdy_carousel", p -> new CarouselItem(8, p), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Map<PlateItem.Grade, DeferredItem<PlateItem>> PLATES = new EnumMap<>(PlateItem.Grade.class);
    public static final Map<CollarItem.Grade, DeferredItem<CollarItem>> COLLARS = new EnumMap<>(CollarItem.Grade.class);

    static {
        for (PlateItem.Grade g : PlateItem.Grade.values())
            PLATES.put(g, item(g.getSerializedName() + "_plate", p -> new PlateItem(g, p), new Item.Properties().stacksTo(16)));
        for (CollarItem.Grade g : CollarItem.Grade.values())
            COLLARS.put(g, item(g.name().toLowerCase(Locale.ROOT) + "_collar", p -> new CollarItem(g, p), new Item.Properties().stacksTo(16)));
    }

    public static final DeferredItem<SpiritCrystalItem> SPIRIT_CRYSTAL = item("spirit_crystal", SpiritCrystalItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HaloItem> KEEPER_HALO = item("keeper_halo", HaloItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PlatingRecipe>> PLATING = RECIPES.register("plating", PlatingRecipe.Serializer::new);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CarouselItem.Recipe>> CAROUSEL_RECIPE = RECIPES.register("carousel", CarouselItem.Recipe.Serializer::new);
    public static final DeferredHolder<FanProcessingType, Resonating> RESONATING = FANS.register("resonating", Resonating::new);

    static {
        LOOT.register("colored_amethyst", () -> ColoredHarvest.CODEC);
    }

    // ------------------------------------------------------------------ creatures

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> creature(String name, EntityType.EntityFactory<T> make, MobCategory category, float width, float height) {
        return ENTITIES.register(name, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(make, category).sized(width, height).clientTrackingRange(10);
            return (category == MobCategory.MONSTER ? b.fireImmune() : b).build(name);
        });
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Grazer>> GRAZER = creature("crystal_grazer", Grazer::new, MobCategory.CREATURE, 1.1F, 1.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Hollow>> HOLLOW = creature("hollow", Hollow::new, MobCategory.MONSTER, 0.7F, 2.1F);
    public static final DeferredHolder<EntityType<?>, EntityType<Sentinel>> SENTINEL = creature("glyph_sentinel", Sentinel::new, MobCategory.MONSTER, 1, 2.4F);
    public static final DeferredHolder<EntityType<?>, EntityType<Keeper>> KEEPER = creature("keeper", Keeper::new, MobCategory.MONSTER, 3.4F, 5);

    static {
        item("crystal_grazer_spawn_egg", p -> new DeferredSpawnEggItem(GRAZER, 0x6B5A78, 0xC79BFF, p), new Item.Properties());
        item("hollow_spawn_egg", p -> new DeferredSpawnEggItem(HOLLOW, 0x1E1628, 0xFF7A3C, p), new Item.Properties());
        item("glyph_sentinel_spawn_egg", p -> new DeferredSpawnEggItem(SENTINEL, 0x7C7F86, 0xFFD27A, p), new Item.Properties());
    }

    // ------------------------------------------------------------------ what blocks and players remember

    /** The collar around a machine. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CollarItem.Grade>> COLLAR = Gyromancy.ATTACHMENTS.register("collar",
            () -> AttachmentType.builder(() -> CollarItem.Grade.BRASS).serialize(CollarItem.Grade.CODEC).build());
    /** What a player chose for the Keeper: 0 nothing yet, 1 freed, 2 slain. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> KEEPER_FATE = Gyromancy.ATTACHMENTS.register("keeper_fate",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    static void register(IEventBus bus) {
        for (DeferredRegister<?> r : new DeferredRegister<?>[] {FLUID_TYPES, FLUIDS, RECIPES, LOOT, FANS})
            r.register(bus);
    }

    private Stuff() {}
}
