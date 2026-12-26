package dev.gyromancy.spell;

import dev.gyromancy.world.Current;
import java.util.Set;

/**
 * What the currents lend to a spell. Each current changes one thing, and only one.
 * @param swift   Wind: how much faster and further projectiles fly
 * @param care    Tide: how much stronger what heals and protects gets
 * @param lasting Sky: how much longer everything lasts
 * @param harm    Ember: how much harder attacks hit
 * @param price   Void: what is left of the price
 * @param power   Unison: everything
 */
public record Gifts(float swift, float care, float lasting, float harm, float price, float power) {
    public static final Gifts NONE = new Gifts(1, 1, 1, 1, 1, 1);

    /** @param share 1 for a current that is really there, less for what a tinted jewel remembers of it */
    public Gifts with(Current c, float share) {
        return switch (c) {
            case WIND -> new Gifts(Math.max(swift, 1 + 0.5F * share), care, lasting, harm, price, power);
            case TIDE -> new Gifts(swift, Math.max(care, 1 + share), lasting, harm, price, power);
            case SKY -> new Gifts(swift, care, Math.max(lasting, 1 + share), harm, price, power);
            case EMBER -> new Gifts(swift, care, lasting, Math.max(harm, 1 + 0.25F * share), price, power);
            case VOID -> new Gifts(swift, care, lasting, harm, Math.min(price, 1 - 0.3F * share), power);
            case UNISON -> new Gifts(swift, care, lasting, harm, 0, 2);
            default -> this;
        };
    }

    public static Gifts of(Set<Current> felt) {
        Gifts g = NONE;
        for (Current c : felt)
            g = g.with(c, 1);
        return g;
    }
}
