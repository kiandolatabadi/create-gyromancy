package dev.gyromancy.entity;

import dev.gyromancy.Stuff;
import dev.gyromancy.net.GlowOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A slow beast with crystals on its back. It eats shards, sheds dust, and amethyst grows faster beside it. */
public class Grazer extends TamableAnimal {
    private static final EntityDataAccessor<Integer> MEALS = SynchedEntityData.defineId(Grazer.class, EntityDataSerializers.INT);
    private static final int TRUST = 3, DUST_EVERY = 2400;
    private int dust = DUST_EVERY;

    public Grazer(EntityType<? extends Grazer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MEALS, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new BreedGoal(this, 1));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.2, 14, 4));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    /** Three shards make a friend, always. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTame() && isFood(stack)) {
            if (level() instanceof ServerLevel) {
                usePlayerItem(player, hand, stack);
                entityData.set(MEALS, entityData.get(MEALS) + 1);
                playSound(SoundEvents.CALCITE_BREAK, 1, 0.8F);
                boolean friends = entityData.get(MEALS) >= TRUST && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player);
                if (friends)
                    tame(player);
                level().broadcastEntityEvent(this, friends ? (byte) 7 : (byte) 6);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isOwnedBy(player) && isFood(stack) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                usePlayerItem(player, hand, stack);
                heal(8);
                dust = Math.min(dust, 200);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player) && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide)
                setOrderedToSit(!isOrderedToSit());
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return result;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(24) == 0)
                level().addParticle(new GlowOptions(GlowOptions.Look.SPARK, 0xD9B8FF, 0.06F, 24), getRandomX(0.5), getY() + 1.1, getRandomZ(0.5), 0, 0.01, 0);
            return;
        }
        if (isAlive() && !isBaby() && --dust <= 0) {
            dust = DUST_EVERY;
            spawnAtLocation(Stuff.AMETHYST_DUST.get());
            playSound(SoundEvents.AMETHYST_BLOCK_STEP, 1, 1.2F);
        }
        if (tickCount % 40 == 0 && level() instanceof ServerLevel server)
            for (int i = 0; i < 24; i++) {
                BlockPos p = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(6) - 2, random.nextInt(9) - 4);
                BlockState s = level().getBlockState(p);
                if (s.is(Blocks.BUDDING_AMETHYST))
                    s.randomTick(server, p, random);
            }
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Grazer young = Stuff.GRAZER.get().create(level);
        if (young != null && getOwner() instanceof Player owner)
            young.tame(owner);
        return young;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Meals", entityData.get(MEALS));
        tag.putInt("Dust", dust);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(MEALS, tag.getInt("Meals"));
        dust = tag.contains("Dust") ? tag.getInt("Dust") : DUST_EVERY;
    }
}
