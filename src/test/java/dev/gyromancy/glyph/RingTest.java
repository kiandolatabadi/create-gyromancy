package dev.gyromancy.glyph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.gyromancy.glyph.Ring.Problem;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.glyph.Spell.Shot;
import dev.gyromancy.spell.Legend;
import dev.gyromancy.spell.Reaction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RingTest {
    private static List<Glyph> ring(String names) {
        return Arrays.stream(names.toUpperCase(Locale.ROOT).split("[ ,]+")).map(Glyph::valueOf).toList();
    }

    private static Reading read(String names) {
        return Ring.read(ring(names));
    }

    private static Shot shot(String names) {
        Reading r = read(names);
        assertEquals(Problem.NONE, r.problem(), names);
        assertEquals(1, r.turns().size(), names);
        return (Shot) r.turns().getFirst();
    }

    /** Every ring that the page of the mod tells players to copy. */
    @Test
    void ringsOfThePage() {
        for (String r : new String[] {
            "touch bolt flame",
            "self mend",
            "touch light",
            "touch break",
            "pair touch area break gather",
            "touch bolt break",
            "self area seek",
            "touch break gentle",
            "touch longer longer break",
            "touch items mend",
            "pair touch area longer water grow",
            "touch area area crops yield",
            "self area area gather",
            "pair self area items flame gather",
            "touch bolt pull",
            "self lift",
            "touch beam frost",
            "touch beam blink",
            "touch beam lift",
            "touch bolt impact pair self area flame push",
            "touch bolt split split homing",
            "touch beam mend",
            "touch bolt impact trio self slow expose storm",
            "touch area stronger storm",
            "self area longer shield",
            "self longer shield",
            "self orbit seek",
            "touch harm",
            "pair self area area flame push",
            "touch area area longer flame",
            "touch area area faster frost",
            "self area longer shield",
            "self orbit split shield",
            "touch beam area storm",
            "touch area area stronger storm",
            "pair touch flame grow",
            "pair touch flame push",
            "self area area longer crops grow",
            "touch bolt impact self grow",
            "touch bolt longer",
            "touch enemies harm"})
            assertEquals(Problem.NONE, read(r).problem(), r);
    }

    /** The four examples written in the plan. */
    @Test
    void examplesFromThePlan() {
        assertEquals(Glyph.SIGHT, shot("touch longer harm").shape());
        assertEquals(Glyph.BOLT, shot("touch bolt flame longer").shape());
        assertEquals(List.of(Glyph.LONGER), shot("touch bolt flame longer").modifiers());
        assertEquals(Glyph.IMPACT, shot("touch bolt flame impact self area push").trigger());
        assertEquals(2, read("touch flame self mend").turns().size());
    }

    @Test
    void formsComeFromTheirSettings() {
        String[][] forms = {{"touch", "TOUCH"}, {"touch longer longer", "SIGHT"}, {"touch area", "AREA"}, {"touch area area", "AREA"}, {"touch area longer", "RAIN"}, {"touch area faster", "WALL"},
                {"touch area stronger", "ZENITH"}, {"self", "TOUCH"}, {"self longer", "AURA"}, {"self area", "BURST"}, {"self area longer", "DOME"}, {"self faster", "TRAIL"},
                {"closest", "TOUCH"}, {"closest area longer", "RAIN"}, {"closest area stronger", "ZENITH"}};
        for (String[] f : forms)
            assertEquals(Glyph.valueOf(f[1]), shot(f[0] + " flame").shape(), f[0]);
    }

    @Test
    void everyMistakeSaysWhy() {
        String[][] wrong = {{"flame touch", "NO_TARGET", "0"}, {"touch", "NOTHING", "0"}, {"touch longer bolt flame", "SETTLE_SHOT", "1"}, {"self bolt flame", "SHOT_TARGET", "1"}, {"touch bolt grow", "NO_CHARM", "2"},
                {"touch flame grow", "NO_PAIR", "2"}, {"touch flame area", "WIDEN_TARGET", "2"}, {"touch flame flame bolt", "NO_PAIR", "2"}, {"touch flame bolt", "SHOT_LATE", "2"}, {"touch split flame", "AFTER_SHOT", "1"},
                {"touch gentle break", "AFTER_EFFECT", "1"}, {"touch flame impact", "LOOSE_TRIGGER", "2"}, {"touch flame impact timer self push", "TWO_TRIGGERS", "3"}, {"pair touch flame", "LOOSE_GROUP", "0"},
                {"touch crops foes harm", "TWO_FILTERS", "2"}, {"touch harm foes", "FILTER_LATE", "2"}, {"touch burst", "ASLEEP", "1"}, {"touch crops harm", "FILTER_EFFECT", "1"},
                {"touch bolt impact self bolt", "SHOT_TARGET", "4"}, {"touch area area area area flame", "TOO_MANY", "4"}};
        for (String[] w : wrong) {
            Reading r = read(w[0].replace("foes", "enemies"));
            assertEquals(w[1] + " " + w[2], r.problem() + " " + r.at(), w[0]);
        }
        assertEquals(Problem.EMPTY, Ring.read(List.of()).problem());
    }

    @Test
    void infusedSpellsAndLegends() {
        for (Reaction r : Reaction.values())
            assertEquals(r, shot((r.first == Glyph.ORBIT ? "self " : "touch ") + r.first + " " + r.second).reaction(), r.name());
        Set<Set<Glyph>> seen = new HashSet<>();
        for (Legend l : Legend.values()) {
            assertTrue(seen.add(new HashSet<>(l.glyphs)), l.name() + " has the words of another");
            assertEquals(l, shot("touch " + l.glyphs.get(2) + " " + l.glyphs.get(0) + " " + l.glyphs.get(1)).legend(), l.name());
            assertEquals(l.cost, Math.round(10 * shot("self " + l.glyphs.get(0) + " " + l.glyphs.get(1) + " " + l.glyphs.get(2)).price()), l.name());
        }
    }

    /** Pair and Trio: one target is enough for all of their effects. */
    @Test
    void groupsShareTheirTarget() {
        for (String s : List.of("trio self mend hasten shield", "pair self area items flame gather", "pair touch flame touch gather", "touch bolt impact trio self flame slow push", "pair touch area flame longer frost stronger", "pair touch bolt flame frost")) {
            Reading r = read(s);
            assertEquals(Problem.NONE, r.problem(), s);
            assertEquals(1, r.turns().size(), s);
        }
        Spell.Together both = (Spell.Together) read("pair self area items flame gather").turns().getFirst();
        assertTrue(((Shot) both.spells().get(0)).sharesAim((Shot) both.spells().get(1)));
        assertEquals("NO_LEGEND 1", read("touch flame grow push").problem() + " " + read("touch flame grow push").at());
        assertEquals("LEGEND_ALONE", read("touch area slam explode flame").problem().name());
        assertEquals("LEGEND_PLAIN", read("touch slam explode flame stronger").problem().name());
        assertEquals("LOOSE_GROUP", read("trio self flame push").problem().name());
    }

    /** Every ring that the page of the mod shows. */
    @Test
    void theSpellBookOnThePageWorks() {
        for (String s : List.of("touch bolt flame", "self mend", "touch light", "touch break",
                "touch bolt break", "self area seek", "touch break gentle", "touch longer longer break",
                "touch items mend", "touch area longer grow", "touch area area crops yield", "self area area gather",
                "touch bolt pull", "touch beam blink", "touch beam frost", "self orbit break",
                "touch beam lift", "touch bolt impact self area flame", "touch bolt split split homing", "touch beam mend",
                "touch bolt impact self implode", "touch area stronger storm", "self area longer shield", "self longer shield",
                "self orbit seek", "touch harm"))
            shot(s);
    }

    @Test
    void pricesMultiply() {
        assertEquals(10, 10 * shot("touch flame").price(), 0.01);
        assertEquals(12, 10 * shot("touch bolt flame").price(), 0.01);
        assertEquals(20, 10 * shot("touch harm").price(), 0.01);
        assertTrue(10 * shot("touch bolt split split impact self area area storm stronger").price() > 100);
    }

    @Test
    void randomRingsNeverBreakTheReader() {
        Random random = new Random(1);
        List<Glyph> all = Glyph.awake();
        int works = 0;
        for (int i = 0; i < 400_000; i++) {
            List<Glyph> ring = new ArrayList<>();
            ring.add(Glyph.TOUCH);
            for (int n = random.nextInt(1, 7); n > 0; n--)
                ring.add(all.get(random.nextInt(all.size())));
            Reading r = Ring.read(ring);
            if (r.works()) {
                works++;
                r.turns().forEach(t -> assertTrue(t.shots(1) <= Ring.MAX_SHOTS));
            } else
                assertTrue(r.at() >= 0 && r.at() < ring.size(), ring + " " + r);
        }
        assertTrue(works > 10_000, "works " + works);
    }

    @Test
    void everyGlyphHasItsOwnStroke() {
        assertEquals(92, Glyph.values().length);
        Set<Set<Integer>> seen = new HashSet<>();
        for (Glyph g : Glyph.values()) {
            Set<Integer> edges = new HashSet<>();
            int minQ = 9, minR = 9;
            for (int i = 0; i < g.path.length; i += 2) {
                minQ = Math.min(minQ, g.path[i]);
                minR = Math.min(minR, g.path[i + 1]);
                assertTrue(Math.abs(g.path[i]) <= 2 && Math.abs(g.path[i + 1]) <= 2 && Math.abs(g.path[i] + g.path[i + 1]) <= 2, g.name());
            }
            for (int i = 0; i + 3 < g.path.length; i += 2) {
                int dq = g.path[i + 2] - g.path[i], dr = g.path[i + 3] - g.path[i + 1];
                assertEquals(1, Math.max(Math.max(Math.abs(dq), Math.abs(dr)), Math.abs(dq + dr)), g.name());
                int a = (g.path[i] - minQ) * 8 + g.path[i + 1] - minR, b = (g.path[i + 2] - minQ) * 8 + g.path[i + 3] - minR;
                edges.add(Math.min(a, b) * 64 + Math.max(a, b));
            }
            assertEquals(g.path.length / 2 - 1, edges.size(), g.name() + " passes twice over a line");
            assertTrue(seen.add(edges), g.name() + " looks like another glyph");
        }
    }
}
