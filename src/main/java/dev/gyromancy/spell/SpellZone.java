package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Forms that stay for a while: Aura, Wall, Trail, Rain and Dome. The lights of an Orbit are one too. */
public class SpellZone extends SpellEntity {
    public static final float WALL_WIDTH = 5, WALL_HEIGHT = 3.2F;
    public static final int ORBS = 3;
    private static final int REST = 12, ORBIT_REST = 20;

    private Source src;
    private Shot shot;
    private Entity center;
    private Reaction charm;
    private boolean released;
    private int work, touched;
    private List<Spot> blocks = List.of();
    private final Map<Entity, Integer> rest = new HashMap<>();
    private record Step(Vec3 at, int until) {}
    private final List<Step> steps = new ArrayList<>();

    /** Where the owner has walked, kept by the client to draw the Trail shape. */
    public final List<Vec3> footsteps = new ArrayList<>();

    public SpellZone(EntityType<? extends SpellZone> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static SpellZone open(Source src, Shot shot, @Nullable Entity center, Vec3 at, float wide) {
        Glyph shape = shot.shape();
        float size = switch (shape) {
            case AURA -> 3.5F;
            case RAIN -> 4.5F;
            case DOME -> 4;
            case ORBIT -> 2.3F;
            case WALL -> WALL_WIDTH / 2;
            default -> 1.2F;
        } * wide;
        int seconds = shape == Glyph.WALL || shape == Glyph.RAIN ? 8 : shape == Glyph.ORBIT ? 20 : 10;
        SpellZone zone = new SpellZone(Gyromancy.SPELL_ZONE.get(), src.level());
        zone.src = src;
        zone.shot = shot;
        zone.charm = shot.isProjectile() ? shot.reaction() : null;
        zone.center = center;
        zone.setOwner(center != null ? center : src.caster());
        zone.setPos(at);
        // A Wall stands across the gaze.
        zone.setYRot((float) Math.toDegrees(Mth.atan2(-src.dir().x, src.dir().z)));
        zone.yRotO = zone.getYRot();
        zone.look(shape, shot.effects().isEmpty() ? shot.allEffects() : shot.effects(), size,
                Math.round(20 * seconds * (float) Math.pow(shape == Glyph.ORBIT ? 3 : 2, shot.shaped(Glyph.LONGER)) * src.gifts().lasting()), src.sunwise());
        zone.orbs(ORBS * shot.copies());
        zone.spin(shot.shaped(Glyph.FASTER));
        return zone;
    }

    /** Position of an orb of the Orbit shape. Client and server compute the same one. */
    public Vec3 orb(int i, float partial) {
        float t = (tickCount + partial) * 0.16F * spin() * (sunwise() ? 1 : -1) + i * Mth.TWO_PI / Math.max(1, orbs());
        return new Vec3(Mth.cos(t) * size(), 1 + Mth.sin(t * 2) * 0.25, Mth.sin(t) * size());
    }

    /** Offset of the drop that falls at a given moment, in the same fixed order for everyone. */
    public static Vec3 drop(int n, float radius) {
        double a = n * 2.399963, r = radius * Math.sqrt((n * 0.618034) % 1);
        return new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Entity owner = getOwner();
            if (owner != null && (shape() == Glyph.TRAIL || shape() == Glyph.AURA || shape() == Glyph.ORBIT)) {
                setPos(owner.position());
                if (shape() == Glyph.TRAIL && (footsteps.isEmpty() || footsteps.getFirst().distanceToSqr(owner.position()) > 0.16)) {
                    footsteps.addFirst(owner.position());
                    if (footsteps.size() > 120)
                        footsteps.removeLast();
                }
            }
            return;
        }
        boolean[] fine = {false};
        Later.safely(() -> {
            act();
            fine[0] = true;
        });
        if (!fine[0])
            discard();
    }

