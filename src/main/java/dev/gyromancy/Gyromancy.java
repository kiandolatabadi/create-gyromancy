package dev.gyromancy;

import com.mojang.serialization.Codec;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import dev.gyromancy.block.HelmReaderBlock;
import dev.gyromancy.block.MoteLightBlock;
import dev.gyromancy.block.PylonBlockEntity;
import dev.gyromancy.block.ReaderBlock;
import dev.gyromancy.block.ReaderBlockEntity;
import dev.gyromancy.block.SingingStandBlock;
import dev.gyromancy.block.SingingStandBlockEntity;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.block.SpellHubBlockEntity;
import dev.gyromancy.block.VeiledBlock;
import dev.gyromancy.block.WardGlassBlock;
import dev.gyromancy.block.WellspringBlock;
import dev.gyromancy.entity.Grazer;
import dev.gyromancy.entity.Hollow;
import dev.gyromancy.entity.Keeper;
import dev.gyromancy.entity.Sentinel;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Journal;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Unlocks;
import dev.gyromancy.item.ChargePackItem;
import dev.gyromancy.item.Collars;
import dev.gyromancy.item.Plates;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Feats;
import dev.gyromancy.spell.HeldBreath;
import dev.gyromancy.spell.Later;
import dev.gyromancy.spell.LegendEntity;
import dev.gyromancy.spell.Rulebook;
import dev.gyromancy.spell.Rules;
import dev.gyromancy.spell.Sharing;
import dev.gyromancy.spell.SpectralDragon;
import dev.gyromancy.spell.SpellBolt;
import dev.gyromancy.spell.SpellZone;
import dev.gyromancy.spell.Timeline;
import dev.gyromancy.wand.GrimoireItem;
import dev.gyromancy.wand.PartItem;
import dev.gyromancy.wand.Rings;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import dev.gyromancy.world.Breath;
import dev.gyromancy.world.Currents;
import dev.gyromancy.world.Guide;
import dev.gyromancy.world.Land;
import dev.gyromancy.world.Lens;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Create: Gyromancy. Entry point: registers everything the mod adds. */
@Mod(Gyromancy.ID)
public final class Gyromancy {
    public static final String ID = "gyromancy";

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    // ------------------------------------------------------------------ what a wand remembers

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE = COMPONENTS.registerComponentType("charge",
            b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> NEXT = COMPONENTS.registerComponentType("next_spell",
            b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WandParts>> PARTS = COMPONENTS.registerComponentType("wand_parts",
            b -> b.persistent(WandParts.CODEC).networkSynchronized(WandParts.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Rings>> RINGS = COMPONENTS.registerComponentType("rings",
            b -> b.persistent(Rings.CODEC).networkSynchronized(Rings.STREAM_CODEC));

    /** The glyph carved in a rune. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Glyph>> GLYPH = COMPONENTS.registerComponentType("glyph",
            b -> b.persistent(Glyph.CODEC).networkSynchronized(Glyph.STREAM_CODEC));

    // ------------------------------------------------------------------ items

    public static final DeferredItem<WandItem> WAND = ITEMS.registerItem("wand", WandItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<GrimoireItem> GRIMOIRE = ITEMS.registerItem("grimoire", GrimoireItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BLANK_RUNE = ITEMS.registerSimpleItem("blank_rune");
    public static final DeferredItem<RuneItem> RUNE = ITEMS.registerItem("rune", RuneItem::new, new Item.Properties());
    public static final DeferredItem<Item> RUNE_CHISEL = ITEMS.registerSimpleItem("rune_chisel", new Item.Properties().durability(256));
    public static final Map<Handle, DeferredItem<PartItem>> HANDLES = parts(Handle.class, "handle");
    public static final Map<Jewel, DeferredItem<PartItem>> JEWELS = parts(Jewel.class, "jewel");
    public static final Map<Gear, DeferredItem<PartItem>> GEARS = parts(Gear.class, "gear");

    private static <E extends Enum<E> & StringRepresentable> Map<E, DeferredItem<PartItem>> parts(Class<E> type, String name) {
        Map<E, DeferredItem<PartItem>> map = new EnumMap<>(type);
        for (E part : type.getEnumConstants())
            map.put(part, ITEMS.registerItem(part.getSerializedName() + "_" + name, p -> new PartItem(part, p), new Item.Properties().stacksTo(16)));
        return map;
    }

    // ------------------------------------------------------------------ blocks

    public static final DeferredBlock<SingingStandBlock> SINGING_STAND = BLOCKS.registerBlock("singing_stand", SingingStandBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<WardGlassBlock> WARD_GLASS = BLOCKS.registerBlock("ward_glass", WardGlassBlock::new,
            BlockBehaviour.Properties.of().strength(4, 1200).sound(SoundType.AMETHYST).noOcclusion().noLootTable().lightLevel(s -> 9)
                    .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<MoteLightBlock> MOTE_LIGHT = BLOCKS.registerBlock("mote_light", MoteLightBlock::new,
            BlockBehaviour.Properties.of().instabreak().noCollission().noLootTable().replaceable().lightLevel(s -> 15).sound(SoundType.AMETHYST)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<VeiledBlock> VEILED_BLOCK = BLOCKS.registerBlock("veiled_block", VeiledBlock::new,
            BlockBehaviour.Properties.of().strength(-1, 3600000).noCollission().noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK));

    public static final Map<SpellHubBlock.Size, DeferredBlock<SpellHubBlock>> HUBS = new EnumMap<>(SpellHubBlock.Size.class);
    public static final DeferredBlock<ReaderBlock> READER = BLOCKS.registerBlock("reader", ReaderBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6).sound(SoundType.WOOD));

    static {
        for (SpellHubBlock.Size size : SpellHubBlock.Size.values()) {
            DeferredBlock<SpellHubBlock> hub = BLOCKS.registerBlock(size.name().toLowerCase(java.util.Locale.ROOT) + "_hub", p -> new SpellHubBlock(size, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F, 6).sound(SoundType.WOOD).noOcclusion());
            HUBS.put(size, hub);
            ITEMS.registerSimpleBlockItem(hub);
        }
        ITEMS.registerSimpleBlockItem(READER);
        ITEMS.registerSimpleBlockItem(SINGING_STAND);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SingingStandBlockEntity>> SINGING_STAND_ENTITY =
            BLOCK_ENTITIES.register("singing_stand", () -> BlockEntityType.Builder.of(SingingStandBlockEntity::new, SINGING_STAND.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpellHubBlockEntity>> SPELL_HUB_ENTITY =
            BLOCK_ENTITIES.register("spell_hub", () -> BlockEntityType.Builder.of(SpellHubBlockEntity::new,
                    HUBS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReaderBlockEntity>> READER_ENTITY =
            BLOCK_ENTITIES.register("reader", () -> BlockEntityType.Builder.of(ReaderBlockEntity::new, READER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VeiledBlock.Memory>> VEILED_MEMORY =
            BLOCK_ENTITIES.register("veiled_block", () -> BlockEntityType.Builder.of(VeiledBlock.Memory::new, VEILED_BLOCK.get()).build(null));

    /** Blocks that Generate may copy from the other hand. */
    public static final TagKey<Block> COMMON_BLOCKS = BlockTags.create(id("common"));

    // ------------------------------------------------------------------ spells in the world

    public static final DeferredHolder<EntityType<?>, EntityType<SpellBolt>> SPELL_BOLT = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBolt>of(SpellBolt::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(2).noSummon().build("spell_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpellZone>> SPELL_ZONE = ENTITIES.register("spell_zone",
            () -> EntityType.Builder.<SpellZone>of(SpellZone::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(4).noSummon().fireImmune().build("spell_zone"));

    public static final DeferredHolder<EntityType<?>, EntityType<LegendEntity>> LEGEND_ENTITY = ENTITIES.register("legend",
            () -> EntityType.Builder.<LegendEntity>of(LegendEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(24).updateInterval(1).noSummon().fireImmune().build("legend"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpectralDragon>> SPECTRAL_DRAGON = ENTITIES.register("spectral_dragon",
            () -> EntityType.Builder.<SpectralDragon>of(SpectralDragon::new, MobCategory.MISC)
                    .sized(4, 2.3F).clientTrackingRange(16).updateInterval(1).noSummon().fireImmune().build("spectral_dragon"));

    public static final DeferredHolder<MobEffect, MobEffect> APOTHEOSIS = effect("apotheosis", MobEffectCategory.BENEFICIAL, 0xFFE28A,
            e -> e.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("apotheosis"), 30, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, id("apotheosis"), 1, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("apotheosis"), 0.8, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.STEP_HEIGHT, id("apotheosis"), 1, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, id("apotheosis"), 3, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id("apotheosis"), 1, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> COLOSSUS = effect("colossus", MobEffectCategory.BENEFICIAL, 0xC09468,
            e -> e.addAttributeModifier(Attributes.SCALE, id("colossus"), 4.6, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MAX_HEALTH, id("colossus"), 80, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("colossus"), 25, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ATTACK_KNOCKBACK, id("colossus"), 3, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("colossus"), 1.2, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.STEP_HEIGHT, id("colossus"), 4, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("colossus"), 0.7, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, id("colossus"), 12, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id("colossus"), 12, Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id("colossus"), 1, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> SOAKED = effect("soaked", MobEffectCategory.HARMFUL, 0x3F8CFF, e -> e);
    public static final DeferredHolder<MobEffect, MobEffect> SILENCED = effect("silenced", MobEffectCategory.HARMFUL, 0x7F8BC8, e -> e);
    public static final DeferredHolder<MobEffect, MobEffect> EXPOSED = effect("exposed", MobEffectCategory.HARMFUL, 0xFF9A6B,
            e -> e.addAttributeModifier(Attributes.ARMOR, id("exposed"), -0.5, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, id("exposed"), -0.5, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> SHRUNK = effect("shrunk", MobEffectCategory.NEUTRAL, 0xE0954A,
            e -> e.addAttributeModifier(Attributes.SCALE, id("shrunk"), -0.55, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("shrunk"), -0.5, Operation.ADD_MULTIPLIED_TOTAL));

    private static class PlainEffect extends MobEffect {
        PlainEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private static DeferredHolder<MobEffect, MobEffect> effect(String name, MobEffectCategory category, int color, java.util.function.UnaryOperator<MobEffect> more) {
        return EFFECTS.register(name, () -> more.apply(new PlainEffect(category, color)));
    }

    public static final Map<GlowOptions.Look, Supplier<GlowOptions.Type>> PARTICLES_BY_LOOK = new EnumMap<>(GlowOptions.Look.class);

    static {
        for (GlowOptions.Look look : GlowOptions.Look.values())
            PARTICLES_BY_LOOK.put(look, PARTICLES.register(look.name().toLowerCase(java.util.Locale.ROOT), () -> new GlowOptions.Type(look)));
    }

    // ------------------------------------------------------------------ what a player remembers

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Knowledge>> KNOWLEDGE = ATTACHMENTS.register("knowledge",
            () -> AttachmentType.builder(() -> Knowledge.NONE).serialize(Knowledge.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, Knowledge.STREAM_CODEC).build());

    /** The pages of Odile's journal that a player has opened. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Journal>> JOURNAL = ATTACHMENTS.register("journal",
            () -> AttachmentType.builder(() -> Journal.NONE).serialize(Journal.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, Journal.STREAM_CODEC).build());

    // ------------------------------------------------------------------ sounds

    public static final DeferredHolder<SoundEvent, SoundEvent> CAST_SOUND = sound("cast_sunwise");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAST_WIDDERSHINS_SOUND = sound("cast_widdershins");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIZZLE_SOUND = sound("fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLINK_SOUND = sound("blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOT_SOUND = sound("dot");
    public static final DeferredHolder<SoundEvent, SoundEvent> INK_SOUND = sound("ink");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEARN_SOUND = sound("learn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAGE_SOUND = sound("page");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZENITH_SOUND = sound("zenith");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    // ------------------------------------------------------------------ setup

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.gyromancy"))
                .icon(() -> WandItem.assemble(new WandParts(Handle.BRASS, Jewel.RADIANT, Gear.PLAIN)))
                .displayItems((params, out) -> {
                    out.accept(GRIMOIRE.get());
                    for (int age = 0; age < Handle.values().length; age++)
                        out.accept(WandItem.assemble(new WandParts(Handle.values()[age], Jewel.values()[age],
                                new Gear[] {Gear.PLAIN, Gear.PLAIN, Gear.STEADY, Gear.TWIN, Gear.TURNING, Gear.TWIN}[age])));
                    out.accept(SINGING_STAND.get());
                    Stuff.SHOWN.forEach(i -> out.accept(i.get()));
                    HUBS.values().forEach(b -> out.accept(b.get()));
                    out.accept(READER.get());
                    out.accept(RUNE_CHISEL.get());
                    out.accept(BLANK_RUNE.get());
                    GEARS.values().forEach(i -> out.accept(i.get()));
                    HANDLES.values().forEach(i -> out.accept(i.get()));
                    JEWELS.values().forEach(i -> out.accept(i.get()));
                    for (Glyph g : Glyph.awake())
                        out.accept(RuneItem.of(g));
                }).build());
    }

    public Gyromancy(IEventBus bus, net.neoforged.fml.ModContainer mod) {
        mod.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, Rulebook.SPEC);
        for (DeferredRegister<?> register : new DeferredRegister<?>[] {ITEMS, BLOCKS, COMPONENTS, ENTITIES, BLOCK_ENTITIES, SOUNDS, EFFECTS,
                PARTICLES, ATTACHMENTS, TABS})
            register.register(bus);
        Stuff.register(bus);
        bus.addListener(Gyromancy::registerPayloads);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(SINGING_STAND.get(), () -> 1);
            HUBS.forEach((size, hub) -> BlockStressValues.IMPACTS.register(hub.get(), () -> size == SpellHubBlock.Size.ANCIENT ? 4 : 2 << size.ordinal()));
            WellspringBlock.registerChecks();
            MovementBehaviour.REGISTRY.register(Stuff.HELM_READER.get(), new HelmReaderBlock.Steering());
            Stuff.PYLONS.values().forEach(p -> BoilerHeater.REGISTRY.register(p.get(), (level, pos, state) -> switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
                case KINDLED -> 1;
                case SEETHING -> 2;
                default -> BoilerHeater.NO_HEAT;
            }));
            // Pylons also heat boilers a few blocks away, whatever stands below them.
            BoilerHeater near = (level, pos, state) -> switch (PylonBlockEntity.heatNear(level, pos)) {
                case SEETHING -> 2;
                case KINDLED -> 1;
                default -> BoilerHeater.NO_HEAT;
            };
            BoilerHeater.REGISTRY.registerProvider(block -> block instanceof BlazeBurnerBlock || block instanceof dev.gyromancy.block.PylonBlock
                    || block.builtInRegistryHolder().is(com.simibubi.create.AllTags.AllBlockTags.PASSIVE_BOILER_HEATERS.tag) ? null : near);
        }));
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, READER_ENTITY.get(), (reader, side) -> reader.input);
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, READER_ENTITY.get(), (reader, side) -> reader.tank);
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new ChargePackItem.Tank(stack), Stuff.CHARGE_PACK.get());
        });
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(Stuff.GRAZER.get(), Grazer.attributes().build());
            event.put(SPECTRAL_DRAGON.get(), SpectralDragon.attributes().build());
            event.put(Stuff.HOLLOW.get(), Hollow.attributes().build());
            event.put(Stuff.SENTINEL.get(), Sentinel.attributes().build());
            event.put(Stuff.KEEPER.get(), Keeper.attributes().build());
        });

        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener(Later::onLevelTick);
        game.addListener(Later::onServerStopped);
        game.addListener(Currents::onChunkLoad);
        game.addListener(Currents::onLevelTick);
        game.addListener(Currents::onLevelUnload);
        game.addListener(Unlocks::onAdvancement);
        game.addListener(Unlocks::onLogin);
        game.addListener(Journal::onTick);
        game.addListener(Unlocks::onEffectEnd);
        game.addListener(Unlocks::onDeath);
        game.addListener(Unlocks::onTame);
        game.addListener(Rules::onFall);
        game.addListener(Rules::onJoin);
        game.addListener(Rules::onTeleport);
        game.addListener(Rules::onEntityTick);
        game.addListener(Rules::onDrops);
        game.addListener(Rules::onExperience);
        game.addListener(Feats::onDeath);
        game.addListener(Feats::onLogin);
        game.addListener(Feats::onTick);
        game.addListener(Feats::onHurt);
        game.addListener(Feats::onAttack);
        game.addListener(HeldBreath::onTick);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGH, HeldBreath::onHurt);
        game.addListener(Timeline::onTick);
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, Timeline::onBreak);
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, Timeline::onPlace);
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, Timeline::onExplosion);
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, Timeline::onDeath);
        game.addListener(Sharing::onAdvancement);
        game.addListener(Sharing::onTick);
        game.addListener(Sharing::onLeave);
        game.addListener(Plates::onDamage);
        game.addListener(Plates::onDeath);
        game.addListener(Plates::onBreak);
        game.addListener(Plates::onTick);
        game.addListener(Plates::onTooltip);
        game.addListener(Collars::onChunkLoad);
        game.addListener(Collars::onBreak);
        game.addListener(Collars::onLevelTick);
        game.addListener(Lens::onTick);
        game.addListener(Breath::onTick);
        game.addListener(Breath::onSeen);
        game.addListener(Breath::onLeave);
        game.addListener(Breath::onHurt);
        game.addListener(net.neoforged.bus.api.EventPriority.LOW, Breath::onDeath);
        game.addListener(net.neoforged.bus.api.EventPriority.LOW, Breath::onBreak);
        game.addListener(Breath::onDrops);
        game.addListener(Land::onSpawn);
        game.addListener(Guide::register);
    }

    /** What the client does with messages from the server. Filled by the client only. */
    public interface ClientSide {
        void fx(Payloads.Fx fx);

        void reveal(Payloads.Reveal reveal);

        void learned(Payloads.Learned learned);

        void opened(Payloads.Opened opened);

        void lines(Payloads.Lines lines);

        void felt(Payloads.Felt felt);
    }

    public static ClientSide client;

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("8")
                .playToServer(Payloads.Write.TYPE, Payloads.Write.CODEC, SingingStandBlockEntity::onWrite)
                .playToServer(Payloads.Circle.TYPE, Payloads.Circle.CODEC, CastHandler::onCircle)
                .playToServer(Payloads.Ink.TYPE, Payloads.Ink.CODEC, CastHandler::onInk)
                .playToServer(Payloads.Spin.TYPE, Payloads.Spin.CODEC, CastHandler::onSpin)
                .playToServer(Payloads.Breathe.TYPE, Payloads.Breathe.CODEC, CastHandler::onBreathe)
                .playToClient(Payloads.Felt.TYPE, Payloads.Felt.CODEC, (p, c) -> client.felt(p))
                .playToClient(Payloads.Lines.TYPE, Payloads.Lines.CODEC, (p, c) -> client.lines(p))
                .playToClient(Payloads.Fx.TYPE, Payloads.Fx.CODEC, (p, c) -> client.fx(p))
                .playToClient(Payloads.Reveal.TYPE, Payloads.Reveal.CODEC, (p, c) -> client.reveal(p))
                .playToClient(Payloads.Learned.TYPE, Payloads.Learned.CODEC, (p, c) -> client.learned(p))
                .playToClient(Payloads.Opened.TYPE, Payloads.Opened.CODEC, (p, c) -> client.opened(p));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
