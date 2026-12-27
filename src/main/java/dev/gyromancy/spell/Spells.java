package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.glyph.Spell.Together;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Aim;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Plays back a spell that has already been read: one method per form or projectile, and nothing to interpret. */
public final class Spells {
    /** How far a bare hand reaches, how far eyes do, and how far Closest looks. */
    public static final double HAND = 5.5, SIGHT = 96, NEAR = 8, SHOT_NEAR = 24;
    /** What machines and released spells see: enough for what stands around them. */
    private static final double BLIND = 6, BLIND_GAZE = 12;
    private static final int GAZE_TICKS = 20;
    private static final float BLIND_BEAM = 22;
    private static final int BEAM_STAYS = 40, BEAM_BEAT = 10;

    public static void fire(Source src, Spell spell) {
        switch (spell) {
            case Together t -> {
                // Spells of a group that share their aim touch the very same thing, even when the first one changes it.
                Shot lead = null;
                Aim aim = null;
                for (Spell one : t.spells()) {
                    if (one instanceof Shot s && s.shape() == Glyph.TOUCH && s.legend() == null) {
                        if (lead == null || !s.sharesAim(lead)) {
                            lead = s;
                            aim = aim(src, s);
                        }
                        if (aim != null)
                            strike(src, s, aim);
                    } else
                        fire(src, one);
                }
            }
            case Shot s when s.legend() != null -> Legends.call(src, s, s.legend());
            case Shot s -> {
                for (int c = 0; c < s.copies(); c++)
                    launch(src, s, s.shape() == Glyph.ORBIT ? 0 : (c - (s.copies() - 1) / 2F) * 9, c);
            }
        }
    }

    /** Whether there is anything to aim at. A spell that would go nowhere isn't cast, and costs nothing. */
    public static boolean hasAim(Source src, Spell spell) {
        Shot s = spell.first();
        if (s.legend() != null)
            return Legends.hasAim(src, s.legend());
        if (s.target() == Glyph.CLOSEST)
            return Targets.closest(src, s, s.isProjectile() ? SHOT_NEAR : s.shape() == Glyph.TOUCH ? NEAR : 16) != null;
        if (s.target() == Glyph.TOUCH && s.shape() == Glyph.ORBIT)
            return look(src, s, src.seesFar() ? SIGHT : SHOT_NEAR).entity() != null;
        return true;
    }

