package dev.gyromancy.world;

import net.minecraft.world.phys.Vec3;

/**
 * A current as it is felt at one place.
 * @param strength from 0 to 1, falls with the distance to the line
 * @param rpm      speed of the line; positive runs sunwise
 * @param stress   stress units it can give here
 * @param line     the same number everywhere along one line
 * @param point    the closest point of the line, and which way it runs there
 * @param held     true for a line that pylons carry: they draw it themselves, for anyone to see
 */
public record Flow(Braid braid, float strength, float rpm, float stress, long line, Vec3 point, Vec3 along, boolean held) {
    public boolean has(Current c) {
        return braid.has(c);
    }

    /** Stress units per RPM, the way Create counts them. */
    public float capacity() {
        return rpm == 0 ? 0 : stress / Math.abs(rpm);
    }

    /** Two lines as one: the speed of the faster, the strength of both. */
    public Flow with(Flow other) {
        return new Flow(braid.with(other.braid), Math.max(strength, other.strength), Math.abs(rpm) >= Math.abs(other.rpm) ? rpm : other.rpm, stress + other.stress, line, point, along, held);
    }
}
