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
                if (charm == Reaction.FIRE_BOLT) {
                    // It bursts, and whoever stands beside catches fire too.
                    k.src.show(FxKind.BURST, k.center, k.dir, 1.6F, Glyph.FLAME.color, 0xFFD27A, 10, List.of(Glyph.FLAME));
                    for (LivingEntity o : foes(k, 2.2, t)) {
                        Effects.hurt(k, o, 2 * k.power);
                        o.igniteForSeconds(2 * k.duration);
                    }
                }
                Effects.sound(k, SoundEvents.FIRECHARGE_USE, 0.4F, 1.4F);
            }
            case ICE_SHARD -> {
                if (t != null)
                    Effects.give(t, MobEffects.MOVEMENT_SLOWDOWN, 3 * time, 1);
                if (spot != null)
                    Effects.block(Glyph.FROST, k, spot, k.power);
                // The shard breaks, and its splinters look for three more.
                foes(k, 5, t).stream().limit(3).forEach(o -> {
                    k.src.show(FxKind.ARC, k.center, o.getBoundingBox().getCenter(), 0.06F, Glyph.FROST.color, 0xFFFFFF, 8, List.of());
                    Effects.hurt(k, o, 2 * k.power);
                    Effects.give(o, MobEffects.MOVEMENT_SLOWDOWN, 2 * time, 1);
                });
                Effects.sound(k, SoundEvents.PLAYER_HURT_FREEZE, 0.5F, 1.3F);
            }
            case HOOKSHOT -> {
                Effects.sound(k, SoundEvents.CHAIN_PLACE, 1, 0.8F);
                if (t != null)
                    Effects.push(k, t, k.caster.getEyePosition().subtract(t.position()).scale(0.16 * k.power).add(0, 0.3, 0));
                else if (spot != null && k.caster.level() == k.level && k.caster.connection != null)
                    reel(k, k.center.add(Vec3.atLowerCornerOf(spot.face().getNormal()).scale(0.7)), 0);
            }
            case DRILL_BOLT -> {
                if (spot != null)
                    drill(k, spot.pos(), net.minecraft.core.Direction.getNearest(k.dir), Math.round(8 * k.power), 0);
                else if (t != null)
                    Effects.hurt(k, t, 4 * k.power);
            }
            case CANNONBALL -> {
                k.src.show(FxKind.BURST, k.center, k.dir, 3.2F, Glyph.SLAM.color, 0x4A3A2C, 14, List.of(Glyph.SLAM));
                Effects.sound(k, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.8F);
                for (LivingEntity o : foes(k, 3.6, null)) {
                    Effects.hurt(k, o, 6 * k.power);
                    Effects.push(k, o, o.position().subtract(k.center).multiply(1, 0, 1).normalize().scale(0.7).add(0, 0.55, 0));
                }
                if (spot != null)
                    for (Spot s : Targets.disc(spot, 1.6F))
                        Effects.block(Glyph.SLAM, k, s, k.power);
            }
            case SIPHON -> {
                if (t == null || t == k.caster)
                    break;
                float dealt = Effects.hurt(k, t, 4 * k.power);
                k.caster.heal(1 + dealt * 0.6F);
                k.src.show(FxKind.BEAM, k.center, k.caster.getBoundingBox().getCenter().add(0, 0.2, 0), 0.08F, 0xE0305A, Glyph.MEND.color, 16, List.of(Glyph.MEND));
                Effects.sound(k, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 0.7F);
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

    /** Whoever is close and isn't a friend, the closest first. */
    private static List<LivingEntity> foes(Strike k, double reach, @Nullable LivingEntity but) {
        return Targets.around(k.src, k.center, reach).stream().filter(e -> e instanceof LivingEntity && e != but && e != k.caster && !Targets.isAlly(k.caster, e))
                .map(LivingEntity.class::cast).sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(k.center))).toList();
    }

    /** The chain pulls until you are there, or until you sneak. */
    private static void reel(Strike k, Vec3 to, int tick) {
        Vec3 way = to.subtract(k.caster.getBoundingBox().getCenter());
        if (tick > 60 || k.src.isGone() || k.caster.isShiftKeyDown() || way.length() < 1.6)
            return;
        k.caster.setDeltaMovement(way.normalize().scale(Math.min(1.7 * k.power, 0.35 + way.length() * 0.2)));
        k.caster.hurtMarked = true;
        Effects.keepSafe(k.caster, 80);
        if (tick % 4 == 0)
            k.src.show(FxKind.BEAM, k.caster.getBoundingBox().getCenter(), to, 0.045F, Glyph.PULL.color, 0xFFFFFF, 6, List.of());
        Later.in(k.level, 1, () -> reel(k, to, tick + 1));
    }

    /** Bores a tunnel three wide, one step a tick. */
    private static void drill(Strike k, net.minecraft.core.BlockPos at, net.minecraft.core.Direction way, int left, int tick) {
        if (left <= 0 || k.src.isGone())
            return;
        boolean any = false;
        for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1)))
            if (p.get(way.getAxis()) == at.get(way.getAxis()))
                any |= Loot.breakBlock(k, p.immutable(), 0);
        k.src.show(FxKind.IMPACT, at.getCenter(), Vec3.atLowerCornerOf(way.getNormal()), 1.5F, Glyph.BREAK.color, 0xFFD27A, 8, List.of());
        if (any || tick == 0)
            Later.in(k.level, 1, () -> drill(k, at.relative(way), way, left - 1, tick + 1));
    }

    /** Portals, updrafts and bridges stay between where the beam left and where it ended. */
    static void stretch(Reaction charm, Source src, Shot s, Vec3 end, float wide) {
        Vec3 dir = src.dir(), from = src.eyes().add(dir.scale(1.6)), to = end.subtract(dir.scale(charm == Reaction.PORTAL ? 0.7 : 0));
        if (from.distanceTo(to) < 3)
            return;
        int life = Math.round(LASTS * (float) Math.pow(2, s.count(Glyph.LONGER) + s.shaped(Glyph.LONGER)) * src.gifts().lasting());
        src.show(FxKind.BEAM, src.tip(), end, 0.12F * wide, s.effects().getFirst().color, 0xFFFFFF, 16, s.effects());
        if (charm == Reaction.ICE_BRIDGE)
            bridge(src, s, end, life);
        else if (charm == Reaction.PORTAL)
            portal(src, from, to, dir, 1.15F * wide, life, 0);
        else
            draft(src, from.subtract(dir), to, dir, 1.3F * wide * (1 + 0.5F * s.shaped(Glyph.FASTER)), 0.55 * Math.pow(1.4, s.shaped(Glyph.STRONGER) + s.count(Glyph.STRONGER) + s.shaped(Glyph.FASTER)), life, 0);
    }

    /** Ice grows from your feet to where the beam has ended, two blocks a tick. */
    private static void bridge(Source src, Shot s, Vec3 end, int life) {
        Strike k = Strike.context(src, s, end, src.dir(), 1, Strike.Reach.FILL);
        Vec3 from = (src.self() != null ? src.self().position() : src.pos()).add(0, -0.6, 0), way = end.add(0, -0.4, 0).subtract(from);
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
        int steps = (int) Math.min(64, way.length()) * 2;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(way.normalize().scale(i / 2.0));
            Later.in(src.level(), 1 + i / 4, () -> {
                for (int w = -1; w <= 1; w++)
                    Effects.ward(k, net.minecraft.core.BlockPos.containing(p.add(side.scale(w))), Math.round(life / k.duration) + 160);
                Effects.sparkle(k, p.add(0, 1, 0), Glyph.FROST, 3);
            });
        }
        Effects.sound(k, SoundEvents.GLASS_PLACE, 1, 0.7F);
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