    private static void launch(Source src, Shot s, float turn, int copy) {
        float wide = (float) Math.pow(1.5, s.shaped(Glyph.AREA)), far = (float) Math.pow(1.5, s.shaped(Glyph.LONGER));
        float strong = (float) Math.pow(1.5, s.shaped(Glyph.STRONGER));
        List<Glyph> glyphs = s.effects().isEmpty() ? s.allEffects() : s.effects();
        int color = Strike.color(glyphs), second = Strike.second(glyphs);
        switch (s.shape()) {
            case TOUCH -> touch(src, s);
            case SIGHT -> gaze(src, s, Math.round(GAZE_TICKS * (1 + 2 * s.shaped(Glyph.LONGER)) * src.gifts().lasting()), 0, new HashSet<>());
            case BOLT, BEAM -> {
                Source from = aimed(src, s).turned(turn);
                if (s.shape() == Glyph.BOLT)
                    src.level().addFreshEntity(SpellBolt.shoot(from, s, wide, far));
                else
                    beam(from, s, turn, wide, BEAM_STAYS * s.shaped(Glyph.LONGER), 0, new HashMap<>());
            }
            case ORBIT -> {
                if (copy > 0)
                    return; // Split adds lights to the same orbit
                Entity center = s.target() == Glyph.SELF ? src.self() : s.target() == Glyph.CLOSEST ? entity(Targets.closest(src, s, SHOT_NEAR)) : look(src, s, src.seesFar() ? SIGHT : SHOT_NEAR).entity();
                src.level().addFreshEntity(SpellZone.open(src, s, center, center != null ? center.position() : src.heart(), wide));
            }
            case BURST -> {
                Vec3 center = src.heart();
                float r = 3.5F * wide;
                src.show(FxKind.BURST, center, src.dir(), r, color, second, 16, glyphs);
                Strike.run(src.times(strong), s, center, src.dir(), r, Targets.around(src, center, r), Targets.ball(center, r), Strike.Reach.BALL);
            }
            case AREA -> {
                Spot middle = place(src, s, BLIND);
                Vec3 up = Vec3.atLowerCornerOf(middle.face().getNormal()), center = middle.pos().getCenter().add(up.scale(0.52));
                src.show(FxKind.AREA, center, up, 3 * wide, color, second, 24, glyphs);
                Strike.run(src.times(strong), s, center, src.dir(), 3 * wide, Targets.around(src, center, 3 * wide + 0.5), Targets.disc(middle, 3 * wide), Strike.Reach.FLAT);
            }
            case ZENITH -> {
                Spot middle = floor(src, place(src, s, 48));
                Vec3 center = middle.pos().getCenter().add(0, 0.52, 0);
                float r = 3 * wide;
                src.show(FxKind.WARNING, center, new Vec3(0, 1, 0), r, color, second, 24, glyphs);
                Later.in(src.level(), 20, () -> {
                    src.show(FxKind.PILLAR, center, new Vec3(0, 1, 0), r, color, second, 22, glyphs);
                    Strike.run(src.times(2 * strong), s, center, new Vec3(0, -1, 0), r, Targets.around(src, center.add(0, 1, 0), r + 1), Targets.disc(middle, r), Strike.Reach.FLAT);
                });
            }
            case RAIN, WALL -> {
                Vec3 at = floor(src, place(src, s, s.shape() == Glyph.RAIN ? 28 : 8)).pos().getCenter().add(0, 0.51, 0);
                src.level().addFreshEntity(SpellZone.open(src.times(strong), s, null, at, wide));
            }
            default -> {
                // Aura and Trail follow Self, a Dome stays where Self was.
                Entity center = s.shape() == Glyph.DOME ? null : src.self();
                Vec3 at = src.self() != null ? src.self().position() : src.heart();
                src.level().addFreshEntity(SpellZone.open(src.times(strong), s, center, at, wide));
            }
        }
    }

    @Nullable
    private static Entity entity(@Nullable Aim aim) {
        return aim == null ? null : aim.entity();
    }

    // ------------------------------------------------------------------ aiming

    /** What Touch means here: the gaze, or whatever a machine or a piece of armor points at. */
    private static Aim look(Source src, Shot s, double reach) {
        return src.prey() != null ? src.prey() : Targets.ray(src, src.eyes(), src.dir(), reach);
    }

    /** A projectile flies along the gaze, or straight at the closest one. */
    private static Source aimed(Source src, Shot s) {
        Aim aim = s.target() == Glyph.CLOSEST ? Targets.closest(src, s, SHOT_NEAR) : src.prey();
        return aim == null ? src : src.towards(aim.point().subtract(src.eyes()).normalize());
    }

    /**
     * The surface where a form opens: wherever the eyes rest, however far. At the sky, it opens on the ground a few steps ahead.
     * @param blind how far it looks when nobody's eyes aim it
     */
    private static Spot place(Source src, Shot s, double blind) {
        Aim aim = s.target() == Glyph.CLOSEST ? Targets.closest(src, s, 16) : src.prey() != null ? src.prey()
                : Targets.ray(src, src.eyes(), src.dir(), src.seesFar() ? SIGHT : blind, true);
        if (aim == null)
            return ground(src, src.heart());
        if (aim.block() != null)
            return aim.block();
        return ground(src, aim.entity() != null ? aim.entity().position().add(0, 0.2, 0) : src.seesFar() ? src.eyes().add(src.dir().scale(BLIND)) : aim.point());
    }

    /** Walls, rains and zeniths stand on the ground: aimed at the side of something, they open at its foot. */
    private static Spot floor(Source src, Spot spot) {
        return spot.face() == Direction.UP ? spot : ground(src, spot.pos().relative(spot.face()).getCenter());
    }

