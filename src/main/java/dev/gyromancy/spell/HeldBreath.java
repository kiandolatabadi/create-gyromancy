package dev.gyromancy.spell;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Stopped time. Creatures, arrows, sparks and falling things hang where they are; players, ships and machines go on. */
public final class HeldBreath {
    static final double REACH = 48;
    /** The Legends running now, on the server and on the client of the same process. */
    private static final List<LegendEntity> RUNNING = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Map<LivingEntity, Float> OWED = new HashMap<>();

    static void forget() {
        RUNNING.clear();
        OWED.clear();
    }

    /** Called by whoever ticks the Legend, on both sides. */
    public static void run(LegendEntity e) {
        if (!RUNNING.contains(e))
            RUNNING.add(e);
    }

    public static boolean holds(Entity e) {
        if (RUNNING.isEmpty() || e instanceof Player || e instanceof LegendEntity || e.hasControllingPassenger())
            return false;
        if (!(e instanceof LivingEntity || e instanceof Projectile || e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof FallingBlockEntity || e instanceof PrimedTnt || e instanceof AreaEffectCloud))
            return false;
        // Something thrown by a player still leaves the hand before it stops.
        if (e instanceof Projectile p && (e instanceof SpellEntity || p.getOwner() instanceof Player && e.tickCount < 4))
            return false;
        RUNNING.removeIf(Entity::isRemoved);
        for (LegendEntity l : RUNNING)
            if (l.level() == e.level() && l.position().distanceToSqr(e.position()) < REACH * REACH)
                return true;
        return false;
    }

    public static void onTick(EntityTickEvent.Pre event) {
        if (!RUNNING.isEmpty() && holds(event.getEntity())) {
            Entity e = event.getEntity();
            e.setOldPosAndRot();
            if (e instanceof LivingEntity l) {
                l.yBodyRotO = l.yBodyRot;
                l.yHeadRotO = l.yHeadRot;
            }
            event.setCanceled(true);
        }
    }

    /** Blows struck in stopped time are felt when it starts again, all at once. */
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity t = event.getEntity();
        if (t.level().isClientSide || RUNNING.isEmpty() || !holds(t) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            return;
        OWED.merge(t, event.getAmount(), Float::sum);
        event.setCanceled(true);
        if (t.level() instanceof net.minecraft.server.level.ServerLevel level) {
            Vec3 at = t.getBoundingBox().getCenter();
            level.sendParticles(new dev.gyromancy.net.GlowOptions(dev.gyromancy.net.GlowOptions.Look.SHARD, 0xE0305A, 0.2F, 40), at.x, at.y, at.z, 6, 0.3, 0.4, 0.3, 0.01);
        }
    }

    static void end(LegendEntity e) {
        RUNNING.remove(e);
        DamageSource source = Effects.source(e.k);
        for (var owed : List.copyOf(OWED.entrySet())) {
            LivingEntity t = owed.getKey();
            if (t.isAlive() && !holds(t)) {
                OWED.remove(t);
                t.invulnerableTime = 0;
                t.hurt(source, owed.getValue());
                e.src.show(dev.gyromancy.net.Payloads.FxKind.BURST, t.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 1.5F, 0xE0305A, 0xFFFFFF, 14, List.of());
            } else if (!t.isAlive())
                OWED.remove(t);
        }
    }

    private HeldBreath() {}
}
