package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Spot;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Projectiles that have taken an effect into themselves. Each does something that an Impact can't, or does it cheaper and weaker. */
final class Charms {
    private static final int LASTS = 200, STEP = 2;
    private static final String CROSSED = "gyromancy_portal";

    /** What happens where the projectile hits. */
    static void strike(Reaction charm, Strike k, @Nullable Entity e, @Nullable Spot spot) {
        LivingEntity t = e instanceof LivingEntity l && (!Targets.isAlly(k.caster, l) || l == k.caster) ? l : null;
        int time = Math.round(20 * k.duration);
        switch (charm) {
            case FIRE_BOLT, FIRE_BEAM -> {
                if (t != null)
                    t.igniteForSeconds((charm == Reaction.FIRE_BOLT ? 2 : 1) * k.duration);
                if (spot != null)
                    Effects.block(Glyph.FLAME, k, spot, k.power);
                if (charm == Reaction.FIRE_BEAM)
                    for (Entity i : Targets.around(k.src, k.center, 1.5))
                        if (i instanceof ItemEntity item)
                            Effects.item(Glyph.FLAME, k, item, 1);
                Effects.sound(k, SoundEvents.FIRECHARGE_USE, 0.4F, 1.4F);
            }
            case ICE_SHARD -> {
                if (t != null)
                    Effects.give(t, MobEffects.MOVEMENT_SLOWDOWN, 3 * time, 1);
                if (spot != null)
                    Effects.block(Glyph.FROST, k, spot, k.power);
                Effects.sound(k, SoundEvents.PLAYER_HURT_FREEZE, 0.5F, 1.3F);
            }
            case ARC_BEAM -> {
                if (t != null)
                    Targets.around(k.src, k.center, 7).stream().filter(o -> o instanceof LivingEntity && o != t && !Targets.isAlly(k.caster, o))
                            .min(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(t))).ifPresent(o -> {
                                k.src.show(FxKind.ARC, k.center, o.getBoundingBox().getCenter(), 0.08F, Glyph.STORM.color, 0xFFFFFF, 10, List.of());
                                Effects.hurt(k, (LivingEntity) o, 2 * k.power);
                            });
            }
            case BLINK_BOLT -> {
                Vec3 out = spot != null ? k.center.add(Vec3.atLowerCornerOf(spot.face().getNormal()).scale(0.6)) : k.center.add(k.dir.scale(-1));
                if (k.caster.level() == k.level && k.caster.connection != null)
                    Effects.blink(k, k.caster, out);
            }
            default -> {}
        }
    }

    /** Portals and updrafts stay between where the beam left and where it ended. */
    static void stretch(Reaction charm, Source src, Shot s, Vec3 end, float wide) {
        Vec3 dir = src.dir(), from = src.eyes().add(dir.scale(1.6)), to = end.subtract(dir.scale(charm == Reaction.PORTAL ? 0.7 : 0));
        if (from.distanceTo(to) < 3)
            return;
        int life = Math.round(LASTS * (float) Math.pow(2, s.count(Glyph.LONGER) + s.shaped(Glyph.LONGER)) * src.gifts().lasting());
        src.show(FxKind.BEAM, src.tip(), end, 0.12F * wide, s.effects().getFirst().color, 0xFFFFFF, 16, s.effects());
        if (charm == Reaction.PORTAL)
            portal(src, from, to, dir, 1.15F * wide, life, 0);
        else
            draft(src, from.subtract(dir), to, dir, 1.3F * wide * (1 + 0.5F * s.shaped(Glyph.FASTER)), 0.55 * Math.pow(1.4, s.shaped(Glyph.STRONGER) + s.count(Glyph.STRONGER) + s.shaped(Glyph.FASTER)), life, 0);
    }

    private static void portal(Source src, Vec3 a, Vec3 b, Vec3 dir, float size, int life, int tick) {
        if (tick >= life || src.isGone())
            return;
        if (tick % 16 == 0)
            for (Vec3 p : new Vec3[] {a, b})
                src.show(FxKind.AREA, p, dir.scale(-1), size, Glyph.BLINK.color, Glyph.IMPLODE.color, 22, List.of(Glyph.BLINK, Glyph.BEAM));
        long now = src.level().getGameTime();
        for (int way = 0; way < 2; way++) {
            Vec3 in = way == 0 ? a : b, out = way == 0 ? b : a;
            for (Entity e : Targets.around(src, in, size)) {
                if (e.getPersistentData().getLong(CROSSED) > now || e instanceof SpellEntity)
                    continue;
                e.getPersistentData().putLong(CROSSED, now + 25);
                Vec3 to = out.add(dir.scale(way == 0 ? -1.2 : -1.6)).add(0, -e.getBbHeight() / 2, 0);
                if (!src.level().noCollision(e, e.getBoundingBox().move(to.subtract(e.position()))))
                    to = out.add(dir.scale(way == 0 ? -1.6 : 1.4)).add(0, -0.4, 0);
                src.show(FxKind.BLINK, e.position(), new Vec3(0, 1, 0), 1.2F, Glyph.BLINK.color, 0xFFFFFF, 14, List.of());
                e.teleportTo(to.x, to.y, to.z);
                e.resetFallDistance();
                src.level().playSound(null, to.x, to.y, to.z, SoundEvents.PLAYER_TELEPORT, net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.5F);
            }
        }
        Later.in(src.level(), STEP, () -> portal(src, a, b, dir, size, life, tick + STEP));
    }

    private static void draft(Source src, Vec3 a, Vec3 b, Vec3 dir, float size, double speed, int life, int tick) {
        if (tick >= life || src.isGone())
            return;
        if (tick % 10 == 0)
            src.show(FxKind.BEAM, a, b, 0.3F * size, Glyph.LIFT.color, 0xFFFFFF, 14, List.of());
        double length = a.distanceTo(b);
        for (Entity e : src.level().getEntities((Entity) null, new net.minecraft.world.phys.AABB(a, b).inflate(size), e -> e.isAlive() && !e.isSpectator() && !(e instanceof SpellEntity))) {
            Vec3 at = e.getBoundingBox().getCenter();
            double along = at.subtract(a).dot(dir);
            Vec3 middle = a.add(dir.scale(along));
            if (along < 0 || along > length || middle.distanceTo(at) > size)
                continue;
            // Carried along, and gently drawn to the middle of the stream.
            e.setDeltaMovement(dir.scale(speed).add(middle.subtract(at).scale(0.12)));
            e.hurtMarked = true;
            e.resetFallDistance();
            if (e instanceof LivingEntity l)
                Effects.keepSafe(l, 60);
        }
        Later.in(src.level(), STEP, () -> draft(src, a, b, dir, size, speed, life, tick + STEP));
    }

    private Charms() {}
}
