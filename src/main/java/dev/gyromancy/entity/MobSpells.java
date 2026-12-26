package dev.gyromancy.entity;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.Payloads.Fx;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Later;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Spells of creatures. Each one first shows its glyph where it will strike, so it can always be avoided. */
public final class MobSpells {
    public static void show(ServerLevel level, FxKind kind, Vec3 a, Vec3 b, float size, Glyph g, int ticks) {
        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 80, new Fx(kind, a, b, size, g.color, g.lightColor(), ticks, g.ordinal() % 2 == 0, List.of(g, g, g)));
    }

    /** Casts one glyph at a target. Returns how long the warning lasts. */
    public static int cast(Mob mob, Glyph g, LivingEntity target, float damage) {
        ServerLevel level = (ServerLevel) mob.level();
        boolean around = g == Glyph.PUSH || g == Glyph.PULL || g == Glyph.EXPLODE;
        Vec3 at = around ? new Vec3(mob.getX(), target.getY() + 0.1, mob.getZ()) : target.position().add(0, 0.1, 0);
        float radius = around ? mob instanceof Keeper ? 11 : 7 : g == Glyph.STORM ? 1.8F : 2.6F;
        int wait = around ? 34 : 26;
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 80, new Fx(FxKind.AREA, at, new Vec3(0, 1, 0), radius, g.color, g.lightColor(), wait + 4,
                g.ordinal() % 2 == 0, List.of(g, g, g)));
        level.playSound(null, mob.blockPosition(), g.ordinal() % 2 == 0 ? Gyromancy.CAST_SOUND.get() : Gyromancy.CAST_WIDDERSHINS_SOUND.get(), SoundSource.HOSTILE, 1.4F, 0.7F);
        Later.in(level, wait, () -> {
            if (!mob.isAlive())
                return;
            show(level, g == Glyph.STORM ? FxKind.PILLAR : FxKind.BURST, at, new Vec3(0, 1, 0), g == Glyph.STORM ? 0.9F : radius, g, 16);
            level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, 5, radius * 2), e -> e != mob && e.isAlive()
                    && !(e instanceof Sentinel) && !(e instanceof Keeper) && !(e instanceof Hollow) && e.distanceToSqr(at.x, e.getY(), at.z) < radius * radius))
                strike(mob, g, damage).accept(e);
        });
        return wait;
    }

    private static Consumer<LivingEntity> strike(Mob mob, Glyph g, float damage) {
        return e -> {
            Vec3 away = e.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            var source = mob.damageSources().indirectMagic(mob, mob);
            switch (g) {
                case FLAME -> {
                    e.hurt(source, damage);
                    e.igniteForSeconds(4);
                }
                case FROST -> {
                    e.hurt(source, damage * 0.8F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 160));
                }
                case WITHER -> {
                    e.hurt(source, damage * 0.6F);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
                case PUSH -> {
                    e.hurt(source, damage * 0.5F);
                    fling(e, away.scale(1.6).add(0, 0.5, 0));
                }
                case PULL -> fling(e, away.scale(-1.3).add(0, 0.3, 0));
                case LIFT -> {
                    e.hurt(source, damage * 0.4F);
                    fling(e, new Vec3(0, 1.15, 0));
                }
                case SLAM -> {
                    e.hurt(source, damage * 1.2F);
                    fling(e, new Vec3(0, -1.2, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                }
                case SILENCE -> e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80));
                default -> e.hurt(source, damage * (g == Glyph.STORM ? 1.4F : 1));
            }
        };
    }

    private static void fling(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    private MobSpells() {}
}
