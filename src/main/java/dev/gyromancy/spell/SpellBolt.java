package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Bolt shape: flies, and strikes what it meets. */
public class SpellBolt extends SpellEntity {
    private static final double SPEED = 1.35;
    private static final int RANGE = 96;

    /** A Bolt drops a little on its way: about a block after thirty. */
    private static final double DROP = 0.004;

    private Source src;
    private Shot shot;
    private Reaction charm;
    private float wide;
    private int bounces, pierces;
    private boolean returning, released, straight;
    private Entity prey;
    private Vec3 lit;
    private final Set<Entity> hit = new HashSet<>();

    /** Last positions, for the ribbon drawn behind the bolt. */
    public final List<Vec3> trail = new ArrayList<>();

    public SpellBolt(EntityType<? extends SpellBolt> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static SpellBolt shoot(Source src, Shot shot, float wide, float range) {
        SpellBolt bolt = new SpellBolt(Gyromancy.SPELL_BOLT.get(), src.level());
        double speed = SPEED * Math.pow(1.6, shot.shaped(Glyph.FASTER)) * src.gifts().swift();
        bolt.src = src;
        bolt.shot = shot;
        bolt.charm = shot.reaction();
        bolt.wide = wide;
        bolt.bounces = 3 * shot.shaped(Glyph.BOUNCE);
        bolt.pierces = 3 * shot.shaped(Glyph.STRONGER);
        bolt.straight = shot.target() == Glyph.CLOSEST;
        bolt.setOwner(src.caster());
        bolt.setPos(src.tip());
        // From the tip of the wand, but towards the point the player is looking at.
        Vec3 dir = src.hand() && src.self() != null ? src.pos().add(src.dir().scale(24)).subtract(src.tip()).normalize() : src.dir();
        bolt.setDeltaMovement(dir.scale(speed));
        List<Glyph> glyphs = shot.effects().isEmpty() ? shot.allEffects() : shot.effects();
        bolt.look(Glyph.BOLT, glyphs, wide, (int) Math.ceil(RANGE * range * src.gifts().swift() / speed), src.sunwise());
        return bolt;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            trail.addFirst(position());
            if (trail.size() > 12)
                trail.removeLast();
            setPos(position().add(getDeltaMovement()));
            setDeltaMovement(getDeltaMovement().add(0, -DROP, 0));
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
        if (shot.trigger() == Glyph.TIMER && !released && tickCount >= 20)
            release(src.on((net.minecraft.world.entity.Entity) null, position()).towards(getDeltaMovement().normalize()));
        if (returning)
            flyBack();
        else if (shot.shaped(Glyph.HOMING) > 0)
            steer();
        else if (!straight)
            setDeltaMovement(getDeltaMovement().add(0, -DROP, 0));
        if (charm == Reaction.SHOOTING_STAR)
            light();
        if (isRemoved())
            return;
        fly();
        if (!isRemoved() && !returning && tickCount > life())
            end(position());
    }

    private void fly() {
        Vec3 from = position(), move = getDeltaMovement(), to = from.add(move);
        BlockHitResult block = returning ? null
                : level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block != null && block.getType() != HitResult.Type.MISS)
            to = block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, to, new AABB(from, to).inflate(1 + wide),
                e -> e.isAlive() && !e.isSpectator() && e != (src.hand() ? src.caster() : src.self()) && e instanceof LivingEntity && !hit.contains(e)
                        && Targets.allows(src, shot, e), 0.3F * wide);
        if (entity != null) {
            Entity e = entity.getEntity();
            hit.add(e);
            Vec3 at = e.getBoundingBox().clip(from, to).orElse(e.getBoundingBox().getCenter());
            strike(at, move.normalize(), e, null);
            if (pierces-- <= 0 && !returning) {
                end(at);
                return;
            }
        }
        if (block != null && block.getType() != HitResult.Type.MISS) {
            Vec3 normal = Vec3.atLowerCornerOf(block.getDirection().getNormal());
            if (bounces-- > 0) {
                setPos(to.add(normal.scale(0.05)));
                setDeltaMovement(move.subtract(normal.scale(2 * move.dot(normal))));
                hasImpulse = true;
                src.show(FxKind.IMPACT, to, normal, 0.7F, color(), second(), 10, List.of());
                playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1, 1.4F);
                return;
            }
            strike(to, move.normalize(), null, new Spot(block.getBlockPos().immutable(), block.getDirection()));
            end(to);
            return;
        }
        setPos(to);
    }

    private void strike(Vec3 at, Vec3 dir, @Nullable Entity e, @Nullable Spot spot) {
        Spells.hit(src, shot, charm, e, spot, at, dir, wide, shot.trigger() == Glyph.IMPACT);
    }

    /** What a Timer or a Fade carries leaves once. */
    private void release(Source from) {
        if (released)
            return;
        released = true;
        Strike.release(from, shot);
    }

    private void end(Vec3 at) {
        if (shot.shaped(Glyph.RETURN) > 0 && !returning) {
            returning = true;
            hit.clear();
            return;
        }
        if (shot.trigger() == Glyph.FADE || shot.trigger() == Glyph.TIMER) {
            Entity last = hit.stream().filter(e -> e.distanceToSqr(at) < 9).findFirst().orElse(null);
            release(last != null ? src.on(last, at) : src.on((net.minecraft.world.entity.Entity) null, at).towards(getDeltaMovement().normalize()));
        }
        if (charm == Reaction.SHOOTING_STAR)
            light();
        discard();
    }

    /** A Shooting Star leaves lights behind, one every five blocks. */
    private void light() {
        if (lit != null && lit.distanceToSqr(position()) < 25)
            return;
        BlockPos p = blockPosition();
        if (level().getBlockState(p).isAir() && Effects.mayChange(Strike.context(src, shot, position(), getDeltaMovement(), 1, Strike.Reach.PRECISE), p)) {
            level().setBlockAndUpdate(p, Gyromancy.MOTE_LIGHT.get().defaultBlockState());
            lit = position();
        }
    }

    private void flyBack() {
        Vec3 way = src.caster().getBoundingBox().getCenter().subtract(position());
        if (way.length() < 1.6 || tickCount > life() * 3) {
            end(position());
            return;
        }
        setDeltaMovement(way.normalize().scale(getDeltaMovement().length()));
        hasImpulse = true;
    }

    /** Bends towards the closest enemy in front of it. */
    private void steer() {
        Vec3 dir = getDeltaMovement().normalize();
        if (prey == null || !prey.isAlive())
            prey = Targets.around(src, position(), 16).stream()
                    .filter(e -> Targets.isEnemy(src.caster(), e) && e.getBoundingBox().getCenter().subtract(position()).normalize().dot(dir) > 0.2)
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
        if (prey == null)
            return;
        Vec3 want = prey.getBoundingBox().getCenter().subtract(position()).normalize();
        setDeltaMovement(dir.lerp(want, 0.24).normalize().scale(getDeltaMovement().length()));
        hasImpulse = true;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }
}