    private static Spot ground(Source src, Vec3 point) {
        BlockPos p = BlockPos.containing(point);
        for (int i = 0; i < 24; i++)
            if (!src.level().getBlockState(p.below(i)).getCollisionShape(src.level(), p.below(i)).isEmpty())
                return new Spot(p.below(i), Direction.UP);
        return new Spot(p.below(), Direction.UP);
    }

    // ------------------------------------------------------------------ the plain forms

    /** One thing: what is looked at, Self, or the closest one. */
    private static void touch(Source src, Shot s) {
        Aim aim = aim(src, s);
        if (aim != null)
            strike(src, s, aim);
    }

    @Nullable
    private static Aim aim(Source src, Shot s) {
        return switch (s.target()) {
            case SELF -> src.self() != null ? new Aim(src.heart(), src.self(), null) : src.spot() != null ? new Aim(src.pos(), null, src.spot()) : near(src);
            case CLOSEST -> Targets.closest(src, s, NEAR);
            default -> look(src, s, HAND);
        };
    }

    private static void strike(Source src, Shot s, Aim aim) {
        List<Spot> spots = aim.block() != null ? List.of(aim.block()) : aim.entity() == null ? List.of(new Spot(BlockPos.containing(aim.point()).below(), Direction.UP)) : List.of();
        Strike.run(src, s, aim.point(), src.dir(), 1, aim.entity() == null ? List.of() : List.of(aim.entity()), spots, Strike.Reach.PRECISE);
    }

    /** Self, for a machine: whatever stands right in front of it. */
    private static Aim near(Source src) {
        List<Entity> close = Targets.around(src, src.pos(), 2);
        close.remove(src.caster());
        return close.isEmpty() ? new Aim(src.pos(), null, ground(src, src.pos())) : new Aim(src.pos(), close.getFirst(), null);
    }

    /** An active gaze: for a moment, everything that crosses it is touched once. */
    private static void gaze(Source src, Shot s, int left, int tick, Set<Object> seen) {
        if (src.isGone())
            return;
        Source now = src.refreshed();
        Aim aim = look(now, s, src.seesFar() ? SIGHT : BLIND_GAZE);
        Object what = aim.entity() != null ? aim.entity() : aim.block() != null ? aim.block().pos() : null;
        if (tick % 4 == 0)
            src.show(FxKind.BEAM, now.tip(), aim.point(), 0.035F, Strike.color(s.effects()), Strike.second(s.effects()), 7, List.of());
        if (what != null && seen.size() < 24 && seen.add(what))
            strike(now, s, aim);
        if (left > 1)
            Later.in(src.level(), 1, () -> gaze(src, s, left - 1, tick + 1, seen));
    }

    // ------------------------------------------------------------------ Beam

