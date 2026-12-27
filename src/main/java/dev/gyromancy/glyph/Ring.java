package dev.gyromancy.glyph;

import dev.gyromancy.glyph.Glyph.Kind;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.glyph.Spell.Together;
import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.Reaction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Reads a ring, like a sentence: where, then what.
 * <pre>Target · settings · filter · [projectile · settings] · [effect · settings] · [trigger, and the next spell]</pre>
 * One effect per spell. Pair and Trio fire several, and an effect that comes without a target takes the one before it. Three effects in a row are the words of a Legend.
 * A setting changes the glyph before it. Every glyph has to mean something: a ring with a mistake casts nothing, and the mistake says why.
 */
public final class Ring {
    public static final int MAX_CHAIN = 3, MAX_SHOTS = 32, MAX_SAME = 3;

    /** What can be wrong. Each one has a sentence, "gyromancy.clue." and its name, that may use up to two glyphs. */
    public enum Problem {
        NONE, EMPTY, ASLEEP, NO_TARGET, NOTHING, AREA_FIRST, NO_FORM, AFTER_SHOT, AFTER_EFFECT, NOT_ON_SHOT, SHOT_TARGET, SETTLE_SHOT, WIDEN_TARGET, USELESS,
        TOO_MANY, TWO_FILTERS, FILTER_LATE, FILTER_EFFECT, NOT_IN_YOU, NO_SELF, NO_PAIR, NO_CHARM, NO_LEGEND, LEGEND_ALONE, LEGEND_PLAIN, THREE_EFFECTS, TWO_SHOTS, SHOT_LATE,
        LOOSE_TRIGGER, TWO_TRIGGERS, CHAIN_TOO_LONG, LOOSE_GROUP, NESTED_GROUP, STRAIN
    }

    /**
     * @param turns   one entry per circle the player draws
     * @param problem what is wrong, or NONE
     * @param at      position of the glyph that causes the problem, or -1
     * @param names   glyphs that the sentence about the problem speaks of
     */
    public record Reading(List<Spell> turns, Problem problem, int at, List<Glyph> names) {
        public boolean works() {
            return problem == Problem.NONE;
        }

        /** A sentence about the mistake, and how to put it right. */
        public Component clue() {
            return Component.translatable("gyromancy.clue." + problem.name().toLowerCase(Locale.ROOT), names.stream().map(Glyph::title).toArray());
        }
    }

    private static final class Mistake extends RuntimeException {
        final Problem problem;
        final int at;
        final List<Glyph> names;

        Mistake(Problem problem, int at, Glyph... names) {
            super(null, null, false, false);
            this.problem = problem;
            this.at = at;
            this.names = List.of(names);
        }
    }

    private final List<Glyph> ring;
    private int next;

    private Ring(List<Glyph> ring) {
        this.ring = ring;
    }

    public static Reading read(List<Glyph> ring) {
        if (ring.isEmpty())
            return new Reading(List.of(), Problem.EMPTY, -1, List.of());
        try {
            Ring reader = new Ring(ring);
            List<Spell> turns = new ArrayList<>();
            while (reader.next < ring.size()) {
                Spell spell = reader.spell(1, false);
                if (spell.shots(1) > MAX_SHOTS)
                    throw new Mistake(Problem.STRAIN, spell.from());
                turns.add(spell);
            }
            return new Reading(List.copyOf(turns), Problem.NONE, -1, List.of());
        } catch (Mistake m) {
            return new Reading(List.of(), m.problem, m.at, m.names);
        }
    }

    private Glyph peek() {
        return next < ring.size() ? ring.get(next) : null;
    }

    private boolean ahead(Kind kind) {
        return next < ring.size() && ring.get(next).kind == kind;
    }

