package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.entity.Keeper;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Aim;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

/** The thirteen Legends: how each one starts, what it does every tick, and how it ends. */
public final class Legends {
    /** Moments that the drawing needs to know too. */
    public static final int METEOR_LANDS = 64, SCYTHE_FALLS = 62, HOLE_GROWS = 80, WHEEL_OPENS = 40, BLADES_WAIT = 34, FLIGHT_WAITS = 20;
    public static final float HOLE = 6, WHEEL_HEIGHT = 64;
    private static final double SIGHT = Spells.SIGHT;
    private static final AttributeModifier FLIGHT = new AttributeModifier(Gyromancy.id("sonic_flight"), 1, AttributeModifier.Operation.ADD_VALUE);
    /** Ore from the sky hurts what it falls on, but nobody's friends. */
    public static final String ORE = "gyromancy_ore";

    // ------------------------------------------------------------------ who

    static boolean foe(Strike k, Entity e) {
        return e instanceof LivingEntity && e.isAlive() && e != k.caster && !(e instanceof ArmorStand) && !(e instanceof SpectralDragon) && !Targets.isAlly(k.caster, e);
    }

    private static boolean boss(Entity e) {
        return e.getType().is(Tags.EntityTypes.BOSSES) || e instanceof Warden || e instanceof Keeper;
    }

    private static List<LivingEntity> foes(LegendEntity e, Vec3 at, double reach) {
        return Targets.around(e.src, at, reach).stream().filter(o -> foe(e.k, o)).map(LivingEntity.class::cast).toList();
    }

