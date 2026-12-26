package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.Payloads.Fx;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Aim;
import dev.gyromancy.spell.Targets.Spot;
import dev.gyromancy.world.Breath;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Where a spell starts.
 * @param hand  true when it leaves a wand or a machine, false when another spell releases it
 * @param self  who Self is: the caster at first, then whoever was hit. Null when a block was hit, and for machines.
 * @param spot  the block that Self is when it isn't a creature
 * @param prey  what Touch means when nobody looks at anything, such as whoever struck a piece of armor
 */
public record Source(ServerLevel level, ServerPlayer caster, Vec3 pos, Vec3 dir, boolean hand, boolean sunwise, float power,
                     @Nullable Entity self, @Nullable Spot spot, @Nullable Aim prey, Gifts gifts) {

    /** From a player, or from the invisible hand of a machine. */
    public static Source fromWand(ServerPlayer caster, boolean sunwise) {
        // Deployers and readers have no body. The tests tag their stand-in, which does.
        boolean machine = caster instanceof FakePlayer && !caster.getTags().contains("gyromancy_person");
        return new Source(caster.serverLevel(), caster, caster.getEyePosition(), caster.getLookAngle(), true, sunwise, 1, machine ? null : caster, null, null,
                machine ? Gifts.of(Breath.at(caster.serverLevel(), caster.blockPosition())) : Breath.gifts(caster));
    }

    /** Released by another spell that has struck a creature. Touch then follows the eyes of that creature. */
    public Source on(Entity struck, Vec3 at) {
        Vec3 look = struck instanceof LivingEntity l ? l.getLookAngle() : dir;
        return new Source(level, caster, at, look, false, sunwise, power, struck, null, null, gifts);
    }

    /** Released by another spell that has struck a block, or nothing. Touch then goes straight away from it. */
    public Source on(@Nullable Spot struck, Vec3 at) {
        Vec3 away = struck == null ? dir : Vec3.atLowerCornerOf(struck.face().getNormal());
        return new Source(level, caster, at.add(away.scale(0.1)), away, false, sunwise, power, null, struck, null, gifts);
    }

    public Source times(float factor) {
        return new Source(level, caster, pos, dir, hand, sunwise, power * factor, self, spot, prey, gifts);
    }

    public Source towards(Vec3 dir) {
        return new Source(level, caster, pos, dir, hand, sunwise, power, self, spot, prey, gifts);
    }

    public Source with(Aim prey) {
        return new Source(level, caster, pos, dir, hand, sunwise, power, self, spot, prey, gifts);
    }

    /** The same source, turned sideways by some degrees. */
    public Source turned(float degrees) {
        return degrees == 0 ? this : towards(dir.yRot((float) Math.toRadians(-degrees)));
    }

    /** After a delay, a spell from the wand follows the player. */
    public Source refreshed() {
        return hand && self == caster ? new Source(level, caster, caster.getEyePosition(), caster.getLookAngle(), true, sunwise, power, self, spot, prey, gifts) : this;
    }

    /** Where eyes see from: a creature that was hit looks from its own head. */
    public Vec3 eyes() {
        return !hand && self instanceof LivingEntity l ? l.getEyePosition() : pos;
    }

    /** True for someone who aims with their own eyes. Machines, spirits and released spells only see what is close. */
    public boolean seesFar() {
        return hand && self != null;
    }

    /** The caster is dead, gone, or in another dimension. */
    public boolean isGone() {
        return !caster.isAlive() || caster.level() != level;
    }

    /** The middle of whatever Self is. */
    public Vec3 heart() {
        return self != null ? self.getBoundingBox().getCenter() : spot != null ? spot.pos().getCenter() : pos;
    }

    /** Where the visible part of the spell leaves from: the tip of the wand rather than the eyes. */
    public Vec3 tip() {
        if (!hand)
            return eyes();
        if (self == null)
            return pos;
        Vec3 side = Vec3.directionFromRotation(0, caster.getYRot() + 90);
        return pos.add(dir.scale(0.7)).add(side.scale(0.28)).add(0, -0.22, 0);
    }

    public void show(FxKind kind, Vec3 a, Vec3 b, float size, int color, int second, int ticks, List<Glyph> glyphs) {
        // Whoever casts always sees it, however far it lands.
        Fx fx = new Fx(kind, a, b, size, color, second, ticks, sunwise, glyphs);
        boolean far = caster.connection != null && !(caster instanceof FakePlayer) && caster.level() == level && caster.position().distanceToSqr(a) >= 72 * 72;
        PacketDistributor.sendToPlayersNear(level, far ? caster : null, a.x, a.y, a.z, 72, fx);
        if (far)
            PacketDistributor.sendToPlayer(caster, fx);
    }
}