    private void act() {
        if (src == null || src.isGone()) {
            discard();
            return;
        }
        if (center != null) {
            if (!center.isAlive() || center.level() != level()) {
                discard();
                return;
            }
            setPos(center.position());
        }
        rest.values().removeIf(t -> t <= tickCount);
        int beat = Math.max(4, Math.round(20 / (float) Math.pow(1.6, shot.shaped(Glyph.FASTER))));
        switch (shape()) {
            case WALL -> wall();
            case ORBIT -> orbit();
            case TRAIL -> trail();
            case RAIN -> rain();
            case DOME -> dome(beat);
            default -> pulse(beat);
        }
        if (shot.effects().contains(Glyph.SHIELD) && shape() != Glyph.ORBIT || charm == Reaction.WARD_ORBIT)
            guard();
        if (shot.trigger() == Glyph.TIMER && tickCount >= 20)
            releaseOnce();
        if (tickCount >= life()) {
            if (shot.trigger() == Glyph.FADE)
                releaseOnce();
            discard();
        }
    }

    // ------------------------------------------------------------------ one method per shape

    private void pulse(int beat) {
        if (tickCount % beat == 1)
            hit(Targets.around(src, position().add(0, 0.6, 0), size()), true);
        blocks(shape() == Glyph.AREA ? size() : size() * 0.9F, beat);
    }

