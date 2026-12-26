package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One spell touching the world: applies every effect, in order, to what the shape has reached. */
public final class Strike {
    /** How the shape covers blocks. FILL means the spots are the places to fill, not surfaces. */
    public enum Reach { PRECISE, FLAT, BALL, FILL }

    /** At most this many creatures each release the spell that an Impact carries. */
    private static final int RELEASES = 8;

    private static final Map<UUID, Map<Enum<?>, Long>> LAST_TIME = new HashMap<>();
    private static final int BLOCKS_PER_TICK = 48;

    static void forget() {
        LAST_TIME.clear();
    }

    public final Source src;
    public final ServerLevel level;
    public final ServerPlayer caster;
    public final Shot shot;
    public final Vec3 center, dir;
    public final float radius, power, duration;
    public final Reach reach;
    public final boolean gentle;
    /** Zones strike many times a second: only the first strike makes noise and fires the big one-time effects. */
    private boolean quiet;
    /** Drops kept back until the end, when an effect wants to do something with them. */
    final List<ItemStack> loot = new ArrayList<>();
    boolean keepLoot, compactLoot, smeltLoot;

    private Strike(Source src, Shot shot, Vec3 center, Vec3 dir, float radius, Reach reach) {
        this.src = src;
        this.level = src.level();
        this.caster = src.caster();
        this.shot = shot;
        this.center = center;
        this.dir = dir;
        this.radius = radius;
        this.reach = reach;
        Gifts gifts = src.gifts();
        float lent = shot.effects().stream().anyMatch(Effects::hurts) ? gifts.harm() : shot.effects().stream().anyMatch(Effects::helps) ? gifts.care() : 1;
        this.power = src.power() * gifts.power() * lent * (float) (Math.pow(1.5, shot.count(Glyph.STRONGER)) * Math.pow(0.5, shot.count(Glyph.GENTLE)));
        this.duration = (float) Math.pow(2, shot.count(Glyph.LONGER)) * gifts.lasting();
        this.gentle = shot.has(Glyph.GENTLE);
    }

    /** A form that strikes once: applies the effects, then hands over to what the trigger releases. */
    public static void run(Source src, Shot shot, Vec3 center, Vec3 dir, float radius, List<Entity> entities, List<Spot> spots, Reach reach) {
        List<Entity> reached = touch(src, shot, center, dir, radius, entities, spots, reach, true);
        if (shot.payload() == null)
            return;
        Spot ground = spots.isEmpty() ? null : spots.getFirst();
        if (shot.trigger() == Glyph.IMPACT) {
            reached.stream().limit(RELEASES).forEach(e -> release(src.on(e, e.getBoundingBox().getCenter()), shot));
            if (reached.isEmpty())
                release(src.on(ground, center), shot);
        } else
            Later.in(src.level(), shot.trigger() == Glyph.TIMER ? 20 : 10, () -> release(
                    !reached.isEmpty() && reached.getFirst().isAlive() ? src.on(reached.getFirst(), reached.getFirst().getBoundingBox().getCenter()) : src.on(ground, center), shot));
    }

    static Strike context(Source src, Shot shot, Vec3 center, Vec3 dir, float radius, Reach reach) {
        return new Strike(src, shot, center, dir, radius, reach);
    }

    /** Fires the spell that this one carries. The source already stands where it leaves from. */
    static void release(Source from, Shot shot) {
        if (shot.payload() != null)
            Spells.fire(from, shot.payload());
    }

    /** The small blow of a projectile, and what is fused into it. It spares friends, so that a Bolt can carry a cure. */
    static void shot(Source src, Shot shot, @Nullable Reaction charm, Vec3 at, Vec3 dir, float radius, @Nullable Entity e, @Nullable Spot spot) {
        Strike k = new Strike(src, shot, at, dir, radius, Reach.PRECISE);
        if (e instanceof LivingEntity t && (!Targets.isAlly(k.caster, t) || !src.hand() && t == k.caster)) {
            float blow = (shot.shape() == Glyph.BOLT ? 4 : 2) * (float) Math.pow(1.5, shot.shaped(Glyph.STRONGER)) * src.gifts().harm() * src.gifts().power() * src.power();
            Effects.hurt(k, t, blow);
        }
        if (charm != null)
            Charms.strike(charm, k, e, spot);
        Loot.finish(k);
    }

