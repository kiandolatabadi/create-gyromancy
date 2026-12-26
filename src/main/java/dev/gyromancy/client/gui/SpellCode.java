package dev.gyromancy.client.gui;

import dev.gyromancy.glyph.Glyph;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Spells as plain text, to share them: "Gyromancy: Touch · Bolt · Flame". Reads the English names, and those of the language of the game. */
public final class SpellCode {
    private static final int MOST = 12;

    static String name(Glyph g) {
        return switch (g) {
            case ENEMIES -> "Foes";
            case ALLIES -> "Friends";
            default -> g.name().charAt(0) + g.name().substring(1).toLowerCase(Locale.ROOT);
        };
    }

    public static String write(List<Glyph> glyphs) {
        return "Gyromancy: " + glyphs.stream().map(SpellCode::name).collect(Collectors.joining(" · "));
    }

    /** The glyphs of a text, or nothing when one of its words is no glyph. */
    public static List<Glyph> read(String text) {
        String body = text.strip().replaceFirst("(?i)^.*gyromancy\\s*:", "");
        List<Glyph> found = new ArrayList<>();
        for (String word : body.split("[·,;>+|/\\n]+|\\s-+\\s")) {
            if (word.isBlank())
                continue;
            Glyph g = find(word.strip());
            if (g != null) {
                found.add(g);
                continue;
            }
            // Words may also be separated by spaces only.
            for (String w : word.strip().split("\\s+")) {
                Glyph h = find(w);
                if (h == null)
                    return List.of();
                found.add(h);
            }
        }
        return found.size() > MOST ? List.of() : found;
    }

    private static Glyph find(String word) {
        for (Glyph g : Glyph.awake())
            if (word.equalsIgnoreCase(name(g)) || word.equalsIgnoreCase(g.name()) || word.equalsIgnoreCase(g.title().getString()))
                return g;
        return null;
    }

    private SpellCode() {}
}
