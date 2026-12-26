package dev.gyromancy.block;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.glyph.SpellText;
import dev.gyromancy.item.SpiritCrystalItem;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Hands;
import dev.gyromancy.spell.Source;
import dev.gyromancy.spell.Targets;
import dev.gyromancy.world.Flows;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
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
import org.jetbrains.annotations.Nullable;

/** The home of living spells. Each one looks for work around the lantern and casts there, as long as a line feeds it. */
public class SpiritLanternBlock extends Block implements EntityBlock, IWrenchable {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 14, 13);

    public SpiritLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The wrench sets how far spirits go. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof Entity lantern) {
            lantern.radius = lantern.radius >= 16 ? 4 : lantern.radius + 4;
            lantern.sync();
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component.translatable("gyromancy.lantern.radius", lantern.radius), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Entity lantern))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.is(Items.AMETHYST_SHARD) && lantern.charge < Entity.ROOM) {
            if (!level.isClientSide) {
                lantern.charge = Math.min(Entity.ROOM, lantern.charge + 100);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1);
                lantern.sync();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof SpiritCrystalItem)
            for (int i = 0; i < lantern.spirits.size(); i++)
                if (lantern.spirits.get(i).isEmpty()) {
                    if (!level.isClientSide) {
                        lantern.spirits.set(i, stack.split(1));
                        level.playSound(null, pos, Gyromancy.LEARN_SOUND.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
                        lantern.sync();
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Entity lantern)
            for (int i = lantern.spirits.size() - 1; i >= 0; i--)
                if (!lantern.spirits.get(i).isEmpty()) {
                    if (!level.isClientSide) {
                        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, lantern.spirits.get(i));
                        lantern.spirits.set(i, ItemStack.EMPTY);
                        lantern.sync();
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity lantern)
            lantern.spirits.forEach(s -> Block.popResource(level, pos, s));
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == Stuff.SPIRIT_LANTERN_ENTITY.get() ? (l, p, s, be) -> ((Entity) be).tick() : null;
    }

    public static class Entity extends Synced implements IHaveGoggleInformation {
        static final int ROOM = 8000, EVERY = 80;

        public final NonNullList<ItemStack> spirits = NonNullList.withSize(4, ItemStack.EMPTY);
        /** Where each spirit worked last, and when. The client flies them there. */
        public final Vec3[] goal = new Vec3[4];
        public final long[] left = new long[4];
        public int radius = 8;
        private int charge;

        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.SPIRIT_LANTERN_ENTITY.get(), pos, state);
        }

        public Spell spell(int i) {
            ItemStack s = spirits.get(i);
            if (s.isEmpty())
                return null;
            Ring.Reading r = Ring.read(SpiritCrystalItem.rings(s).get(SpiritCrystalItem.way(s)));
            return r.works() ? r.turns().getFirst() : null;
        }

        @Override
        void tick() {
            ServerLevel server = (ServerLevel) level;
            long time = level.getGameTime() + worldPosition.hashCode();
            if (time % 20 == 0 && charge < ROOM) {
                float flow = Flows.drink(server, worldPosition);
                if (flow > 0) {
                    charge = Math.min(ROOM, charge + Math.round(25 * flow));
                    setChanged();
                }
            }
            if (time % (EVERY / 4) != 0)
                return;
            int i = (int) Math.floorMod(time / (EVERY / 4), 4L);
            Spell spell = spell(i);
            if (spell == null || level.hasNeighborSignal(worldPosition))
                return;
            boolean way = SpiritCrystalItem.way(spirits.get(i));
            List<Glyph> ring = SpiritCrystalItem.rings(spirits.get(i)).get(way);
            int cost = CastHandler.cost(spell);
            if (charge < cost)
                return;
            Shot shot = spell.first();
            ServerPlayer hand = Hands.at(server, "spirit " + worldPosition.asLong() + " " + i, worldPosition.getCenter(), new Vec3(0, -1, 0));
            Vec3 work = findWork(server, hand, shot, spell.allEffects());
            if (work == null)
                return;
            Vec3 from = work.add(worldPosition.getCenter().subtract(work).multiply(1, 0, 1).normalize().scale(1.2)).add(0, 1.4, 0);
            Hands.at(server, "spirit " + worldPosition.asLong() + " " + i, from, work.subtract(from));
            charge -= cost;
            goal[i] = from;
            left[i] = level.getGameTime();
            sync();
            dev.gyromancy.spell.Later.in(server, 14, () -> CastHandler.release(Source.fromWand(hand, way), ring, spell, from, 0.3F));
        }

        /** Each kind of spell looks for a different kind of work. */
        @Nullable
        private Vec3 findWork(ServerLevel server, ServerPlayer hand, Shot shot, List<Glyph> effects) {
            Glyph first = effects.isEmpty() ? Glyph.LIGHT : effects.getFirst();
            AABB area = new AABB(worldPosition).inflate(radius, 4, radius);
            RandomSource random = server.random;
            switch (first) {
                case GATHER, TRANSFORM, CONDENSE -> {
                    return level.getEntitiesOfClass(ItemEntity.class, area).stream().findFirst().map(net.minecraft.world.entity.Entity::position).orElse(null);
                }
                case GROW, YIELD, WATER, LIGHT, BREAK, GENERATE -> {
                    for (int n = 0; n < 160; n++) {
                        BlockPos p = worldPosition.offset(random.nextInt(radius * 2 + 1) - radius, random.nextInt(7) - 4, random.nextInt(radius * 2 + 1) - radius);
                        BlockState s = level.getBlockState(p);
                        boolean fits = switch (first) {
                            case GROW, WATER -> Targets.isCrop(s) && !Targets.isRipe(s) && s.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(level, p, s);
                            case YIELD -> Targets.isCrop(s) && Targets.isRipe(s);
                            case LIGHT -> s.isAir() && level.getBlockState(p.below()).isSolidRender(level, p.below()) && level.getBrightness(LightLayer.BLOCK, p) < 4;
                            // Spirits never dig what they weren't told to dig.
                            default -> !s.isAir() && shot.filter() != null && Targets.allows(Source.fromWand(hand, true), shot, p);
                        };
                        if (fits)
                            return p.getCenter();
                    }
                    return null;
                }
                case MEND, SHIELD, HASTEN -> {
                    return level.getEntitiesOfClass(LivingEntity.class, area, e -> Targets.isAlly(hand, e) && (first != Glyph.MEND || e.getHealth() < e.getMaxHealth())).stream()
                            .findFirst().map(e -> e.getBoundingBox().getCenter()).orElse(null);
                }
                default -> {
                    return level.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive() && Targets.isEnemy(hand, e)).stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(worldPosition.getCenter()))).map(e -> e.getBoundingBox().getCenter()).orElse(null);
                }
            }
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()).withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.literal("    ").append(Component.translatable("item.gyromancy.wand.charge", charge, ROOM)).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.lantern.radius", radius)).withStyle(ChatFormatting.GRAY));
            for (int i = 0; i < 4; i++)
                if (!spirits.get(i).isEmpty())
                    tooltip.add(Component.literal("    · ").append(spell(i) == null ? Component.translatable("gyromancy.lantern.silent") : SpellText.describe(spell(i), SpellText.Ink.LIGHT)));
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ContainerHelper.saveAllItems(tag, spirits, registries);
            tag.putInt("radius", radius);
            tag.putInt("charge", charge);
            for (int i = 0; i < 4; i++)
                if (goal[i] != null) {
                    tag.putLongArray("goal" + i, new long[] {Double.doubleToLongBits(goal[i].x), Double.doubleToLongBits(goal[i].y), Double.doubleToLongBits(goal[i].z), left[i]});
                }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            spirits.clear();
            ContainerHelper.loadAllItems(tag, spirits, registries);
            radius = tag.contains("radius") ? tag.getInt("radius") : 8;
            charge = tag.getInt("charge");
            for (int i = 0; i < 4; i++) {
                long[] g = tag.getLongArray("goal" + i);
                if (g.length == 4) {
                    goal[i] = new Vec3(Double.longBitsToDouble(g[0]), Double.longBitsToDouble(g[1]), Double.longBitsToDouble(g[2]));
                    left[i] = g[3];
                }
            }
        }
    }
}
