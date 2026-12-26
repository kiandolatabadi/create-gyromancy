package dev.gyromancy.world;

import dev.gyromancy.Stuff;
import dev.gyromancy.block.WardStoneBlock;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.spell.Loot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * The land shows what flows through it, so that a current can be found without any tool. It never takes anything away:
 * the Wind sows flowers, the Tide waters fields, the Deep grows crystals on bare stone, the Sky keeps monsters from appearing,
 * the Ember cooks and heats, the Void holds things up.
 */
public final class Land {
    public static final int EVERY = 40;
    /** How far Ember heats machines. */
    public static final int WARM = 5;
    private static final int NEAR = 48, DRIFTING = 24;
    private static final Block[] FLOWERS = {Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.POPPY};
    private static final Block[] BUDS = {Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD, Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER};
    private static final String COOKING = "gyromancy_cooking", HELD = "gyromancy_held";

    /** Every two seconds, somewhere along each wild line near a player. */
    static void wild(ServerLevel level, ServerPlayer player) {
        for (Current c : Current.PURE) {
            Vec3 at = c == Current.DEEP ? Currents.somewhere(level, player, NEAR) : MapLines.somewhere(level, c, player, 0, NEAR);
            if (at != null)
                touch(level, c == Current.WIND ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at)) : BlockPos.containing(at), c);
        }
    }

    /** Called every two seconds by whatever carries a braid here. */
    public static void touch(ServerLevel level, BlockPos center, Braid braid) {
        braid.pures().forEach(c -> touch(level, center, c));
    }

    private static void touch(ServerLevel level, BlockPos center, Current c) {
        RandomSource random = level.random;
        switch (c) {
            case WIND -> sow(level, center.offset(random.nextInt(11) - 5, 0, random.nextInt(11) - 5));
            case TIDE -> water(level, center, random);
            case DEEP -> crystals(level, center, random);
            case EMBER -> heat(level, center);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ one method per current

    private static BlockPos ground(ServerLevel level, BlockPos at) {
        if (!level.isLoaded(at))
            return null;
        for (int y = 5; y >= -5; y--)
            if (!level.getBlockState(at.above(y)).isAir() && level.isEmptyBlock(at.above(y + 1)))
                return at.above(y);
        return null;
    }

    private static void sow(ServerLevel level, BlockPos at) {
        BlockPos ground = ground(level, at);
        if (ground == null || !level.getBlockState(ground).is(Blocks.GRASS_BLOCK) || WardStoneBlock.protects(level, ground))
            return;
        int plants = 0;
        for (BlockPos p : BlockPos.betweenClosed(ground.offset(-3, 0, -3), ground.offset(3, 2, 3)))
            if (level.getBlockState(p).getBlock() instanceof BushBlock)
                plants++;
        if (plants > 9)
            return;
        BlockState plant = (level.random.nextInt(3) == 0 ? FLOWERS[level.random.nextInt(FLOWERS.length)] : Blocks.SHORT_GRASS).defaultBlockState();
        level.setBlockAndUpdate(ground.above(), plant);
        level.sendParticles(new GlowOptions(GlowOptions.Look.LEAF, Current.WIND.color, 0.1F, 24), ground.getX() + 0.5, ground.getY() + 1.4, ground.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.02);
    }

    /** Fields stay wet and grow twice as fast, and fish gather. */
    private static void water(ServerLevel level, BlockPos center, RandomSource random) {
        for (int i = 0; i < 24; i++) {
            BlockPos p = center.offset(random.nextInt(17) - 8, random.nextInt(9) - 5, random.nextInt(17) - 8);
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(FarmBlock.MOISTURE) && s.getValue(FarmBlock.MOISTURE) < 7)
                level.setBlock(p, s.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
            else if (dev.gyromancy.spell.Targets.isCrop(s) && s.getBlock() instanceof BonemealableBlock && s.isRandomlyTicking()) {
                s.randomTick(level, p, random);
                level.sendParticles(new GlowOptions(GlowOptions.Look.DROP, Current.TIDE.color, 0.08F, 20), p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0.01);
            }
        }
        BlockPos sea = center.below(2);
        if (random.nextInt(6) == 0 && level.getBlockState(sea).is(Blocks.WATER) && level.getBlockState(sea.below()).is(Blocks.WATER)
                && level.getEntitiesOfClass(AbstractFish.class, new net.minecraft.world.phys.AABB(sea).inflate(24)).size() < 6) {
            float warm = level.getBiome(sea).value().getBaseTemperature();
            (warm > 0.9F ? EntityType.TROPICAL_FISH : warm < 0.3F || random.nextBoolean() ? EntityType.SALMON : EntityType.COD).spawn(level, sea, MobSpawnType.NATURAL);
        }
    }

    /** Buds sprout on bare stone and deepslate, a few at a time, and grow into clusters. */
    private static void crystals(ServerLevel level, BlockPos center, RandomSource random) {
        int grown = 0;
        BlockPos place = null;
        Direction face = null;
        for (int i = 0; i < 60; i++) {
            BlockPos p = center.offset(random.nextInt(9) - 4, random.nextInt(9) - 4, random.nextInt(9) - 4);
            BlockState s = level.getBlockState(p);
            for (int k = 0; k < BUDS.length - 1; k++)
                if (s.is(BUDS[k]) && random.nextInt(3) == 0) {
                    level.setBlockAndUpdate(p, BUDS[k + 1].withPropertiesOf(s));
                    return;
                }
            if (place == null && (s.is(Blocks.STONE) || s.is(Blocks.DEEPSLATE)))
                for (Direction d : Direction.values())
                    if (level.isEmptyBlock(p.relative(d))) {
                        place = p.relative(d);
                        face = d;
                        break;
                    }
        }
        if (place == null || WardStoneBlock.protects(level, place))
            return;
        for (BlockPos p : BlockPos.betweenClosed(place.offset(-4, -4, -4), place.offset(4, 4, 4)))
            if (level.getBlockState(p).getBlock() instanceof AmethystClusterBlock && ++grown >= 4)
                return;
        level.setBlockAndUpdate(place, Blocks.SMALL_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, face));
        level.playSound(null, place, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.3F);
    }

    /** Furnaces and campfires near Ember burn without fuel. */
    private static void heat(ServerLevel level, BlockPos center) {
        for (BlockPos p : BlockPos.withinManhattan(center, WARM, WARM, WARM)) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.CAMPFIRES) && !s.getValue(BlockStateProperties.LIT) && !s.getValue(BlockStateProperties.WATERLOGGED))
                level.setBlockAndUpdate(p, s.setValue(BlockStateProperties.LIT, true));
            else if (level.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity furnace && !furnace.getItem(0).isEmpty()) {
                CompoundTag tag = furnace.saveWithoutMetadata(level.registryAccess());
                if (tag.getShort("BurnTime") < EVERY * 2) {
                    tag.putShort("BurnTime", (short) (EVERY * 2 + 10));
                    furnace.loadWithComponents(tag, level.registryAccess());
                    furnace.setChanged();
                    if (!s.getValue(BlockStateProperties.LIT))
                        level.setBlockAndUpdate(p, s.setValue(BlockStateProperties.LIT, true));
                }
            }
        }
    }

    // ------------------------------------------------------------------ things that lie in a stream

    /** Wind pushes items and boats, Ember cooks what is thrown in, and nothing falls or is ever lost in the Void. */
    public static void drift(ServerLevel level, ServerPlayer player) {
        List<Entity> things = level.getEntities((Entity) null, player.getBoundingBox().inflate(28), e -> e instanceof ItemEntity || e instanceof Boat);
        for (Entity e : things.subList(0, Math.min(things.size(), DRIFTING))) {
            Flow f = Flows.at(level, e.blockPosition(), 3.2);
            boolean held = f != null && f.has(Current.VOID);
            if (e instanceof ItemEntity item) {
                if (held && !e.isNoGravity()) {
                    e.setNoGravity(true);
                    e.getPersistentData().putBoolean(HELD, true);
                    item.setUnlimitedLifetime();
                } else if (!held && e.getPersistentData().getBoolean(HELD)) {
                    e.setNoGravity(false);
                    e.getPersistentData().remove(HELD);
                }
                if (held)
                    move(e, new Vec3(0, (f.point().y - e.getY()) * 0.02, 0).subtract(e.getDeltaMovement().scale(0.4)));
                if (f != null && f.has(Current.EMBER))
                    cook(level, item);
            }
            if (f != null && f.has(Current.WIND))
                move(e, f.along().scale(Math.signum(f.rpm()) * (e instanceof Boat ? 0.09 : 0.07)).add(0, e instanceof Boat ? 0 : 0.03, 0));
        }
    }

    private static void move(Entity e, Vec3 by) {
        e.setDeltaMovement(e.getDeltaMovement().add(by));
        e.hasImpulse = true;
    }

    private static void cook(ServerLevel level, ItemEntity e) {
        int done = e.getPersistentData().getInt(COOKING) + 1;
        e.getPersistentData().putInt(COOKING, done);
        if (done < 12)
            return;
        List<ItemStack> made = Loot.smelt(level, e.getItem());
        e.getPersistentData().remove(COOKING);
        if (made == null || made.isEmpty())
            return;
        e.setItem(made.getFirst().copyWithCount(Math.min(made.getFirst().getMaxStackSize(), made.getFirst().getCount())));
        level.sendParticles(new GlowOptions(GlowOptions.Look.EMBER, Current.EMBER.color, 0.14F, 20), e.getX(), e.getY() + 0.3, e.getZ(), 10, 0.2, 0.2, 0.2, 0.03);
        level.playSound(null, e.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.5F);
    }

    // ------------------------------------------------------------------ the light of the Sky

    /** Under a Sky line, and around whatever carries one, no monster appears at the surface. */
    public static void onSpawn(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || !(event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) || !(event.getLevel() instanceof ServerLevel level))
            return;
        BlockPos at = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) > at.getY() + 1)
            return;
        if (MapLines.above(level, Current.SKY, at.getX(), at.getZ(), 14) || Breath.at(level, at).contains(Current.SKY))
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    /** Land that older versions had burnt or paled. It heals under any current. */
    public static boolean isSpoiled(BlockState s) {
        return s.is(Stuff.SCORCHED_GROUND.get()) || s.is(Stuff.PALE_GROUND.get());
    }

    private Land() {}
}