    /** Applies the effects only: nothing is released. Returns the creatures that were really reached. */
    static List<Entity> touch(Source src, Shot shot, Vec3 center, Vec3 dir, float radius, List<Entity> entities, List<Spot> spots, Reach reach, boolean loud) {
        Strike k = new Strike(src, shot, center, dir, radius, reach);
        k.quiet = !loud;
        List<Entity> reached = new ArrayList<>(entities.stream().filter(e -> Targets.allows(src, shot, e)).toList());
        // Items lying where the spell lands are touched too, when it is about them.
        if (reach == Reach.PRECISE && loud && (shot.aims(Glyph.ITEMS) || shot.effects().contains(Glyph.MEND)))
            for (Entity e : Targets.around(src, center, 1.3))
                if (e instanceof net.minecraft.world.entity.item.ItemEntity && !reached.contains(e) && Targets.allows(src, shot, e))
                    reached.add(e);
        if (shot.has(Glyph.CHAIN))
            k.chain(reached);
        // A crop also counts when it is its soil that was looked at.
        List<Spot> blocks = spots.stream().map(s -> reach == Reach.BALL || reach == Reach.FILL || Targets.allows(src, shot, s.pos()) ? s : new Spot(s.pos().relative(s.face()), s.face()))
                .filter(s -> Targets.allows(src, shot, s.pos())).toList();
        if (!shot.effects().isEmpty())
            k.apply(reached, blocks);
        return reached.stream().filter(LivingEntity.class::isInstance).toList();
    }

    /** Jumps from creature to creature, weaker each time. */
    private void chain(List<Entity> reached) {
        Set<Entity> seen = new HashSet<>(reached);
        for (Entity start : List.copyOf(reached)) {
            Entity from = start;
            for (int jump = 0; jump < 3 * shot.count(Glyph.CHAIN); jump++) {
                Vec3 at = from.getBoundingBox().getCenter();
                Entity next = Targets.around(src, at, 8).stream()
                        .filter(e -> e instanceof LivingEntity && e != caster && !seen.contains(e) && !Targets.owns(caster, e) && Targets.allows(src, shot, e))
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
                if (next == null)
                    break;
                src.show(FxKind.ARC, at, next.getBoundingBox().getCenter(), 0.07F, color(shot.effects()), second(shot.effects()), 10, List.of());
                seen.add(next);
                reached.add(next);
                from = next;
            }
        }
    }

    private void apply(List<Entity> entities, List<Spot> blocks) {
        List<Runnable> perBlock = new ArrayList<>();
        Reaction fused = shot.reaction();
        if (fused != null) {
            if (!quiet || rested(fused, 40))
                Reactions.center(fused, this, entities);
            for (Entity e : entities)
                if (suits(shot.effects(), e))
                    Reactions.entity(fused, this, e);
            for (Spot s : blocks)
                perBlock.add(() -> Reactions.block(fused, this, s));
        } else {
            Glyph effect = shot.effects().getFirst();
            if (!quiet || pause(effect) > 0 && rested(effect, pause(effect)))
                Effects.center(effect, this, entities);
            for (Entity e : entities)
                if (suits(shot.effects(), e))
                    Effects.entity(effect, this, e, power);
            for (Spot s : blocks)
                perBlock.add(() -> Effects.block(effect, this, s, power));
        }
        work(perBlock, 0);
    }

    private static int pause(Glyph effect) {
        return switch (effect) {
            case EXPLODE -> 20;
            case STORM -> 12;
            case IMPLODE -> 30;
            case BLINK -> 60;
            case SEEK -> 100;
            case SUMMON -> 200;
            default -> 0;
        };
    }

    private boolean rested(Enum<?> what, int ticks) {
        Map<Enum<?>, Long> last = LAST_TIME.computeIfAbsent(caster.getUUID(), u -> new HashMap<>());
        long now = level.getGameTime();
        if (now - last.getOrDefault(what, -1000L) < ticks)
            return false;
        last.put(what, now);
        return true;
    }

    /** Big changes are spread over several ticks so the game never freezes. */
    private void work(List<Runnable> jobs, int from) {
        int to = Math.min(jobs.size(), from + BLOCKS_PER_TICK);
        for (Runnable job : jobs.subList(from, to))
            job.run();
        if (to < jobs.size())
            Later.in(level, 1, () -> work(jobs, to));
        else
            Loot.finish(this);
    }

    /**
     * Forms that cover an area spare friends when an effect hurts, and spare enemies when it helps, unless a filter decides.
     * Whatever is touched one by one was chosen on purpose, but a spell from your own hand never hurts you by accident.
     */
    private boolean suits(List<Glyph> effects, Entity e) {
        boolean hurts = effects.stream().anyMatch(Effects::hurts), helps = !hurts && effects.stream().anyMatch(Effects::helps);
        if (!(e instanceof LivingEntity))
            return true;
        if (reach == Reach.PRECISE || shot.filter() != null)
            return e != caster || !hurts || shot.target() == Glyph.SELF && shot.shape() == Glyph.TOUCH || !src.hand();
        if (hurts)
            return !Targets.isAlly(caster, e) && !(gentle && !Targets.isEnemy(caster, e));
        return !helps || Targets.isAlly(caster, e) || e instanceof net.minecraft.world.entity.animal.Animal;
    }

    // ------------------------------------------------------------------ colours

    public static int color(List<Glyph> effects) {
        return effects.isEmpty() ? 0xE9DAFF : effects.getFirst().color;
    }

    public static int second(List<Glyph> effects) {
        return effects.size() < 2 ? effects.isEmpty() ? 0xFFFFFF : effects.getFirst().lightColor() : effects.get(1).color;
    }
}
