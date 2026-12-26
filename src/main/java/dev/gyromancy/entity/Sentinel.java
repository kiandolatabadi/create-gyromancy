package dev.gyromancy.entity;

import dev.gyromancy.glyph.Glyph;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A guard of stone with a small spell wheel on its chest. The rune on top is the next one it casts. */
public class Sentinel extends Monster {
    private static final EntityDataAccessor<Integer> NEXT = SynchedEntityData.defineId(Sentinel.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SET = SynchedEntityData.defineId(Sentinel.class, EntityDataSerializers.INT);
    private static final List<List<Glyph>> WHEELS = List.of(List.of(Glyph.FLAME, Glyph.PUSH, Glyph.STORM), List.of(Glyph.FROST, Glyph.PULL, Glyph.SLAM), List.of(Glyph.LIFT, Glyph.HARM, Glyph.WITHER));

    public Sentinel(EntityType<? extends Sentinel> type, Level level) {
        super(type, level);
        xpReward = 25;
        if (!level.isClientSide)
            entityData.set(SET, random.nextInt(WHEELS.size()));
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(NEXT, 0);
        builder.define(SET, 0);
    }

    public List<Glyph> wheel() {
        return WHEELS.get(Math.floorMod(entityData.get(SET), WHEELS.size()));
    }

    public int next() {
        return entityData.get(NEXT);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1, false));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private class CastGoal extends Goal {
        private int wait = 40, still;

        CastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && --wait <= 0 && getSensing().hasLineOfSight(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return still > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            getNavigation().stop();
            still = MobSpells.cast(Sentinel.this, wheel().get(next() % 3), target, 6);
            entityData.set(NEXT, next() + 1);
            wait = 45;
        }

        @Override
        public void tick() {
            still--;
            if (getTarget() != null)
                getLookControl().setLookAt(getTarget());
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DEEPSLATE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Wheel", entityData.get(SET));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SET, tag.getInt("Wheel"));
    }
}