    /** @param carried true for a spell that another one releases: Self is then what was hit */
    private Spell spell(int depth, boolean carried) {
        Glyph g = peek();
        if (g.kind != Kind.GROUP)
            return shot(depth, carried, null, false);
        int from = next++, count = g == Glyph.PAIR ? 2 : 3;
        List<Spell> spells = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (peek() == null)
                throw new Mistake(Problem.LOOSE_GROUP, from, g);
            if (ahead(Kind.GROUP))
                throw new Mistake(Problem.NESTED_GROUP, next, peek(), g);
            spells.add(shot(depth, carried, i == 0 ? null : (Shot) spells.getLast(), true));
        }
        return new Together(List.copyOf(spells), from, next, g.price());
    }

    /** @param before the spell just before this one in a group. An effect without a target uses its place. */
    private Shot shot(int depth, boolean carried, Shot before, boolean grouped) {
        int from = next;
        if (before != null && before.payload() == null && ahead(Kind.EFFECT))
            return what(depth, carried, true, from, before.target(), before.filter(), -1, before.shape(), before.shaping());
        Glyph target = ring.get(next++);
        if (target.sleeps())
            throw new Mistake(Problem.ASLEEP, from, target);
        if (target.kind != Kind.TARGET)
            throw new Mistake(Problem.NO_TARGET, from, target);

        // Where: the settings of the target make a form, and a filter may stand among them.
        List<Glyph> settings = new ArrayList<>();
        List<Integer> places = new ArrayList<>();
        Glyph filter = null;
        int filterAt = -1;
        while (ahead(Kind.MODIFIER) || ahead(Kind.FILTER)) {
            Glyph g = ring.get(next);
            if (g.kind == Kind.FILTER) {
                if (filter != null)
                    throw new Mistake(Problem.TWO_FILTERS, next, filter, g);
                filter = g;
                filterAt = next;
            } else {
                settings.add(g);
                places.add(next);
                limit(settings, g);
            }
            next++;
        }

        Glyph shape = null;
        List<Glyph> shaping = List.of();
        if (ahead(Kind.PROJECTILE)) {
            shape = ring.get(next);
            if (!settings.isEmpty())
                throw new Mistake(Problem.SETTLE_SHOT, places.getFirst(), settings.getFirst(), shape);
            if (target == Glyph.SELF && shape != Glyph.ORBIT)
                throw new Mistake(Problem.SHOT_TARGET, next, shape);
            next++;
            shaping = shaping(shape);
            if (ahead(Kind.FILTER))
                throw new Mistake(Problem.FILTER_LATE, next, peek(), target);
        } else {
            for (int i = 0; i < settings.size(); i++) {
                Glyph g = settings.get(i);
                if (isForShots(g))
                    throw new Mistake(Problem.AFTER_SHOT, places.get(i), g);
                if (g == Glyph.GENTLE || g == Glyph.CHAIN)
                    throw new Mistake(Problem.AFTER_EFFECT, places.get(i), g);
            }
            shape = form(target, settings, places);
            shaping = settings;
        }

        return what(depth, carried, grouped, from, target, filter, filterAt, shape, shaping);
    }

    /** What happens there: one effect, or the three words of a Legend. */
    private Shot what(int depth, boolean carried, boolean grouped, int from, Glyph target, Glyph filter, int filterAt, Glyph shape, List<Glyph> shaping) {
        List<Glyph> effects = new ArrayList<>(), modifiers = List.of();
        int effectAt = next;
        while (ahead(Kind.EFFECT) && !(grouped && effects.size() == 1)) {
            if (effects.size() == 3)
                throw new Mistake(Problem.THREE_EFFECTS, next, peek());
            effects.add(ring.get(next++));
        }
        Reaction fused = null;
        Legend legend = null;
        if (effects.size() == 2)
            throw new Mistake(Problem.NO_PAIR, effectAt + 1, effects.get(0), effects.get(1));
        if (effects.size() == 3) {
            legend = Legend.of(effects);
            if (legend == null)
                throw new Mistake(Problem.NO_LEGEND, effectAt, effects.get(0), effects.get(1), effects.get(2));
            if (shape != Glyph.TOUCH || filter != null)
                throw new Mistake(Problem.LEGEND_ALONE, effectAt, target);
            if (ahead(Kind.MODIFIER) || ahead(Kind.FILTER) || ahead(Kind.TRIGGER))
                throw new Mistake(Problem.LEGEND_PLAIN, next, peek());
        } else if (effects.size() == 1 && shape.kind == Kind.PROJECTILE) {
            fused = Reaction.of(shape, effects.getFirst());
            if (fused == null)
                throw new Mistake(Problem.NO_CHARM, effectAt, shape, effects.getFirst());
        }
        if (effects.size() == 1)
            modifiers = modifiers(effects, fused, target);
        else if (effects.isEmpty() && shape.kind != Kind.PROJECTILE) {
            stray(target);
            throw new Mistake(Problem.NOTHING, next - 1, target);
        }
        if (filter != null) {
            if (!carried && target == Glyph.SELF && shape == Glyph.TOUCH && filter != Glyph.ALLIES)
                throw new Mistake(Problem.NOT_IN_YOU, Math.max(filterAt, from), filter);
            if (!Nature.works(filter, effects))
                throw new Mistake(Problem.FILTER_EFFECT, filterAt < 0 ? effectAt : filterAt, effects.getFirst(), filter);
        }
        if (!carried && legend == null && target == Glyph.SELF && shape == Glyph.TOUCH && !Nature.touchesCreatures(effects))
            throw new Mistake(Problem.NO_SELF, effectAt, effects.getFirst());

        // And then: a trigger hands over to the next spell.
        Glyph trigger = null;
        Spell payload = null;
        if (ahead(Kind.TRIGGER)) {
            int at = next;
            trigger = ring.get(next++);
            if (ahead(Kind.TRIGGER))
                throw new Mistake(Problem.TWO_TRIGGERS, next, trigger, peek());
            if (peek() == null)
                throw new Mistake(Problem.LOOSE_TRIGGER, at, trigger);
            if (depth >= MAX_CHAIN)
                throw new Mistake(Problem.CHAIN_TOO_LONG, at, trigger);
            payload = spell(depth + 1, true);
        } else if (!grouped || !ahead(Kind.EFFECT))
            stray(target);
        float price = 1;
        for (int i = from; i < (payload == null ? next : payload.from()); i++)
            price *= ring.get(i).price();
        if (legend != null)
            price = legend.cost / Glyph.BASE_PRICE;
        return new Shot(shape, target, filter, List.copyOf(shaping), List.copyOf(effects), List.copyOf(modifiers), trigger, payload, from, next, price);
    }

    /** After a whole spell only a target or a group can follow. Anything else is in the wrong place. */
    private void stray(Glyph target) {
        Glyph g = peek();
        if (g == null || g.kind == Kind.TARGET || g.kind == Kind.GROUP)
            return;
        throw switch (g.kind) {
            case RESERVE -> new Mistake(Problem.ASLEEP, next, g);
            case FILTER -> new Mistake(Problem.FILTER_LATE, next, g, target);
            case PROJECTILE -> new Mistake(ring.get(next - 1).kind == Kind.PROJECTILE ? Problem.TWO_SHOTS : Problem.SHOT_LATE, next, g);
            case EFFECT -> new Mistake(Problem.THREE_EFFECTS, next, g);
            default -> new Mistake(Problem.NOTHING, next, target);
        };
    }

    private void limit(List<Glyph> settings, Glyph g) {
        if (Collections.frequency(settings, g) > MAX_SAME)
            throw new Mistake(Problem.TOO_MANY, next, g);
    }

    private static boolean isForShots(Glyph g) {
        return g == Glyph.SPLIT || g == Glyph.BOUNCE || g == Glyph.HOMING || g == Glyph.RETURN;
    }

    /** Turns a target and its settings into a form. The settings that made it are taken out of the list, the others adjust it. */
    private static Glyph form(Glyph target, List<Glyph> settings, List<Integer> places) {
        if (settings.isEmpty())
            return Glyph.TOUCH;
        Glyph first = settings.getFirst();
        Glyph form = null;
        if (first != Glyph.AREA) {
            if (target == Glyph.TOUCH && first == Glyph.LONGER)
                form = Glyph.SIGHT;
            else if (target == Glyph.SELF && first == Glyph.LONGER)
                form = Glyph.AURA;
            else if (target == Glyph.SELF && first == Glyph.FASTER)
                form = Glyph.TRAIL;
            if (form == null)
                throw new Mistake(first == Glyph.STRONGER ? Problem.AFTER_EFFECT : Problem.AREA_FIRST, places.getFirst(), first, target);
            settings.removeFirst();
            return form;
        }
        for (int i = 1; i < settings.size(); i++) {
            Glyph g = settings.get(i);
            if (g == Glyph.AREA)
                continue;
            form = switch (g) {
                case LONGER -> target == Glyph.SELF ? Glyph.DOME : Glyph.RAIN;
                case FASTER -> target == Glyph.TOUCH ? Glyph.WALL : null;
                default -> target == Glyph.SELF ? null : Glyph.ZENITH;
            };
            if (form == null)
                throw new Mistake(Problem.NO_FORM, places.get(i), target, g);
            settings.remove(i);
            break;
        }
        settings.removeFirst();
        return form != null ? form : target == Glyph.SELF ? Glyph.BURST : Glyph.AREA;
    }

    private List<Glyph> shaping(Glyph shot) {
        List<Glyph> list = new ArrayList<>();
        while (ahead(Kind.MODIFIER)) {
            Glyph g = ring.get(next);
            if (g == Glyph.GENTLE || g == Glyph.CHAIN)
                throw new Mistake(Problem.AFTER_EFFECT, next, g);
            if (g == Glyph.HOMING && shot != Glyph.BOLT || shot == Glyph.ORBIT && (g == Glyph.BOUNCE || g == Glyph.RETURN))
                throw new Mistake(Problem.NOT_ON_SHOT, next, g, shot);
            list.add(g);
            limit(list, g);
            next++;
        }
        return list;
    }

    private List<Glyph> modifiers(List<Glyph> effects, Reaction fused, Glyph target) {
        List<Glyph> list = new ArrayList<>();
        while (ahead(Kind.MODIFIER) || ahead(Kind.FILTER)) {
            Glyph g = ring.get(next);
            if (g.kind == Kind.FILTER)
                throw new Mistake(Problem.FILTER_LATE, next, g, target);
            if (isForShots(g))
                throw new Mistake(Problem.AFTER_SHOT, next, g);
            if (g == Glyph.AREA || g == Glyph.FASTER)
                throw new Mistake(Problem.WIDEN_TARGET, next, g, target);
            if (!Nature.suits(g, effects, fused))
                throw new Mistake(Problem.USELESS, next, g, effects.getLast());
            list.add(g);
            limit(list, g);
            next++;
        }
        return list;
    }
}
