package dev.gyromancy.glyph;

import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.Reaction;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** What a ring means once it has been read: a tree of spells, ready to be played back. */
public sealed interface Spell {

    /** Positions on the ring that belong to this spell, from (included) to (excluded). */
    int from();

    int to();

    /** What all its glyphs multiply the price by. */
    float price();

    /** Number of shots this spell fires, everything it carries included. */
    int shots(int copies);

    /** Every effect in this spell and in what it carries, in order. Used for colours. */
    void collectEffects(List<Glyph> into);

    default List<Glyph> allEffects() {
        List<Glyph> list = new ArrayList<>();
        collectEffects(list);
        return list;
    }

    /** The first shot that leaves. */
    Shot first();

    /** Every infused spell and every Legend in this spell and in what it carries. */
    void collectNames(List<Reaction> spells, List<Legend> legends);

    default boolean isLegendary() {
        List<Legend> found = new ArrayList<>();
        collectNames(new ArrayList<>(), found);
        return !found.isEmpty();
    }

    /**
     * One target, and what happens there.
     * @param shape     the form that the target took, or the projectile that flies there. The names of forms are glyphs too: Rain, Wall, Dome...
     * @param target    Touch, Self or Closest
     * @param filter    what may be touched, or null for everything
     * @param shaping   settings of the form or of the projectile. Those that made the form are already used up.
     * @param effects   none, one, or the three of a Legend
     * @param modifiers settings of the effect
     */
    record Shot(Glyph shape, Glyph target, @Nullable Glyph filter, List<Glyph> shaping, List<Glyph> effects, List<Glyph> modifiers,
                @Nullable Glyph trigger, @Nullable Spell payload, int from, int to, float ownPrice) implements Spell {

        private static int count(List<Glyph> list, Glyph what) {
            int n = 0;
            for (Glyph g : list)
                if (g == what)
                    n++;
            return n;
        }

        /** How often a setting stands behind the effect. */
        public int count(Glyph setting) {
            return count(modifiers, setting);
        }

        public boolean has(Glyph setting) {
            return modifiers.contains(setting);
        }

        /** How often a setting stands behind the target or the projectile. */
        public int shaped(Glyph setting) {
            return count(shaping, setting);
        }

        public boolean aims(Glyph glyph) {
            return target == glyph || filter == glyph;
        }

        public boolean isProjectile() {
            return shape.kind == Glyph.Kind.PROJECTILE;
        }

        /** What its glyphs have fused into, or null. */
        @Nullable
        public Reaction reaction() {
            return effects.size() == 1 && isProjectile() ? Reaction.of(shape, effects.getFirst()) : null;
        }

        @Nullable
        public Legend legend() {
            return effects.size() == 3 ? Legend.of(effects) : null;
        }

        /** Whether another spell of the same group aims at the very same place. */
        public boolean sharesAim(Shot other) {
            return shape == other.shape && target == other.target && filter == other.filter && shaping.equals(other.shaping);
        }

        @Override
        public void collectNames(List<Reaction> spells, List<Legend> legends) {
            if (reaction() != null)
                spells.add(reaction());
            if (legend() != null)
                legends.add(legend());
            if (payload != null)
                payload.collectNames(spells, legends);
        }

        public int copies() {
            return 1 << Math.min(3, shaped(Glyph.SPLIT));
        }

        @Override
        public float price() {
            return ownPrice * (payload == null ? 1 : payload.price());
        }

        @Override
        public int shots(int copies) {
            int mine = Math.min(9999, copies * copies());
            return mine + (payload == null ? 0 : payload.shots(mine));
        }

        @Override
        public void collectEffects(List<Glyph> into) {
            into.addAll(effects);
            if (payload != null)
                payload.collectEffects(into);
        }

        @Override
        public Shot first() {
            return this;
        }
    }

    /** Spells fired together by Pair or Trio. */
    record Together(List<Spell> spells, int from, int to, float ownPrice) implements Spell {
        @Override
        public float price() {
            float p = ownPrice;
            for (Spell s : spells)
                p *= s.price();
            return p;
        }

        @Override
        public int shots(int copies) {
            return spells.stream().mapToInt(s -> s.shots(copies)).sum();
        }

        @Override
        public void collectEffects(List<Glyph> into) {
            spells.forEach(s -> s.collectEffects(into));
        }

        @Override
        public void collectNames(List<Reaction> found, List<Legend> legends) {
            spells.forEach(s -> s.collectNames(found, legends));
        }

        @Override
        public Shot first() {
            return spells.getFirst().first();
        }
    }
}