    /** One flash of the beam. With Longer it stays lit and follows the gaze, and each creature is struck once per beat. */
    private static void beam(Source given, Shot s, float turn, float wide, int stays, int tick, Map<Object, Integer> struck) {
        if (given.isGone())
            return;
        Source src = tick == 0 ? given : aimed(given.refreshed(), s).turned(turn);
        Reaction charm = s.reaction();
        List<Glyph> glyphs = s.effects().isEmpty() ? s.allEffects() : s.effects();
        int color = Strike.color(glyphs), second = Strike.second(glyphs), bounces = 3 * s.shaped(Glyph.BOUNCE), through = s.shaped(Glyph.STRONGER);
        float range = src.seesFar() ? (float) SIGHT : BLIND_BEAM * src.gifts().swift();
        if (charm == Reaction.PORTAL || charm == Reaction.UPDRAFT || charm == Reaction.ICE_BRIDGE) {
            Vec3 end = wall(src, src.eyes(), src.dir(), range).point();
            Charms.stretch(charm, src, s, end, wide);
            return;
        }
        Vec3 from = src.eyes(), dir = src.dir(), drawnFrom = src.tip();
        int beat = Math.max(4, Math.round(BEAM_BEAT / (float) Math.pow(1.6, s.shaped(Glyph.FASTER))));
        for (int leg = 0; leg <= bounces; leg++) {
            Aim block = wall(src, from, dir, range);
            Vec3 start = from, end = block.point();
            List<Entity> met = src.level().getEntities(src.self(), new AABB(from, end).inflate(0.4 * wide + 0.3), e -> !e.isSpectator() && e.isAlive() && Targets.allows(src, s, e)
                    && e instanceof LivingEntity && e.getBoundingBox().inflate(0.35 * wide).clip(start, end).isPresent());
            met.sort(Comparator.comparingDouble(e -> e.distanceToSqr(start)));
            // Only a Stronger beam goes through what it hits.
            boolean stopped = through == 0 && !met.isEmpty();
            if (stopped)
                met = met.subList(0, 1);
            Vec3 tip = stopped ? start.add(dir.scale(met.getFirst().getBoundingBox().getCenter().subtract(start).dot(dir))) : end;
            src.show(FxKind.BEAM, drawnFrom, tip, 0.16F * wide, color, second, stays > 0 ? 5 : 14, leg == 0 && tick == 0 ? glyphs : List.of());
            for (Entity e : met)
                if (struck.getOrDefault(e, -99) + beat <= tick) {
                    boolean fresh = !struck.containsKey(e);
                    struck.put(e, tick);
                    hit(src, s, charm, e, null, e.getBoundingBox().getCenter(), dir, wide, fresh);
                }
            if (stopped)
                break;
            range -= (float) end.distanceTo(from);
            if (block.block() == null)
                break;
            if (leg == bounces || range <= 0) {
                boolean fresh = struck.put(block.block().pos(), tick) == null;
                hit(src, s, charm, null, block.block(), end, dir, wide, fresh);
                break;
            }
            Vec3 n = Vec3.atLowerCornerOf(block.block().face().getNormal());
            dir = dir.subtract(n.scale(2 * dir.dot(n)));
            from = drawnFrom = end.add(n.scale(0.02));
        }
        if (tick == 0 && s.shaped(Glyph.RETURN) > 0) {
            // The way back: whoever was struck is struck again.
            List<Object> again = List.copyOf(struck.keySet());
            Later.in(src.level(), 12, () -> again.forEach(o -> {
                if (o instanceof Entity e && e.isAlive())
                    hit(src, s, charm, e, null, e.getBoundingBox().getCenter(), src.dir().scale(-1), wide, false);
            }));
        }
        if (tick < stays)
            Later.in(src.level(), 2, () -> beam(given, s, turn, wide, stays, tick + 2, struck));
    }

    /** A projectile meets something: its own small blow, what it carries inside, and what it releases. */
    static void hit(Source src, Shot s, @Nullable Reaction charm, @Nullable Entity e, @Nullable Spot spot, Vec3 at, Vec3 dir, float wide, boolean release) {
        src.show(FxKind.IMPACT, at, dir.scale(-1), 0.8F * wide, Strike.color(s.allEffects()), Strike.second(s.allEffects()), 12, List.of());
        Strike.shot(src, s, charm, at, dir, wide, e, spot);
        if (release && s.trigger() == Glyph.IMPACT)
            Strike.release(e != null ? src.on(e, at) : src.on(spot, at), s);
        else if (release && s.trigger() != null && s.shape() == Glyph.BEAM)
            Later.in(src.level(), s.trigger() == Glyph.TIMER ? 20 : 10, () -> Strike.release(e != null ? src.on(e, e.getBoundingBox().getCenter()) : src.on(spot, at), s));
    }

    static Aim wall(Source src, Vec3 from, Vec3 dir, float range) {
        range = (float) Targets.loaded(src, from, dir, range);
        var hit = src.level().clip(new ClipContext(from, from.add(dir.scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, src.caster()));
        return hit.getType() == HitResult.Type.MISS ? new Aim(hit.getLocation(), null, null) : new Aim(hit.getLocation(), null, new Spot(hit.getBlockPos(), hit.getDirection()));
    }

    private Spells() {}
}
