package dev.gyromancy.entity;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.world.Flows;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A spell wheel as large as a house, and alive. It can be read: the rune at the top is what comes next.
 * It reads slowly, then reverses and wakes its silent runes, then drinks the charge of those who fight it, then stands still.
 */
public class Keeper extends PathfinderMob {
    public enum Phase { READING, TURNING, DRAINING, STILL, FREED }

    /** Sunwise runes stand on even places, widdershins runes on odd ones. */
    public static final List<Glyph> WHEEL = List.of(Glyph.FLAME, Glyph.FROST, Glyph.PUSH, Glyph.PULL, Glyph.STORM, Glyph.SLAM, Glyph.LIFT, Glyph.WITHER);

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.INT);
    /** Runes passed since it woke. Counts down when it turns the other way. */
    private static final EntityDataAccessor<Integer> TURN = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> FRIEND = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.OPTIONAL_UUID);

    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private BlockPos home = BlockPos.ZERO;
    private int wait = 80;
    /** The angle of the wheel, kept by the client. */
    public float angle, angleBefore;

    public Keeper(EntityType<? extends Keeper> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 300;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 0);
        builder.define(TURN, 0);
        builder.define(FRIEND, Optional.empty());
    }

    public void settle(BlockPos home) {
        this.home = home;
    }

    public Phase phase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    public boolean isFreed() {
        return phase() == Phase.FREED;
    }

    /** True while the wheel turns clockwise, so that even runes speak. */
    public boolean sunwise() {
        return phase() == Phase.READING || phase() == Phase.DRAINING && entityData.get(TURN) % 2 == 0;
    }

    /** The place on the wheel that is at the top. */
    public int top() {
        return Math.floorMod(entityData.get(TURN) * 2 + (sunwise() ? 0 : 1), WHEEL.size());
    }

    private void enter(Phase phase) {
        entityData.set(PHASE, phase.ordinal());
        wait = 60;
        level().playSound(null, blockPosition(), Gyromancy.ZENITH_SOUND.get(), SoundSource.HOSTILE, 3, phase == Phase.STILL ? 1.4F : 0.6F + phase.ordinal() * 0.1F);
        for (ServerPlayer p : bar.getPlayers())
            p.displayClientMessage(Component.translatable("gyromancy.keeper." + phase.name().toLowerCase(java.util.Locale.ROOT)), phase != Phase.STILL);
    }

    // ------------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            angleBefore = angle;
            float speed = switch (phase()) {
                case READING -> 1.2F;
                case TURNING -> -2.4F;
                case DRAINING -> sunwise() ? 4 : -4;
                case STILL -> 0;
                case FREED -> 1.5F;
            };
            angle += speed;
            if (phase() != Phase.STILL && random.nextInt(2) == 0)
                level().addParticle(new GlowOptions(GlowOptions.Look.SPARK, isFreed() ? 0xFFE0A0 : 0xD9B8FF, 0.12F * getScale() + 0.03F, 30), getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.01, 0);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (isFreed()) {
            guard();
            return;
        }
        bar.setProgress(getHealth() / getMaxHealth());
        if (home.equals(BlockPos.ZERO))
            home = blockPosition();
        Vec3 seat = home.getBottomCenter().add(0, Math.sin(tickCount * 0.03) * 0.6, 0);
        setPos(position().add(seat.subtract(position()).scale(0.05)));
        LivingEntity target = target();
        if (target != null) {
            getLookControl().setLookAt(target);
            float yaw = (float) Math.toDegrees(Math.atan2(getX() - target.getX(), target.getZ() - getZ()));
            setYRot(net.minecraft.util.Mth.rotLerp(0.06F, getYRot(), yaw));
            yBodyRot = yHeadRot = getYRot();
        } else if (tickCount % 20 == 0 && phase() != Phase.STILL)
            heal(6);
        if (phase() == Phase.STILL || target == null || --wait > 0)
            return;
        Phase should = getHealth() < getMaxHealth() * 0.33F ? Phase.DRAINING : getHealth() < getMaxHealth() * 0.66F ? Phase.TURNING : Phase.READING;
        if (should != phase()) {
            enter(should);
            return;
        }
        Glyph g = WHEEL.get(top());
        MobSpells.cast(this, g, target, phase() == Phase.READING ? 9 : 12);
        if (phase() == Phase.DRAINING) {
            drink();
            // Two runes at once: the one on top and the one below it.
            MobSpells.cast(this, WHEEL.get((top() + 4) % WHEEL.size()), target, 9);
        }
        entityData.set(TURN, entityData.get(TURN) + 1);
        wait = switch (phase()) {
            case READING -> 58;
            case TURNING -> 40;
            default -> 34;
        };
    }

    @Nullable
    private LivingEntity target() {
        return level().players().stream().filter(p -> !p.isCreative() && !p.isSpectator() && p.isAlive() && p.distanceToSqr(this) < 48 * 48).min(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
    }

    /** It drinks from every wand around it, except where a line keeps them full. */
    private void drink() {
        for (ServerPlayer p : ((ServerLevel) level()).getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(28))) {
            ItemStack wand = CastHandler.heldWand(p);
            if (wand.isEmpty() || p.isCreative() || Flows.drink((ServerLevel) level(), p.blockPosition()) > 0.2F)
                continue;
            int drunk = Math.min(WandItem.charge(wand), WandItem.maxCharge(wand) / 12);
            if (drunk <= 0)
                continue;
            WandItem.setCharge(wand, WandItem.charge(wand) - drunk);
            MobSpells.show((ServerLevel) level(), FxKind.BEAM, p.getEyePosition().add(0, -0.4, 0), getBoundingBox().getCenter(), 0.08F, Glyph.IMPLODE, 14);
            heal(3);
        }
    }

    // ------------------------------------------------------------------ the end, and what comes after

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return super.hurt(source, amount);
        if (isFreed())
            return false;
        if (phase() == Phase.STILL) {
            // Only a blow of the hand ends it: a spell that still burns must not decide in the place of the player.
            if (!level().isClientSide && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof ServerPlayer player && tickCount > stillSince + 40)
                slain(player);
            return false;
        }
        if (amount >= getHealth()) {
            if (!level().isClientSide) {
                setHealth(1);
                stillSince = tickCount;
                enter(Phase.STILL);
            }
            return true;
        }
        return super.hurt(source, Math.min(amount, 40));
    }

    private int stillSince;

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (phase() != Phase.STILL || !player.getItemInHand(hand).isEmpty())
            return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            entityData.set(FRIEND, Optional.of(p.getUUID()));
            enter(Phase.FREED);
            p.displayClientMessage(Component.translatable("gyromancy.keeper.freed"), false);
            p.setData(Stuff.KEEPER_FATE, 1);
            dev.gyromancy.glyph.Unlocks.award(p, "keeper");
            spawnAtLocation(Stuff.HEARTGLASS.get());
            var scale = getAttribute(Attributes.SCALE);
            if (scale != null)
                scale.setBaseValue(0.28);
            setHealth(getMaxHealth());
            bar.removeAllPlayers();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void slain(ServerPlayer player) {
        player.setData(Stuff.KEEPER_FATE, 2);
        dev.gyromancy.glyph.Unlocks.award(player, "keeper");
        spawnAtLocation(Stuff.HEARTGLASS.get());
        spawnAtLocation(Stuff.KEEPER_HALO.get());
        MobSpells.show((ServerLevel) level(), FxKind.PILLAR, position(), new Vec3(0, 1, 0), 4, Glyph.WITHER, 40);
        level().playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3, 0.5F);
        super.hurt(damageSources().genericKill(), Float.MAX_VALUE);
    }

    /** A freed Keeper flies beside its friend, and nothing hostile gets close. */
    private void guard() {
        Player friend = entityData.get(FRIEND).map(level()::getPlayerByUUID).orElse(null);
        if (friend == null)
            return;
        // It shares what it holds: the wands of its friend fill up slowly.
        if (tickCount % 20 == 0)
            for (ItemStack s : friend.getInventory().items)
                if (s.getItem() instanceof WandItem && WandItem.charge(s) < WandItem.maxCharge(s))
                    WandItem.setCharge(s, WandItem.charge(s) + Math.max(3, WandItem.maxCharge(s) / 60));
        double a = tickCount * 0.02;
        Vec3 beside = friend.position().add(Math.cos(a) * 2.6, 2.4 + Math.sin(tickCount * 0.05) * 0.25, Math.sin(a) * 2.6);
        if (beside.distanceToSqr(position()) > 40 * 40)
            setPos(beside);
        else
            setPos(position().add(beside.subtract(position()).scale(0.08)));
        setYRot(friend.getYRot());
        yBodyRot = yHeadRot = getYRot();
        if (tickCount % 30 != 0)
            return;
        level().getEntitiesOfClass(LivingEntity.class, friend.getBoundingBox().inflate(16), e -> e instanceof Enemy && e.isAlive() && hasLineOfSight(e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(friend))).ifPresent(e -> {
                    MobSpells.show((ServerLevel) level(), FxKind.BEAM, getBoundingBox().getCenter(), e.getBoundingBox().getCenter(), 0.1F, Glyph.LIGHT, 12);
                    e.hurt(damageSources().indirectMagic(this, friend), 14);
                });
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!isFreed())
            bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", entityData.get(PHASE));
        tag.put("Home", NbtUtils.writeBlockPos(home));
        entityData.get(FRIEND).ifPresent(f -> tag.putUUID("Friend", f));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PHASE, tag.getInt("Phase"));
        NbtUtils.readBlockPos(tag, "Home").ifPresent(p -> home = p);
        if (tag.hasUUID("Friend"))
            entityData.set(FRIEND, Optional.of(tag.getUUID("Friend")));
        bar.setName(getDisplayName());
    }
}
