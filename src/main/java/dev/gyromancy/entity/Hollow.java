package dev.gyromancy.entity;

import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/** A shell left behind where the land was drained. It is empty and hungry for charge. */
public class Hollow extends Monster {
    public Hollow(EntityType<? extends Hollow> type, Level level) {
        super(type, level);
        xpReward = 10;
        moveControl = new FlyingMoveControl(this, 20, true);
        setPathfindingMalus(PathType.LAVA, 0);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
        wings.setCanOpenDoors(false);
        wings.setCanFloat(true);
        return wings;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Empty as they are, currents carry them along. Only prey makes them leave the line. */
    private final class Drift extends Goal {
        private Flow flow;

        Drift() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || tickCount % 10 != 0 || !(level() instanceof ServerLevel server))
                return false;
            flow = Flows.at(server, blockPosition(), Flows.REACH);
            return flow != null;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && flow != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (tickCount % 5 == 0)
                flow = Flows.at((ServerLevel) level(), blockPosition(), Flows.REACH);
            if (flow == null)
                return;
            Vec3 back = flow.point().add(0, -1 + Math.sin(tickCount * 0.05 + getId()) * 0.6, 0).subtract(position()).scale(0.035);
            Vec3 way = flow.along().scale(flow.rpm() < 0 ? -1 : 1), go = way.scale(0.05 + Math.abs(flow.rpm()) * 0.0012).add(back);
            setDeltaMovement(getDeltaMovement().scale(0.8).add(go.scale(0.6)));
            setYRot(Mth.rotLerp(0.1F, getYRot(), (float) Math.toDegrees(Mth.atan2(-way.x, way.z))));
            yBodyRot = getYRot();
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FLYING_SPEED, 0.45).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, new Drift());
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.7));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Its touch drinks the wand, and what it drinks heals it. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player player) {
            ItemStack wand = CastHandler.heldWand(player);
            if (!wand.isEmpty()) {
                int drunk = Math.min(WandItem.charge(wand), Math.max(20, WandItem.maxCharge(wand) / 10));
                WandItem.setCharge(wand, WandItem.charge(wand) - drunk);
                heal(drunk > 0 ? 4 : 0);
            }
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextInt(3) == 0)
            level().addParticle(new GlowOptions(GlowOptions.Look.SMOKE, random.nextBoolean() ? 0x2A1838 : 0x6A3A90, 0.16F, 26), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