    private static void sound(LegendEntity e, SoundEvent s, float volume, float pitch) {
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.PLAYERS, volume, pitch);
    }

    /** What the Last Word is about: whoever is closest to the middle of the view. */
    @Nullable
    private static LivingEntity marked(Source src) {
        Vec3 dir = src.dir();
        return src.level().getEntitiesOfClass(LivingEntity.class, new AABB(src.eyes(), src.eyes().add(dir.scale(64))).inflate(8), o -> o.isAlive() && o != src.caster() && !(o instanceof ArmorStand) && !Targets.isAlly(src.caster(), o))
                .stream().filter(o -> o.getBoundingBox().getCenter().subtract(src.eyes()).normalize().dot(dir) > 0.965 && src.caster().hasLineOfSight(o))
                .max(Comparator.comparingDouble(o -> o.getBoundingBox().getCenter().subtract(src.eyes()).normalize().dot(dir))).orElse(null);
    }

    static boolean hasAim(Source src, Legend legend) {
        return legend != Legend.LAST_WORD || marked(src) != null;
    }

    // ------------------------------------------------------------------ how it starts

    static void call(Source src, Shot s, Legend legend) {
        ServerPlayer caster = src.caster();
        if (caster instanceof FakePlayer && !caster.getTags().contains("gyromancy_person"))
            return;
        Vec3 there = s.target() == Glyph.SELF || !src.hand() ? src.heart() : null;
        if (there == null) {
            Aim aim = s.target() == Glyph.CLOSEST ? Targets.closest(src, s, 24) : Targets.ray(src, src.eyes(), src.dir(), SIGHT, true);
            there = aim == null ? src.heart() : aim.point();
        }
        Vec3 me = caster.position();
        src.show(FxKind.PILLAR, me, new Vec3(0, 1, 0), 1.6F, legend.color, 0xFFFFFF, 26, legend.glyphs);
        src.level().playSound(null, me.x, me.y, me.z, Gyromancy.ZENITH_SOUND.get(), SoundSource.PLAYERS, 1.4F, 0.6F);
        switch (legend) {
            case SKYFALL -> LegendEntity.open(src, s, legend, ground(src.level(), there), 3.4F, METEOR_LANDS + 60, null);
            case BLACK_HOLE -> LegendEntity.open(src, s, legend, there.add(0, s.target() == Glyph.SELF ? 9 : 5, 0), HOLE, 200, null);
            case DRAGON_CALL -> {
                if (caster.getVehicle() instanceof SpectralDragon)
                    return;
                SpectralDragon.ride(Strike.context(src, s, me, src.dir(), 1, Strike.Reach.PRECISE), new SpectralDragon(Gyromancy.SPECTRAL_DRAGON.get(), src.level()));
                src.level().playSound(null, me.x, me.y, me.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3, 1);
            }
            case SONIC_FLIGHT -> LegendEntity.open(src, s, legend, me, 1, FLIGHT_WAITS + 160, caster);
            case LAST_WORD -> {
                LivingEntity t = marked(src);
                if (t != null)
                    LegendEntity.open(src, s, legend, t.position(), Math.max(2.5F, t.getBbHeight() * 1.6F), SCYTHE_FALLS + 24, t);
            }
            case REWIND -> LegendEntity.open(src, s, legend, me, Timeline.REACH, 60, caster);
            case HELD_BREATH -> LegendEntity.open(src, s, legend, me, (float) HeldBreath.REACH, 200, null);
            case APOTHEOSIS -> {
                caster.heal(caster.getMaxHealth());
                Effects.give(caster, Gyromancy.APOTHEOSIS, 1200, 0);
                Effects.give(caster, MobEffects.REGENERATION, 1200, 3);
                Effects.give(caster, MobEffects.JUMP, 1200, 2);
                Effects.give(caster, MobEffects.NIGHT_VISION, 1200, 0);
                Effects.give(caster, MobEffects.WATER_BREATHING, 1200, 0);
                Effects.give(caster, MobEffects.FIRE_RESISTANCE, 1200, 0);
                Effects.give(caster, MobEffects.DIG_SPEED, 1200, 3);
                LegendEntity.open(src, s, legend, me, 1, 1200, caster);
            }
            case COLOSSUS -> {
                caster.removeEffect(Gyromancy.SHRUNK);
                Effects.give(caster, Gyromancy.COLOSSUS, 1200, 0);
                caster.heal(200);
                LegendEntity.open(src, s, legend, me, 1, 1200, caster);
            }
            case THOUSAND_BLADES -> {
                LegendEntity e = LegendEntity.open(src, s, legend, me, 14, BLADES_WAIT + 130, null);
                sound(e, SoundEvents.ANVIL_LAND, 1, 1.8F);
            }
            case TEMPEST -> {
                Vec3 way = src.dir().multiply(1, 0, 1);
                Vec3 at = s.target() == Glyph.SELF ? me.add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(8)) : there;
                LegendEntity e = LegendEntity.open(src, s, legend, ground(src.level(), at), 1, 440, null);
                e.way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
            }
            case GENESIS -> LegendEntity.open(src, s, legend, ground(src.level(), there), 40, 190, null);
            case GREAT_WHEEL -> LegendEntity.open(src, s, legend, ground(src.level(), there), 30, WHEEL_OPENS + 170, null);
        }
    }

    /** The land under a point. */
    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.add(0, 0.5, 0));
        for (int i = 0; i < 48; i++)
            if (level.getBlockState(p.below(i + 1)).blocksMotion())
                return new Vec3(at.x, p.getY() - i, at.z);
        return at;
    }

    // ------------------------------------------------------------------ every tick

    static void play(LegendEntity e) {
        int t = e.tickCount;
        switch (e.legend()) {
            case SKYFALL -> skyfall(e, t);
            case BLACK_HOLE -> hole(e, t);
            case SONIC_FLIGHT -> flight(e, t);
            case LAST_WORD -> word(e, t);
            case REWIND -> rewind(e, t);
            case HELD_BREATH -> breath(e, t);
            case APOTHEOSIS -> apotheosis(e, t);
            case COLOSSUS -> colossus(e, t);
            case THOUSAND_BLADES -> blades(e, t);
            case TEMPEST -> tempest(e, t);
            case GENESIS -> genesis(e, t);
            case GREAT_WHEEL -> wheel(e, t);
            default -> e.discard();
        }
    }

    static void end(LegendEntity e) {
        e.scar.closed = true;
        ServerPlayer caster = e.src.caster();
        switch (e.legend()) {
            case SONIC_FLIGHT -> {
                var fly = caster.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
                if (fly != null)
                    fly.removeModifier(FLIGHT.id());
                Effects.give(caster, MobEffects.SLOW_FALLING, 80, 0);
                Effects.keepSafe(caster, 120);
            }
            case HELD_BREATH -> {
                HeldBreath.end(e);
                sound(e, SoundEvents.BEACON_DEACTIVATE, 2, 1.6F);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ Skyfall

    private static void skyfall(LegendEntity e, int t) {
        if (t == 1)
            sound(e, SoundEvents.WITHER_SPAWN, 1.2F, 0.5F);
        if (t < METEOR_LANDS && t % 8 == 0)
            sound(e, SoundEvents.FIRECHARGE_USE, 1 + t / 20F, 0.4F + t / 200F);
        if (t != METEOR_LANDS)
            return;
        ServerLevel level = e.src.level();
        RandomSource random = level.random;
        Vec3 c = e.position();
        for (int i = 0; i < 3; i++)
            sound(e, SoundEvents.GENERIC_EXPLODE.value(), 6, 0.45F + i * 0.12F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 6, 4, 1, 4, 0);
        for (LivingEntity o : foes(e, c, 18)) {
            double far = o.position().distanceTo(c);
            Effects.hurt(e.k, o, (float) (far < 8 ? 80 : 40 * (1 - far / 20)) * e.k.power);
            o.igniteForSeconds(8);
            Effects.push(e.k, o, o.position().subtract(c).normalize().scale(1.6 * (1 - far / 24)).add(0, 0.7, 0));
        }
        // A bowl, with a glowing crust.
        for (Spot s : Targets.ball(c, 10.5F)) {
            Vec3 d = s.pos().getCenter().subtract(c);
            double r = Math.sqrt(d.x * d.x + d.z * d.z + Mth.square(d.y < 0 ? d.y * 1.9 : d.y * 0.8)) + random.nextDouble() * 0.7;
            BlockState was = level.getBlockState(s.pos());
            if (r < 8)
                e.scar.erase(e.k, s.pos());
            else if (r < 9.4 && !was.isAir() && was.isCollisionShapeFullBlock(level, s.pos()))
                e.scar.put(e.k, s.pos(), (random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : random.nextInt(3) == 0 ? Blocks.BLACKSTONE : random.nextInt(5) == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.BASALT).defaultBlockState());
        }
        // The meteor was full of ore: it rains around, on whoever is still standing.
        int n = 10 + random.nextInt(6);
        for (int i = 0; i < n; i++) {
            float what = random.nextFloat();
            Block ore = what < 0.07F ? Blocks.DIAMOND_ORE : what < 0.12F ? Blocks.RAW_GOLD_BLOCK : what < 0.4F ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.GOLD_ORE;
            BlockPos from = BlockPos.containing(c.add(0, 5 + i % 4, 0));
            if (!level.isEmptyBlock(from))
                continue;
            FallingBlockEntity f = FallingBlockEntity.fall(level, from, ore.defaultBlockState());
            double a = i * Mth.TWO_PI / n + random.nextDouble() * 0.4, out = 0.18 + random.nextDouble() * 0.42;
            f.setDeltaMovement(Math.cos(a) * out, 0.55 + random.nextDouble() * 0.45, Math.sin(a) * out);
            f.setHurtsEntities(3, 40);
            f.getPersistentData().putBoolean(ORE, true);
            f.hurtMarked = true;
        }
    }

    // ------------------------------------------------------------------ Black Hole

    private static void hole(LegendEntity e, int t) {
        ServerLevel level = e.src.level();
        Vec3 c = e.position();
        if (t == 1) {
            sound(e, SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.5F);
            e.work = Targets.ball(c, 14);
        }
        float grown = Glide.ease(Math.min(1, t / (float) HOLE_GROWS)), r = HOLE * grown;
        for (Entity o : level.getEntities((Entity) null, AABB.ofSize(c, 56, 56, 56), Entity::isAlive)) {
            boolean food = foe(e.k, o) || o instanceof ItemEntity || o instanceof ExperienceOrb || o instanceof FallingBlockEntity || o instanceof Projectile p && !(p instanceof SpellEntity);
            if (!food)
                continue;
            Vec3 way = c.subtract(o.getBoundingBox().getCenter());
            double far = way.length();
            if (far > 28)
                continue;
            if (far < r + 0.8) {
                if (!(o instanceof LivingEntity victim))
                    o.discard();
                else if (boss(victim)) {
                    if (t % 10 == 0)
                        Effects.hurt(e.k, victim, 30 * e.k.power);
                } else {
                    Effects.hurt(e.k, victim, 100000);
                    if (victim.isAlive())
                        victim.kill();
                    victim.setPos(c.x, c.y, c.z);
                }
                continue;
            }
            // It falls in, turning.
            Vec3 pull = way.normalize(), side = pull.cross(new Vec3(0, 1, 0)).normalize();
            double strong = Math.min(1.5, (0.25 + grown) * 9 / far) * (boss(o) ? 0.25 : 1);
            o.setDeltaMovement(o.getDeltaMovement().scale(0.7).add(pull.scale(strong * 0.5)).add(side.scale(strong * 0.32)));
            o.hurtMarked = true;
            o.resetFallDistance();
        }
        // The land goes too, from the middle out, a little ragged.
        double reach = Math.min(12, t * 0.085);
        for (int n = 0; n < 160 && e.done < e.work.size(); e.done++) {
            BlockPos p = e.work.get(e.done).pos();
            double far = p.getCenter().distanceTo(c);
            if (far > reach)
                break;
            if (far > 9 && (p.hashCode() * 31 >>> 5) % 5 < (far - 9) * 1.7)
                continue;
            if (e.scar.erase(e.k, p))
                n++;
        }
        if (t == e.life() - 2) {
            e.src.show(FxKind.BURST, c, new Vec3(0, 1, 0), 16, 0x8A4BF0, 0xFFB36A, 24, List.of());
            for (int i = 0; i < 2; i++)
                sound(e, SoundEvents.WARDEN_SONIC_BOOM, 5, 0.5F + i * 0.2F);
            for (LivingEntity o : foes(e, c, 20))
                Effects.push(e.k, o, o.position().subtract(c).normalize().scale(1.6).add(0, 0.4, 0));
        }
    }

    // ------------------------------------------------------------------ Sonic Flight

    private static void flight(LegendEntity e, int t) {
        ServerPlayer p = e.src.caster();
        Vec3 here = p.position();
        e.setPos(here);
        Effects.keepSafe(p, 40);
        if (t == 1) {
            var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (fly != null && !fly.hasModifier(FLIGHT.id()))
                fly.addTransientModifier(FLIGHT);
            p.stopRiding();
            sound(e, SoundEvents.BREEZE_INHALE, 2, 0.6F);
        }
        if (t < FLIGHT_WAITS) {
            e.last = here;
            return;
        }
        if (t == FLIGHT_WAITS) {
            sound(e, SoundEvents.WARDEN_SONIC_BOOM, 3, 1.3F);
            sound(e, SoundEvents.GENERIC_EXPLODE.value(), 2, 1.6F);
            e.src.show(FxKind.BURST, p.getBoundingBox().getCenter(), p.getLookAngle(), 7, 0xA8ECFF, 0xFFFFFF, 16, List.of());
        }
        Vec3 moved = here.subtract(e.last);
        e.rest.values().removeIf(until -> until < t);
        for (double k = 0; k <= 1; k += 0.25)
            for (LivingEntity o : foes(e, e.last.add(moved.scale(k)).add(0, 1, 0), 5))
                if (e.rest.putIfAbsent(o, t + 20) == null) {
                    Effects.hurt(e.k, o, 16 * e.k.power);
                    Effects.push(e.k, o, o.position().subtract(here).multiply(1, 0, 1).normalize().add(moved.scale(0.4)).add(0, 0.6, 0));
                }
        // Leaves and windows don't survive it.
        if (moved.length() > 1)
            for (Spot s : Targets.ball(here.add(0, 1, 0), 3.5F)) {
                BlockState b = e.src.level().getBlockState(s.pos());
                float hard = b.getDestroySpeed(e.src.level(), s.pos());
                if (!b.isAir() && !b.liquid() && (b.is(BlockTags.LEAVES) || b.is(Tags.Blocks.GLASS_BLOCKS) || b.is(Tags.Blocks.GLASS_PANES) || hard >= 0 && hard < 0.21F && !b.hasBlockEntity()))
                    e.scar.erase(e.k, s.pos());
            }
        e.last = here;
        if (t > FLIGHT_WAITS + 20 && moved.length() < 0.45) {
            e.src.show(FxKind.AREA, here.add(0, 0.1, 0), new Vec3(0, 1, 0), 9, 0xA8ECFF, 0xFFFFFF, 22, Legend.SONIC_FLIGHT.glyphs);
            e.src.show(FxKind.BURST, here.add(0, 1, 0), new Vec3(0, 1, 0), 9, 0xA8ECFF, 0xFFFFFF, 18, List.of());
            sound(e, SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, 0.6F);
            for (LivingEntity o : foes(e, here, 9)) {
                Effects.hurt(e.k, o, 26 * e.k.power);
                Effects.push(e.k, o, o.position().subtract(here).normalize().scale(1.3).add(0, 0.8, 0));
            }
            e.discard();
        }
    }

    // ------------------------------------------------------------------ Last Word

    private static void word(LegendEntity e, int t) {
        if (!(e.subject() instanceof LivingEntity victim) || !victim.isAlive()) {
            if (t < SCYTHE_FALLS)
                e.discard();
            return;
        }
        if (t < SCYTHE_FALLS) {
            e.setPos(victim.position());
            victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
            victim.hurtMarked = true;
            if (t % 20 == 1) {
                Effects.give(victim, MobEffects.MOVEMENT_SLOWDOWN, 40, 9);
                Effects.give(victim, Gyromancy.SILENCED, 40, 0);
                Effects.give(victim, MobEffects.GLOWING, 40, 0);
                e.level().playSound(null, victim.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4, 0.5F);
                e.src.show(FxKind.IMPACT, victim.getBoundingBox().getCenter(), new Vec3(0, 1, 0), victim.getBbWidth() * 2 + 1, 0xE0305A, 0x1A0A14, 18, List.of());
            }
        }
        if (t != SCYTHE_FALLS)
            return;
        e.level().playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 4, 0.4F);
        e.level().playSound(null, victim.blockPosition(), SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 1.5F, 0.6F);
        e.src.show(FxKind.BURST, victim.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 5, 0xE0305A, 0xFFFFFF, 18, List.of());
        if (victim instanceof Keeper)
            Effects.hurt(e.k, victim, 40);
        else if (boss(victim)) {
            victim.setHealth(Math.max(1, victim.getHealth() - victim.getMaxHealth() / 2));
            Effects.hurt(e.k, victim, 2);
        } else {
            Effects.hurt(e.k, victim, 1000000);
            if (victim.isAlive())
                victim.hurt(e.level().damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    // ------------------------------------------------------------------ Rewind

    private static void rewind(LegendEntity e, int t) {
        int wait = 6, turning = Timeline.SPAN / Timeline.BEAT;
        if (t == 1) {
            sound(e, SoundEvents.BEACON_DEACTIVATE, 2, 0.5F);
            e.drawing = null;
        }
        if (t == wait)
            e.undoing = Timeline.undo(e);
        if (t == wait + 2)
            e.trips = Timeline.trips(e);
        int step = t - wait - 2;
        if (step < 0 || step > turning)
            return;
        if (step % 4 == 0)
            sound(e, SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 0.5F + step * 0.03F);
        for (Timeline.Trip trip : e.trips) {
            if (!trip.who().isAlive() || step >= trip.path().size())
                continue;
            Timeline.Moment m = trip.path().get(step);
            Entity who = trip.who();
            who.setDeltaMovement(Vec3.ZERO);
            who.resetFallDistance();
            if (who instanceof ServerPlayer p)
                p.connection.teleport(m.at().x, m.at().y, m.at().z, m.yaw(), m.pitch());
            else
                who.teleportTo(m.at().x, m.at().y, m.at().z);
            if (step == trip.path().size() - 1 && who instanceof LivingEntity l) {
                l.setHealth(Math.max(l == e.src.caster() ? l.getHealth() : 1, m.health()));
                l.clearFire();
                if (l instanceof ServerPlayer p) {
                    p.getFoodData().setFoodLevel(Math.max(p.getFoodData().getFoodLevel(), m.food()));
                    Effects.keepSafe(p, 60);
                }
            }
        }
        int each = Mth.ceil(e.undoing.size() / (float) turning), from = Math.min(e.undoing.size(), step * each);
        e.undoing.subList(from, Math.min(e.undoing.size(), from + each)).forEach(Runnable::run);
        if (step == turning)
            sound(e, SoundEvents.BEACON_ACTIVATE, 2, 1.4F);
    }

    // ------------------------------------------------------------------ Held Breath

    private static void breath(LegendEntity e, int t) {
        if (t == 1) {
            sound(e, SoundEvents.BEACON_DEACTIVATE, 3, 0.5F);
            sound(e, SoundEvents.BELL_RESONATE, 2, 0.5F);
        }
        HeldBreath.run(e);
        if (t > e.life() - 60 && t % 20 == 0)
            sound(e, SoundEvents.NOTE_BLOCK_HAT.value(), 2, 0.6F);
    }

    // ------------------------------------------------------------------ Apotheosis

    private static void apotheosis(LegendEntity e, int t) {
        ServerPlayer p = e.src.caster();
        if (!p.hasEffect(Gyromancy.APOTHEOSIS)) {
            e.discard();
            return;
        }
        e.setPos(p.position());
        if (t == 1)
            sound(e, SoundEvents.BEACON_POWER_SELECT, 2, 0.8F);
        // Everything that comes too close burns with light.
        if (t % 20 == 0)
            for (LivingEntity o : foes(e, p.getBoundingBox().getCenter(), 5)) {
                Effects.hurt(e.k, o, 4 * e.k.power);
                e.src.show(FxKind.ARC, p.getBoundingBox().getCenter().add(0, 0.8, 0), o.getBoundingBox().getCenter(), 0.08F, 0xFFE28A, 0xFFFFFF, 10, List.of());
            }
        BlockPos under = p.blockPosition();
        if (t % 4 == 0 && p.onGround() && Rulebook.legendsBreak() && e.level().getBlockState(under.below()).is(BlockTags.DIRT) && e.level().isEmptyBlock(under) && Effects.mayChange(e.k, under) && e.random().nextInt(3) == 0)
            e.level().setBlockAndUpdate(under, FLOWERS[e.random().nextInt(FLOWERS.length)].defaultBlockState());
    }

    private static final Block[] FLOWERS = {Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.PINK_TULIP, Blocks.LILY_OF_THE_VALLEY};

    // ------------------------------------------------------------------ Colossus

    private static void colossus(LegendEntity e, int t) {
        ServerPlayer p = e.src.caster();
        if (!p.hasEffect(Gyromancy.COLOSSUS)) {
            e.discard();
            return;
        }
        Vec3 here = p.position();
        e.setPos(here);
        if (t == 1)
            sound(e, SoundEvents.WARDEN_EMERGE, 2, 0.5F);
        // Trees are grass to a giant.
        if (t % 3 == 0 && t > 10)
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(p.getBoundingBox().getMinPosition().add(-1, 0.2, -1)), BlockPos.containing(p.getBoundingBox().getMaxPosition().add(1, 0, 1)))) {
                BlockState b = e.level().getBlockState(q);
                if (b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS) || !b.isAir() && !b.liquid() && b.getDestroySpeed(e.level(), q) == 0 && !b.hasBlockEntity())
                    e.scar.erase(e.k, q);
            }
        if (e.last.multiply(1, 0, 1).distanceTo(here.multiply(1, 0, 1)) < 5 || !p.onGround())
            return;
        e.last = here;
        sound(e, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.5F, 0.5F);
        e.src.show(FxKind.AREA, here.add(0, 0.1, 0), new Vec3(0, 1, 0), 7, 0xC09468, 0x6A5038, 16, List.of());
        ((ServerLevel) e.level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, e.level().getBlockState(p.blockPosition().below())), here.x, here.y + 0.2, here.z, 80, 3, 0.2, 3, 0.2);
        for (LivingEntity o : foes(e, here, 8)) {
            Effects.hurt(e.k, o, 10 * e.k.power);
            Effects.push(e.k, o, o.position().subtract(here).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.75, 0));
        }
    }

    // ------------------------------------------------------------------ Thousand Blades

    private static void blades(LegendEntity e, int t) {
        e.setPos(e.src.caster().position());
        if (t < BLADES_WAIT)
            return;
        if ((t - BLADES_WAIT) % 30 == 0) {
            e.prey.clear();
            foes(e, e.position(), 48).stream().filter(o -> Targets.isEnemy(e.src.caster(), o) || o instanceof Mob m && m.getTarget() != null).sorted(Comparator.comparingDouble(o -> o.distanceToSqr(e))).forEach(e.prey::add);
            e.done = 0;
        }
        e.prey.removeIf(o -> !o.isAlive());
        for (int i = 0; i < 2; i++) {
            Vec3 from = e.position().add(Vec3.directionFromRotation(0, e.random().nextFloat() * 360).scale(e.size())).add(0, 20 + e.random().nextDouble() * 5, 0);
            Entity o = e.prey.isEmpty() ? null : e.prey.get(e.done++ % e.prey.size());
            Vec3 to = o != null ? o.getBoundingBox().getCenter() : ground(e.src.level(), e.position().add((e.random().nextDouble() - 0.5) * 40, 3, (e.random().nextDouble() - 0.5) * 40));
            int fall = 7;
            e.src.show(FxKind.BLADE, from, to, 1.5F, 0xFFF3B0, o != null ? o.getId() : -1, fall + 26, List.of());
            Later.in(e.src.level(), fall, () -> {
                e.level().playSound(null, to.x, to.y, to.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 0.9F, 1.4F);
                if (o instanceof LivingEntity victim && victim.isAlive()) {
                    Effects.hurt(e.k, victim, 22 * e.k.power);
                    e.src.show(FxKind.IMPACT, victim.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 1.6F, 0xFFF3B0, 0xFFFFFF, 10, List.of());
                }
            });
        }
    }

    // ------------------------------------------------------------------ Tempest

    private static void tempest(LegendEntity e, int t) {
        ServerLevel level = e.src.level();
        if (t == 1)
            sound(e, SoundEvents.TRIDENT_THUNDER.value(), 3, 0.6F);
        if (t % 24 == 0)
            sound(e, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.5F, 0.5F);
        // It walks where it was sent, and leans towards whoever is close.
        LivingEntity lure = foes(e, e.position(), 26).stream().filter(o -> Targets.isEnemy(e.src.caster(), o) && o.getY() < e.getY() + 6).min(Comparator.comparingDouble(o -> o.distanceToSqr(e))).orElse(null);
        if (lure != null)
            e.way = e.way.lerp(lure.position().subtract(e.position()).multiply(1, 0, 1).normalize(), 0.08).normalize();
        Vec3 next = ground(level, e.position().add(e.way.scale(0.22)).add(0, 4, 0));
        e.setPos(next.x, Mth.lerp(0.3, e.getY(), next.y), next.z);
        Vec3 c = e.position();
        for (Entity o : level.getEntities((Entity) null, new AABB(c, c).inflate(15, 0, 15).expandTowards(0, 30, 0), Entity::isAlive)) {
            if (!foe(e.k, o) && !(o instanceof ItemEntity) && !(o instanceof FallingBlockEntity))
                continue;
            Vec3 out = o.position().subtract(c).multiply(1, 0, 1);
            double far = Math.max(0.5, out.length()), high = o.getY() - c.y, ring = 2.5 + high * 0.28;
            if (far > 14)
                continue;
            double heavy = boss(o) ? 0.2 : 1;
            Vec3 around = new Vec3(-out.z, 0, out.x).normalize();
            o.setDeltaMovement(o.getDeltaMovement().scale(0.55).add(around.scale(0.55 * heavy)).add(out.normalize().scale((ring - far) * 0.09 * heavy)).add(0, (high < 24 ? 0.24 : -0.15) * heavy, 0));
            o.hurtMarked = true;
            o.resetFallDistance();
            if (t % 12 == 0 && o instanceof LivingEntity l && far < 9)
                Effects.hurt(e.k, l, 4 * e.k.power);
        }
        if (t % 7 == 0) {
            List<LivingEntity> near = foes(e, c.add(0, 6, 0), 20);
            if (!near.isEmpty()) {
                LivingEntity o = near.get(level.random.nextInt(near.size()));
                e.src.show(FxKind.ARC, c.add(0, 26, 0), o.getBoundingBox().getCenter(), 0.16F, 0x8FB2FF, 0xFFFFFF, 9, List.of());
                level.playSound(null, o.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.8F, 1.5F);
                Effects.hurt(e.k, o, 12 * e.k.power);
            }
        }
        // Loose things come along: leaves, grass, soil.
        for (int i = 0; i < 5; i++) {
            BlockPos p = BlockPos.containing(c.add((level.random.nextDouble() - 0.5) * 13, level.random.nextInt(9) - 1, (level.random.nextDouble() - 0.5) * 13));
            BlockState b = level.getBlockState(p);
            float hard = b.getDestroySpeed(level, p);
            if (b.isAir() || b.liquid() || b.hasBlockEntity() || hard < 0 || hard > 0.7F || !level.getBlockState(p.above()).canBeReplaced() || !e.scar.erase(e.k, p))
                continue;
            if (!b.isCollisionShapeFullBlock(level, p) || level.random.nextInt(3) > 0 || level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(p).inflate(24)).size() > 40)
                continue;
            FallingBlockEntity f = FallingBlockEntity.fall(level, p, b);
            f.dropItem = false;
            f.setDeltaMovement(0, 0.6, 0);
            f.hurtMarked = true;
        }
    }

    // ------------------------------------------------------------------ Genesis

    private static boolean barren(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.GRAVEL) || s.is(Blocks.SANDSTONE)
                || s.is(Blocks.RED_SANDSTONE) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(Blocks.END_STONE) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.NYLIUM);
    }

    private static final List<ResourceKey<ConfiguredFeature<?, ?>>> TREES = List.of(TreeFeatures.OAK_BEES_005, TreeFeatures.BIRCH_BEES_005, TreeFeatures.CHERRY_BEES_005, TreeFeatures.FANCY_OAK, TreeFeatures.AZALEA_TREE);
    private static final List<EntityType<? extends Mob>> HERD = List.of(EntityType.SHEEP, EntityType.COW, EntityType.PIG, EntityType.CHICKEN, EntityType.RABBIT, EntityType.HORSE, EntityType.FOX, EntityType.BEE);

    private static void genesis(LegendEntity e, int t) {
        ServerLevel level = e.src.level();
        RandomSource random = level.random;
        Vec3 c = e.position();
        if (t == 1)
            sound(e, SoundEvents.BEACON_ACTIVATE, 3, 0.7F);
        if (t % 10 == 0)
            sound(e, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.6F + t / 160F);
        float before = e.size() * Math.min(1, (t - 1) / 160F), now = e.size() * Math.min(1, t / 160F);
        if (t > 160 || !Rulebook.legendsBreak())
            return;
        int r = Mth.ceil(now);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far < before || far >= now)
                    continue;
                BlockPos top = BlockPos.containing(c.x + x, c.y + 14, c.z + z);
                for (int i = 0; i < 30 && !level.getBlockState(top).blocksMotion(); i++)
                    top = top.below();
                BlockState ground = level.getBlockState(top);
                if (!barren(ground) || level.getBlockState(top.above()).liquid())
                    continue;
                if (ground.is(Blocks.SNOW))
                    e.scar.erase(e.k, top);
                BlockPos up = top.above();
                double wave = Math.sin((c.x + x) * 0.23) + Math.cos((c.z + z) * 0.19) + Math.sin((x - z) * 0.11);
                if (wave < -2.15 && far > 5) {
                    // Low places fill with water.
                    if (level.getBlockState(top.below()).blocksMotion() && level.getBlockState(top.north()).blocksMotion() && level.getBlockState(top.south()).blocksMotion() && level.getBlockState(top.east()).blocksMotion() && level.getBlockState(top.west()).blocksMotion()
                            || level.getBlockState(top.north()).is(Blocks.WATER) || level.getBlockState(top.west()).is(Blocks.WATER)) {
                        if (e.scar.put(e.k, top, Blocks.WATER.defaultBlockState())) {
                            e.scar.put(e.k, top.below(), Blocks.CLAY.defaultBlockState());
                            if (random.nextInt(9) == 0)
                                e.scar.put(e.k, up, Blocks.LILY_PAD.defaultBlockState());
                        }
                        continue;
                    }
                }
                if (!ground.is(Blocks.GRASS_BLOCK) && !e.scar.put(e.k, top, Blocks.GRASS_BLOCK.defaultBlockState()))
                    continue;
                for (int i = 1; i <= 2; i++)
                    if (barren(level.getBlockState(top.below(i))) && !level.getBlockState(top.below(i)).is(BlockTags.DIRT))
                        e.scar.put(e.k, top.below(i), Blocks.DIRT.defaultBlockState());
                if (!level.getBlockState(up).canBeReplaced())
                    continue;
                int luck = random.nextInt(100);
                if (luck < 1 && far > 4) {
                    BlockPos root = up;
                    Later.in(level, 4 + random.nextInt(12), () -> tree(e, root));
                } else if (luck < 34)
                    e.scar.put(e.k, up, Blocks.SHORT_GRASS.defaultBlockState());
                else if (luck < 44)
                    e.scar.put(e.k, up, FLOWERS[random.nextInt(FLOWERS.length)].defaultBlockState());
                else if (luck < 47)
                    e.scar.put(e.k, up, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                else if (luck == 50 && random.nextInt(5) == 0) {
                    Mob m = HERD.get(random.nextInt(HERD.size())).create(level);
                    if (m != null) {
                        m.moveTo(up.getX() + 0.5, up.getY(), up.getZ() + 0.5, random.nextFloat() * 360, 0);
                        m.finalizeSpawn(level, level.getCurrentDifficultyAt(up), MobSpawnType.MOB_SUMMONED, null);
                        level.addFreshEntity(m);
                    }
                }
                if (random.nextInt(14) == 0)
                    Effects.sparkle(e.k, up.getCenter(), Glyph.GROW, 3);
            }
    }

    /** A grown tree. What it covers is remembered, so that Revert takes it away too. */
    private static void tree(LegendEntity e, BlockPos root) {
        ServerLevel level = e.src.level();
        if (!Effects.mayChange(e.k, root))
            return;
        BlockState was = level.getBlockState(root);
        java.util.Map<BlockPos, BlockState> before = new java.util.HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(root.offset(-5, 0, -5), root.offset(5, 14, 5)))
            before.put(p.immutable(), level.getBlockState(p));
        level.setBlock(root, Blocks.AIR.defaultBlockState(), 2);
        level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(TREES.get(level.random.nextInt(TREES.size())))
                .ifPresent(f -> f.value().place(level, level.getChunkSource().getGenerator(), level.random, root));
        if (level.isEmptyBlock(root))
            level.setBlock(root, was, 2);
        else
            level.playSound(null, root, SoundEvents.CHERRY_WOOD_PLACE, SoundSource.BLOCKS, 1, 0.7F);
        before.forEach(e.scar::note);
    }

    // ------------------------------------------------------------------ The Great Wheel

    private static void wheel(LegendEntity e, int t) {
        ServerLevel level = e.src.level();
        if (t == 1)
            sound(e, SoundEvents.END_PORTAL_SPAWN, 1.5F, 0.5F);
        if (t < WHEEL_OPENS || t > e.life() - 14) {
            if (t % 12 == 0)
                sound(e, SoundEvents.AMETHYST_BLOCK_RESONATE, 3, 0.4F + t / 80F);
            return;
        }
        if (t == WHEEL_OPENS)
            sound(e, SoundEvents.WARDEN_SONIC_BOOM, 6, 0.5F);
        if (t % 12 == 0)
            sound(e, SoundEvents.BEACON_AMBIENT, 4, 0.5F);
        // The column goes where its master looks.
        ServerPlayer p = e.src.caster();
        Aim gaze = Targets.ray(e.src.refreshed(), p.getEyePosition(), p.getLookAngle(), SIGHT, true);
        Vec3 want = gaze.point().subtract(e.position()).multiply(1, 0, 1);
        Vec3 at = e.position().add(want.length() > 0.9 ? want.normalize().scale(0.9) : want);
        e.setPos(at.x, Mth.lerp(0.25, e.getY(), gaze.point().y), at.z);
        Vec3 c = e.position();
        double r = 5;
        if (t % 5 == 0)
            for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1, 12, r + 1).expandTowards(0, 50, 0), o -> foe(e.k, o)))
                if (o.position().subtract(c).multiply(1, 0, 1).length() < r + 1) {
                    Effects.hurt(e.k, o, 35 * e.k.power);
                    o.igniteForSeconds(5);
                }
        // Ten blocks deep, no more.
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > 5.6)
                    continue;
                BlockPos column = BlockPos.containing(c.x + x, 0, c.z + z);
                Integer known = e.ground.get(column);
                if (known == null) {
                    int y = Mth.floor(c.y) + 24;
                    while (y > c.y - 24 && level.getBlockState(column.atY(y)).isAir())
                        y--;
                    e.ground.put(column, known = y);
                }
                int depth = far > 4.6 ? 6 : 10;
                for (int i = 0, n = 0; i < depth && n < 2; i++) {
                    BlockPos q = column.atY(known - i);
                    BlockState b = level.getBlockState(q);
                    if (b.isAir())
                        continue;
                    n++;
                    if (i == depth - 1) {
                        if (!b.is(Blocks.MAGMA_BLOCK) && b.isCollisionShapeFullBlock(level, q))
                            e.scar.put(e.k, q, (level.random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : b.is(BlockTags.SAND) ? Blocks.GLASS : Blocks.SMOOTH_BASALT).defaultBlockState());
                    } else
                        e.scar.erase(e.k, q);
                }
            }
    }

    private Legends() {}

    /** The same easing as the drawings, so that what is seen is what kills. */
    private static final class Glide {
        static float ease(float t) {
            float u = 1 - Mth.clamp(t, 0, 1);
            return 1 - u * u * u;
        }
    }
}