    private void dome(int beat) {
        List<Entity> inside = Targets.around(src, position(), size() + 0.6);
        if (tickCount % beat == 1)
            hit(inside.stream().filter(e -> Targets.isAlly(src.caster(), e)).toList(), true);
        hit(inside.stream().filter(e -> !Targets.isAlly(src.caster(), e)
                && Math.abs(e.getBoundingBox().getCenter().distanceTo(position()) - size()) < 1).toList(), false);
        if (shot.effects().contains(Glyph.SHIELD))
            for (Entity e : inside)
                if (Targets.isEnemy(src.caster(), e))
                    Effects.drag(e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.35));
        blocks(size(), beat);
    }

    private void wall() {
        Vec3 side = Vec3.directionFromRotation(0, getYRot() + 90);
        if (tickCount == 1) {
            List<Spot> fill = new ArrayList<>();
            BlockPos last = null;
            for (float x = -size(); x <= size(); x += 0.5F) {
                BlockPos p = BlockPos.containing(position().add(side.scale(x)).add(0, 0.1, 0));
                if (p.equals(last))
                    continue;
                last = p;
                for (int y = 0; y < 3; y++)
                    fill.add(new Spot(p.above(y), Direction.UP));
            }
            Strike.touch(src, shot, position().add(0, 1, 0), src.dir(), size(), List.of(), fill, Strike.Reach.FILL, true);
        }
        Vec3 front = side.yRot(Mth.HALF_PI);
        hit(level().getEntities(this, new AABB(position(), position().add(0, WALL_HEIGHT, 0)).inflate(size() + 1, 0, size() + 1),
                e -> e instanceof LivingEntity && Math.abs(e.position().subtract(position()).dot(front)) < 0.7
                        && Math.abs(e.position().subtract(position()).dot(side)) < size() + 0.3), false);
    }

    /** Its lights strike whoever they brush, once a second each. Some are fused with an effect and do something else besides. */
    private void orbit() {
        if (orbs() <= 0) {
            discard();
            return;
        }
        rest.keySet().removeIf(e -> !e.isAlive());
        for (int i = 0; i < orbs(); i++) {
            Vec3 at = position().add(orb(i, 0));
            for (Entity e : Targets.around(src, at, 0.75))
                if (e instanceof LivingEntity && e != center && !rest.containsKey(e) && Targets.allows(src, shot, e) && (shot.filter() != null || !Targets.isAlly(src.caster(), e))) {
                    rest.put(e, tickCount + ORBIT_REST);
                    Spells.hit(src, shot, charm, e, null, e.getBoundingBox().getCenter(), e.position().subtract(position()).multiply(1, 0, 1).normalize(), 1, shot.trigger() == Glyph.IMPACT);
                }
        }
        if (charm == Reaction.MAGNET && tickCount % 5 == 0)
            for (Entity e : Targets.around(src, position().add(0, 1, 0), size() * 3.5F))
                if (e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb) {
                    Vec3 way = position().add(0, 0.8, 0).subtract(e.position());
                    Effects.drag(e, way.normalize().scale(Math.min(0.5, way.length() * 0.2)).subtract(e.getDeltaMovement().scale(0.5)));
                }
        if (charm == Reaction.SAW_RING && tickCount % 2 == 0)
            saw();
        if (charm == Reaction.FROST_STEP)
            freeze();
        if (charm == Reaction.LIVING_RING && tickCount % 6 == 0) {
            Strike k = Strike.context(src, shot, position(), src.dir(), 4, Strike.Reach.BALL);
            List<Spot> plants = Targets.ball(position(), 4.5F).stream().filter(s -> level().getBlockState(s.pos()).getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock
                    && !level().getBlockState(s.pos()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)).toList();
            if (!plants.isEmpty())
                Effects.grow(k, plants.get(random.nextInt(plants.size())).pos());
        }
        if (charm == Reaction.GUARDIANS && tickCount % 10 == 0)
            Targets.around(src, position().add(0, 1, 0), 9).stream().filter(e -> Targets.isEnemy(src.caster(), e))
                    .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(this))).ifPresent(e -> {
                        Vec3 from = position().add(orb(0, 0)), to = e.getBoundingBox().getCenter();
                        src.show(FxKind.BEAM, from, to, 0.1F, color(), 0xFFFFFF, 10, List.of());
                        Strike.touch(src.times(1), GUARD, to, to.subtract(from).normalize(), 1, List.of(e), List.of(), Strike.Reach.PRECISE, true);
                        orbs(orbs() - 1);
                    });
    }

    /** The blow of a guardian: a plain Harm, whatever the orbit carries. */
    private static final Shot GUARD = new Shot(Glyph.TOUCH, Glyph.CLOSEST, null, List.of(), List.of(Glyph.HARM), List.of(), null, null, 0, 0, 1);

    /** Eats whatever stands in the ring, from the feet up. */
    private void saw() {
        Strike k = Strike.context(src, shot, position(), src.dir(), size(), Strike.Reach.BALL);
        BlockPos feet = BlockPos.containing(position().add(0, 0.4, 0));
        int r = Mth.ceil(size()), left = 6;
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-r, 0, -r), feet.offset(r, 2, r)))
            if (left > 0 && p.getCenter().multiply(1, 0, 1).distanceTo(position().multiply(1, 0, 1)) < size() + 0.3 && Loot.breakBlock(k, p.immutable(), 0))
                left--;
    }

    /** Water and lava hold for a few seconds under whoever carries the ring. */
    private void freeze() {
        Strike k = Strike.context(src, shot, position(), src.dir(), 3, Strike.Reach.FLAT);
        BlockPos below = BlockPos.containing(position().add(0, -0.4, 0));
        if (center instanceof LivingEntity l && tickCount % 20 == 1)
            Effects.give(l, net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 60, 0);
        for (BlockPos q : BlockPos.betweenClosed(below.offset(-3, 0, -3), below.offset(3, 0, 3))) {
            BlockPos p = q.immutable();
            var fluid = level().getFluidState(p);
            if (!fluid.isSource() || !level().getBlockState(p).liquid() || !level().isEmptyBlock(p.above()) || !Effects.mayChange(k, p))
                continue;
            if (fluid.is(net.minecraft.tags.FluidTags.WATER)) {
                level().setBlockAndUpdate(p, net.minecraft.world.level.block.Blocks.FROSTED_ICE.defaultBlockState());
                level().scheduleTick(p, net.minecraft.world.level.block.Blocks.FROSTED_ICE, 80 + random.nextInt(60));
            } else if (Effects.ward(k, p, 200))
                Later.in(src.level(), 100, () -> {
                    if (level().getBlockState(p).is(Gyromancy.WARD_GLASS.get()))
                        level().setBlockAndUpdate(p, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState());
                });
        }
    }
    private void trail() {
        Vec3 here = position();
        if (steps.isEmpty() || steps.getLast().at.distanceToSqr(here) > 0.8) {
            steps.add(new Step(here, tickCount + 100));
            BlockPos below = BlockPos.containing(here.add(0, -0.3, 0));
            if (!level().getBlockState(below).isAir())
                Strike.touch(src, shot, here, src.dir(), 1, List.of(), List.of(new Spot(below, Direction.UP)), Strike.Reach.FLAT, false);
        }
        steps.removeIf(s -> s.until < tickCount);
        if (tickCount % 5 == 0)
            for (Step s : steps)
                hit(Targets.around(src, s.at.add(0, 0.5, 0), 0.9).stream()
                        .filter(e -> e != center || Effects.helps(shot.effects().isEmpty() ? Glyph.FLAME : shot.effects().getFirst())).toList(), false);
    }

    private void rain() {
        for (int i = 0; i < 2; i++) {
            Vec3 at = position().add(drop(tickCount * 2 + i, size()));
            BlockPos p = BlockPos.containing(at.add(0, 7, 0));
            int depth = 0;
            while (depth < 13 && level().getBlockState(p.below(depth)).isAir())
                depth++;
            BlockPos ground = p.below(depth);
            Vec3 land = new Vec3(at.x, ground.getY() + 1, at.z);
            List<Entity> under = level().getEntities(this, new AABB(land, land.add(0, 3, 0)).inflate(0.7, 0.2, 0.7),
                    e -> e instanceof LivingEntity || e instanceof net.minecraft.world.entity.item.ItemEntity);
            hit(under, false);
            if (depth < 13)
                Strike.touch(src, shot, land, new Vec3(0, -1, 0), 1, List.of(), List.of(new Spot(ground, Direction.UP)), Strike.Reach.FLAT, false);
        }
    }

    /** Works through the blocks of the zone a few at a time, from the centre outwards, then starts again. */
    private void blocks(float radius, int beat) {
        if (tickCount % 4 != 0)
            return;
        if (work >= blocks.size()) {
            if (tickCount % beat != 0)
                return;
            BlockPos feet = blockPosition();
            boolean soil = shot.effects().stream().anyMatch(g -> g == Glyph.GROW || g == Glyph.WATER || g == Glyph.YIELD || g == Glyph.HASTEN);
            blocks = Targets.ball(position(), radius).stream()
                    .filter(s -> s.pos().getY() >= feet.getY() - (soil ? 1 : 0) && !level().getBlockState(s.pos()).isAir()).toList();
            work = 0;
        }
        int to = Math.min(blocks.size(), work + 10);
        if (to > work)
            Strike.touch(src, shot, position(), src.dir(), radius, List.of(), blocks.subList(work, to), Strike.Reach.BALL, false);
        work = to;
    }

    /** Turns away arrows and other projectiles that come close. */
    private void guard() {
        double reach = shape() == Glyph.WALL ? size() + 1 : shape() == Glyph.DOME ? size() + 1.5 : Math.max(2.5, size());
        for (Entity e : Targets.around(src, position().add(0, 1, 0), reach))
            if (e instanceof Projectile p && p.getOwner() != src.caster())
                Effects.reflect(Strike.context(src, shot, position(), src.dir(), size(), Strike.Reach.BALL), p);
    }

    private void hit(List<Entity> entities, boolean always) {
        List<Entity> fresh = entities.stream().filter(e -> always || !rest.containsKey(e)).toList();
        if (fresh.isEmpty())
            return;
        fresh.forEach(e -> rest.put(e, tickCount + REST));
        List<Entity> reached = Strike.touch(src.times(0.6F), shot, position().add(0, 0.8, 0), src.dir(), 1, fresh, List.of(), Strike.Reach.BALL, false);
        // What an Impact carries is released on each creature once, and never by the one who stands in the middle.
        if (shot.trigger() == Glyph.IMPACT)
            for (Entity e : reached)
                if (e != center && touched < 16 && struck.add(e)) {
                    touched++;
                    Strike.release(src.on(e, e.getBoundingBox().getCenter()), shot);
                }
    }

    private final java.util.Set<Entity> struck = new java.util.HashSet<>();

    /** Timer and Fade: the next spell leaves from the middle. */
    private void releaseOnce() {
        if (released)
            return;
        released = true;
        Vec3 at = position().add(0, 1, 0);
        src.show(FxKind.IMPACT, at, new Vec3(0, 1, 0), 1, color(), second(), 12, List.of());
        Strike.release(center != null ? src.on(center, at) : src.on((Spot) null, at), shot);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }
}
