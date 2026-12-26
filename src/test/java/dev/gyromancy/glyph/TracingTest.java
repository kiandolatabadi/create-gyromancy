package dev.gyromancy.glyph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TracingTest {
    /** Draws a glyph with small movements, from either end. */
    private static Tracing draw(Glyph g, boolean backwards) {
        Tracing t = new Tracing();
        int n = g.path.length / 2;
        for (int k = 0; k < n; k++) {
            int i = backwards ? n - 1 - k : k, before = backwards ? i + 1 : i - 1;
            float x = Glyph.gridX(g.path[i * 2], g.path[i * 2 + 1]), y = Glyph.gridY(g.path[i * 2 + 1]);
            if (k == 0) {
                assertTrue(t.start(x + 0.1F, y - 0.1F));
                continue;
            }
            float px = Glyph.gridX(g.path[before * 2], g.path[before * 2 + 1]), py = Glyph.gridY(g.path[before * 2 + 1]);
            for (float s = 0.1F; s <= 1; s += 0.1F)
                t.move(px + (x - px) * s, py + (y - py) * s);
        }
        return t;
    }

    @Test
    void everyGlyphIsRecognisedFromBothEnds() {
        for (Glyph g : Glyph.awake()) {
            assertEquals(g, draw(g, false).match(x -> true), g.name());
            assertEquals(g, draw(g, true).match(x -> true), g.name() + " backwards");
        }
    }

    @Test
    void guessesNarrowDown() {
        Tracing t = new Tracing();
        t.start(Glyph.gridX(Glyph.FLAME.path[0], Glyph.FLAME.path[1]), Glyph.gridY(Glyph.FLAME.path[1]));
        assertTrue(t.guesses(g -> true).stream().anyMatch(g -> g.glyph() == Glyph.FLAME));
        assertNull(t.match(g -> true));
        assertTrue(draw(Glyph.FLAME, false).match(g -> g != Glyph.FLAME) == null);
    }
}
