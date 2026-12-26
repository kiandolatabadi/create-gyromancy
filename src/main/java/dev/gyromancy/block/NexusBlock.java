package dev.gyromancy.block;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.net.Payloads.Fx;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import dev.gyromancy.world.Land;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The heart of a base: it spreads the currents that reach it to everyone around, stronger than they are in the wild.
 * An andesite one holds a single current, a brass one three, and the Heartglass one all six, with flight, the weather and Unison.
 */
public class NexusBlock extends Block implements EntityBlock, IWrenchable {
    public enum Size {
        ANDESITE(1, 32, "andesite_nexus"), BRASS(3, 64, "brass_nexus"), HEARTGLASS(6, 96, "nexus_core");

        /** How many currents it holds, and how far it spreads them. */
        public final int currents, range;
        public final String id;

        Size(int currents, int range, String id) {
            this.currents = currents;
            this.range = range;
            this.id = id;
        }
    }

    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);
    private static final AttributeModifier FLIGHT = new AttributeModifier(Gyromancy.id("nexus_flight"), 1, AttributeModifier.Operation.ADD_VALUE);

    public final Size size;

    public NexusBlock(Size size, Properties properties) {
        super(properties);
        this.size = size;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (size != Size.HEARTGLASS || !stack.is(Stuff.SOVEREIGN_CRYSTAL.get()) || !(level.getBlockEntity(pos) instanceof Entity nexus) || nexus.growing > 0)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            if (!nexus.whole()) {
                player.displayClientMessage(Component.translatable("gyromancy.nexus.needs", nexus.missing()), true);
                return ItemInteractionResult.CONSUME;
            }
            // Only someone who has faced the Keeper knows how Heartglass is made.
            if (player.getData(Stuff.KEEPER_FATE) == 0 && !player.isCreative()) {
                player.displayClientMessage(Component.translatable("gyromancy.nexus.keeper"), true);
                return ItemInteractionResult.CONSUME;
            }
            stack.consume(1, player);
            nexus.growing = Entity.GROWTH;
            nexus.sync();
            level.playSound(null, pos, Gyromancy.LEARN_SOUND.get(), SoundSource.BLOCKS, 1, 0.7F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A touch clears the sky, a touch while sneaking calls the storm. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Entity nexus) {
            if (!nexus.whole()) {
                player.displayClientMessage(size == Size.HEARTGLASS ? Component.translatable("gyromancy.nexus.needs", nexus.missing())
                        : Component.translatable("gyromancy.nexus.holds", nexus.joined.size(), size.currents, size.range), true);
                return InteractionResult.CONSUME;
            }
            boolean storm = player.isShiftKeyDown();
            server.setWeatherParameters(storm ? 0 : 24000, storm ? 12000 : 0, storm, storm);
            player.displayClientMessage(Component.translatable(storm ? "gyromancy.nexus.storm" : "gyromancy.nexus.clear"), true);
            Vec3 at = pos.getCenter().add(0, 1, 0);
            PacketDistributor.sendToPlayersNear(server, null, at.x, at.y, at.z, 128, new Fx(FxKind.PILLAR, at, new Vec3(0, 1, 0), 2.2F, storm ? 0x7FA8FF : 0xFFE9A8, 0xFFFFFF, 40, !storm, List.of()));
            level.playSound(null, pos, Gyromancy.ZENITH_SOUND.get(), SoundSource.BLOCKS, 1.5F, storm ? 0.7F : 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == Stuff.NEXUS_ENTITY.get() ? (l, p, s, be) -> ((Entity) be).tick() : null;
    }

    private static final java.util.Map<Level, Set<Entity>> ALL = new java.util.WeakHashMap<>();

    /** What nexuses spread at this place. */
    public static Braid felt(Level level, BlockPos pos) {
        Braid best = Braid.NONE;
        for (Entity e : ALL.getOrDefault(level, Set.of()))
            if (!e.isRemoved() && !e.joined.isEmpty() && pos.closerThan(e.getBlockPos(), e.size().range))
                best = best.isEmpty() ? e.joined : new Braid(best.bits() | e.joined.bits());
        return best;
    }

    public static class Entity extends Synced implements IHaveGoggleInformation {
        static final int GROWTH = 20 * 60 * 5;
        private static final double REACH = 16;

        public Braid joined = Braid.NONE;
        public int growing;

        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.NEXUS_ENTITY.get(), pos, state);
        }

        public Size size() {
            return getBlockState().getBlock() instanceof NexusBlock n ? n.size : Size.ANDESITE;
        }

        public boolean whole() {
            return joined.has(Current.UNISON);
        }

        Component missing() {
            var line = Component.empty();
            for (Current c : Current.PURE)
                if (!joined.has(c))
                    line.append(line.getSiblings().isEmpty() ? "" : ", ").append(c.title());
            return line;
        }

        @Override
        void tick() {
            ServerLevel server = (ServerLevel) level;
            if (growing > 0 && whole() && --growing == 0) {
                Block.popResource(level, worldPosition.above(), new ItemStack(Stuff.HEARTGLASS.get()));
                level.playSound(null, worldPosition, Gyromancy.ZENITH_SOUND.get(), SoundSource.BLOCKS, 1, 1.4F);
                sync();
            }
            if ((level.getGameTime() + worldPosition.hashCode()) % 40 != 0)
                return;
            ALL.computeIfAbsent(level, l -> java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>())).add(this);
            Braid sum = Braid.NONE;
            for (Flow f : Flows.near(server, worldPosition, REACH))
                if ((f.braid().bits() & ~sum.bits()) != 0)
                    sum = sum.isEmpty() ? f.braid() : sum.with(f.braid());
            Braid now = sum.limit(size().currents);
            if (!now.equals(joined)) {
                boolean more = now.size() > joined.size();
                joined = now;
                if (more)
                    level.playSound(null, worldPosition, whole() ? Gyromancy.ZENITH_SOUND.get() : Gyromancy.LEARN_SOUND.get(), SoundSource.BLOCKS, 2, 0.7F + 0.1F * now.size());
                sync();
            }
            // The land around drinks from it too.
            if (!joined.isEmpty() && level.random.nextInt(2) == 0) {
                int r = size().range / 2;
                BlockPos at = worldPosition.offset(level.random.nextInt(r * 2 + 1) - r, 0, level.random.nextInt(r * 2 + 1) - r);
                if (level.isLoaded(at) && !joined.has(Current.DEEP))
                    Land.touch(server, at, joined);
            }
            if (size() != Size.HEARTGLASS)
                return;
            for (ServerPlayer p : server.players()) {
                boolean near = whole() && p.distanceToSqr(worldPosition.getCenter()) < (double) size().range * size().range;
                var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
                if (near) {
                    if (fly != null && !fly.hasModifier(FLIGHT.id()))
                        fly.addTransientModifier(FLIGHT);
                    p.getPersistentData().putLong("gyromancy_nexus", level.getGameTime());
                } else if (fly != null && fly.hasModifier(FLIGHT.id()) && level.getGameTime() - p.getPersistentData().getLong("gyromancy_nexus") > 60) {
                    fly.removeModifier(FLIGHT.id());
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200)); // nobody falls out of the sky at the border
                }
            }
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()).withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.nexus.holds", joined.size(), size().currents, size().range)).withStyle(ChatFormatting.GRAY));
            for (Current c : Current.PURE)
                if (joined.has(c) || size() == Size.HEARTGLASS)
                    tooltip.add(Component.literal(joined.has(c) ? "    ● " : "    ○ ").withColor(c.color).append(c.title()));
            for (Current c : Current.values())
                if (!c.isPure() && joined.has(c))
                    tooltip.add(Component.literal("    + ").withStyle(ChatFormatting.GOLD).append(c.title()));
            if (joined.isEmpty())
                tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.nexus.how")).withStyle(ChatFormatting.DARK_GRAY));
            if (growing > 0)
                tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.nexus.grows", growing / 20)).withStyle(ChatFormatting.LIGHT_PURPLE));
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("growing", growing);
            tag.putInt("braid", joined.bits());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            growing = tag.getInt("growing");
            joined = new Braid(tag.getInt("braid"));
        }
    }
}
