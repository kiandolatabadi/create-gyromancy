package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The dragon of a Legend: it flies where its rider looks, breathes fire on command, and fades when its time is up. */
public class SpectralDragon extends Mob {
    private static final int LIFE = 20 * 90, BREATH = 22;
    private static final double SPEED = 1.35;

    /** Where it has been, kept by whoever draws it: the neck and the tail follow. */
    public Object drawing;
    private Strike k;
    /** The game time until which it breathes. */
    private long breathing;

    public SpectralDragon(EntityType<? extends SpectralDragon> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1);
    }

    static void ride(Strike k, SpectralDragon dragon) {
        dragon.k = k;
        dragon.moveTo(k.caster.getX(), k.caster.getY() + 0.6, k.caster.getZ(), k.caster.getYRot(), 0);
        k.level.addFreshEntity(dragon);
        k.caster.stopRiding();
        k.caster.startRiding(dragon, true);
        dragon.setDeltaMovement(0, 0.9, 0);
    }

    @Override
    protected void registerGoals() {}

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float scale) {
        return new Vec3(0, size.height() * 0.92, -0.2 * scale).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Whoever rides decides, on their own screen: that is why it answers at once. */
    @Override
    public void travel(Vec3 input) {
        if (!(getControllingPassenger() instanceof Player rider)) {
            super.travel(input);
            return;
        }
        float turn = Mth.approachDegrees(getYRot(), rider.getYRot(), 9);
        setYRot(turn);
        yRotO = yBodyRot = yHeadRot = turn;
        setXRot(Mth.approachDegrees(getXRot(), rider.getXRot(), 6));
        if (isControlledByLocalInstance()) {
            Vec3 want = rider.zza > 0 ? rider.getLookAngle().scale(SPEED) : rider.zza < 0 ? rider.getLookAngle().scale(-0.4) : new Vec3(0, Math.sin(tickCount * 0.1) * 0.03, 0);
            if (rider.xxa != 0)
                want = want.add(rider.getLookAngle().cross(new Vec3(0, 1, 0)).normalize().scale(-0.5 * Math.signum(rider.xxa)));
            // Against a slope it climbs instead of stopping.
            if (horizontalCollision && rider.zza > 0)
                want = want.add(0, 0.9, 0);
            setDeltaMovement(getDeltaMovement().lerp(want, 0.14));
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(false);
    }

    /** The rider holds the button. */
    public void breathe(ServerPlayer who) {
        if (getControllingPassenger() == who)
            breathing = level().getGameTime() + 6;
    }

    @Override
    public void tick() {
        super.tick();
        resetFallDistance();
        if (!(level() instanceof ServerLevel server))
            return;
        if (k == null || tickCount > LIFE || getFirstPassenger() == null && tickCount > 20) {
            fade();
            return;
        }
        if (getFirstPassenger() instanceof LivingEntity rider)
            Effects.keepSafe(rider, 60);
        if (tickCount == LIFE - 100 && getFirstPassenger() instanceof ServerPlayer p)
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("gyromancy.legend.dragon_fades"), true);
        if (tickCount % 26 == 0)
            server.playSound(null, this, SoundEvents.ENDER_DRAGON_FLAP, net.minecraft.sounds.SoundSource.PLAYERS, 1.4F, 0.9F);
        if (breathing > server.getGameTime() && getFirstPassenger() instanceof ServerPlayer rider)
            Later.safely(() -> fire(server, rider));
    }

    private void fire(ServerLevel server, ServerPlayer rider) {
        Vec3 dir = rider.getLookAngle(), mouth = position().add(0, 1.6, 0).add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(4.6));
        if (tickCount % 10 == 0)
            server.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.6F);
        for (int i = 0; i < 9; i++) {
            Vec3 v = dir.add(random.nextGaussian() * 0.09, random.nextGaussian() * 0.09, random.nextGaussian() * 0.09).scale(1.1 + random.nextDouble() * 0.5);
            server.sendParticles(i % 3 == 0 ? ParticleTypes.DRAGON_BREATH : ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 1);
        }
        k.src.show(dev.gyromancy.net.Payloads.FxKind.BEAM, mouth, mouth.add(dir.scale(BREATH * 0.7)), 0.5F, 0xFF7A2A, 0xB05CFF, 4, List.of(Glyph.FLAME));
        if (tickCount % 4 != 0)
            return;
        for (Entity e : Targets.around(k.src, mouth.add(dir.scale(BREATH / 2.0)), BREATH / 2.0 + 2)) {
            Vec3 way = e.getBoundingBox().getCenter().subtract(mouth);
            if (Legends.foe(k, e) && way.normalize().dot(dir) > 0.9) {
                Effects.hurt(k, (LivingEntity) e, 7 * k.power);
                e.igniteForSeconds(6);
            }
        }
        var hit = server.clip(new net.minecraft.world.level.ClipContext(mouth, mouth.add(dir.scale(BREATH)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS)
            for (int i = 0; i < 4; i++) {
                BlockPos p = hit.getBlockPos().relative(hit.getDirection()).offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
                if (Rulebook.legendsBreak() && server.isEmptyBlock(p) && Effects.mayChange(k, p) && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(server, p, net.minecraft.core.Direction.UP))
                    server.setBlockAndUpdate(p, net.minecraft.world.level.block.BaseFireBlock.getState(server, p));
            }
    }

    private void fade() {
        for (Entity e : List.copyOf(getPassengers())) {
            e.stopRiding();
            if (e instanceof LivingEntity l) {
                Effects.give(l, net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0);
                Effects.keepSafe(l, 200);
            }
        }
        if (k != null)
            k.src.show(dev.gyromancy.net.Payloads.FxKind.BURST, position().add(0, 1.5, 0), new Vec3(0, 1, 0), 5, 0xB05CFF, 0xFF7A2A, 20, List.of(Glyph.SUMMON));
        discard();
    }

    @Override
    public void onPassengerTurned(Entity rider) {}

    @Override
    protected void removePassenger(Entity rider) {
        super.removePassenger(rider);
        if (!level().isClientSide && rider instanceof LivingEntity l && k != null) {
            Effects.give(l, net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0);
            Effects.keepSafe(l, 200);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200 * 200;
    }
}
