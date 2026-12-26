package dev.gyromancy.world;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Currents that run together in one line, and the gifts they have woven. Two currents that meet make their blend, and keep it when more of them join.
 * With all six, there is Unison.
 * @param bits one bit for each {@link Current}
 */
public record Braid(int bits) {
    public static final Braid NONE = new Braid(0);
    private static final int ALL = (1 << Current.PURE.length) - 1;

    public static Braid of(Current c) {
        return c == Current.UNISON ? new Braid(ALL | bit(c)) : c.isBlend() ? new Braid(bit(c) | bit(c.first) | bit(c.second)) : new Braid(bit(c));
    }

    private static int bit(Current c) {
        return 1 << c.ordinal();
    }

    public boolean has(Current c) {
        return (bits & bit(c)) != 0;
    }

    public boolean isEmpty() {
        return bits == 0;
    }

    /** How many currents run in it. */
    public int size() {
        return Integer.bitCount(bits & ALL);
    }

    public List<Current> pures() {
        List<Current> list = new ArrayList<>();
        for (Current c : Current.PURE)
            if (has(c))
                list.add(c);
        return list;
    }

    /** Everything it gives: its currents and what they have woven. */
    public Set<Current> all() {
        Set<Current> set = EnumSet.noneOf(Current.class);
        for (Current c : Current.values())
            if (has(c))
                set.add(c);
        return set;
    }

    /** Both together. Two single currents weave their blend. */
    public Braid with(Braid other) {
        int sum = bits | other.bits;
        if (size() == 1 && other.size() == 1 && bits != other.bits)
            sum |= bit(Current.blend(pures().getFirst(), other.pures().getFirst()));
        if ((sum & ALL) == ALL)
            sum |= bit(Current.UNISON);
        return new Braid(sum);
    }

    /** Only the first few currents, for whatever can't hold them all. */
    public Braid limit(int most) {
        if (size() <= most)
            return this;
        Braid kept = NONE;
        for (Current blend : all())
            if (blend.isBlend() && kept.size() + 2 <= most)
                kept = new Braid(kept.bits | of(blend).bits);
        for (Current c : pures())
            if (kept.size() < most && !kept.has(c))
                kept = new Braid(kept.bits | bit(c));
        return kept;
    }

    /** The one name and look that fits it best. */
    public Current lead() {
        if (has(Current.UNISON))
            return Current.UNISON;
        if (size() == 2)
            for (Current c : Current.values())
                if (c.isBlend() && has(c))
                    return c;
        return pures().isEmpty() ? Current.WIND : pures().getFirst();
    }

    /** "Storm", or "Wind + Tide + Deep" when there is no better word. */
    public MutableComponent title() {
        if (size() < 3 || has(Current.UNISON))
            return lead().title();
        MutableComponent c = Component.empty();
        for (Current p : pures())
            c.append(c.getSiblings().isEmpty() ? "" : " + ").append(p.title());
        return c;
    }

    /** Its colours side by side, one after the other along a line or around a jewel. */
    public int color(int i) {
        List<Current> p = pures();
        return p.isEmpty() ? 0xFFFFFF : p.get(Math.floorMod(i, p.size())).color;
    }
}
