package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Unlocks;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The feats that Minecraft has no advancement for, and what being a god or a giant changes about pain. */
public final class Feats {
    private static final float FALL = 100;
    private static final Map<UUID, Float> FALLING = new HashMap<>();

    static void forget() {
        FALLING.clear();
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer)) {
            if (event.getEntity().getType() == EntityType.WARDEN)
                Unlocks.award(p, "warden");
            if (event.getEntity().getType() == EntityType.WITHER)
                Unlocks.award(p, "wither");
        }
        FALLING.remove(event.getEntity().getUUID());
    }

    /** Whoever has done it before the feats existed. */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (p.getStats().getValue(Stats.ENTITY_KILLED.get(EntityType.WARDEN)) > 0)
                Unlocks.award(p, "warden");
            if (p.getStats().getValue(Stats.ENTITY_KILLED.get(EntityType.WITHER)) > 0)
                Unlocks.award(p, "wither");
            if (p.getData(dev.gyromancy.Stuff.KEEPER_FATE) != 0)
                Unlocks.award(p, "keeper");
        }
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer)
            return;
        float now = p.fallDistance, before = FALLING.getOrDefault(p.getUUID(), 0F);
        if (now > 3)
            FALLING.put(p.getUUID(), Math.max(now, before));
        else if (before > 0) {
            FALLING.remove(p.getUUID());
            if (before >= FALL && p.isAlive() && !p.getAbilities().flying)
                Unlocks.award(p, "fall");
        }
    }

    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity t = event.getEntity();
        if (event.getSource().getDirectEntity() instanceof FallingBlockEntity f && f.getPersistentData().getBoolean(Legends.ORE) && !(t instanceof Enemy))
            event.setCanceled(true);
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return;
        if (t.hasEffect(Gyromancy.APOTHEOSIS))
            event.setCanceled(true);
        // A giant doesn't fall, and doesn't choke in a hedge.
        if (t.hasEffect(Gyromancy.COLOSSUS) && (event.getSource().is(DamageTypeTags.IS_FALL) || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)))
            event.setCanceled(true);
    }

    /** The fist of a giant sends everyone flying. */
    public static void onAttack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.hasEffect(Gyromancy.COLOSSUS) && event.getTarget() instanceof LivingEntity hit)
            for (LivingEntity o : p.level().getEntitiesOfClass(LivingEntity.class, hit.getBoundingBox().inflate(4), o -> o != p && !Targets.isAlly(p, o))) {
                var way = o.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                Later.in(p.serverLevel(), 1, () -> {
                    Effects.drag(o, way.scale(2.2).add(0, 1.1, 0));
                    if (o != hit)
                        o.hurt(p.damageSources().playerAttack(p), 14);
                });
                p.level().playSound(null, o.blockPosition(), net.minecraft.sounds.SoundEvents.MACE_SMASH_AIR, net.minecraft.sounds.SoundSource.PLAYERS, 1.5F, 0.6F);
            }
    }

    private Feats() {}
}
