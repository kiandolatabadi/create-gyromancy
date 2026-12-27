package dev.gyromancy.spell;

import static dev.gyromancy.glyph.Glyph.*;

import dev.gyromancy.glyph.Glyph;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Three effects in a row, in any order, that only answer to whoever has done something worth a song. */
public enum Legend {
    SKYFALL(4000, 0xFF7A2A, "gyromancy:deeds/fall", SLAM, EXPLODE, FLAME),
    BLACK_HOLE(6000, 0x8A4BF0, "gyromancy:deeds/warden", IMPLODE, SILENCE, CONDENSE),
    DRAGON_CALL(5000, 0xB05CFF, "minecraft:end/kill_dragon", SUMMON, FLAME, LIFT),
    SONIC_FLIGHT(3000, 0xA8ECFF, "minecraft:end/elytra", LIFT, PUSH, HASTEN),
    LAST_WORD(5000, 0xE0305A, "gyromancy:deeds/wither", HARM, WITHER, STRIP),
    REWIND(4000, 0x9AD1C4, "minecraft:adventure/totem_of_undying", REVERT, SLOW, MEND),
    HELD_BREATH(5000, 0xB9C6D8, "gyromancy:deeds/keeper", SLOW, SILENCE, FROST),
    APOTHEOSIS(6000, 0xFFE28A, "minecraft:nether/all_effects", SHIELD, HASTEN, LIGHT),
    COLOSSUS(5000, 0xC09468, "minecraft:nether/netherite_armor", GROW, SLAM, SHIELD),
    THOUSAND_BLADES(5000, 0xFFF3B0, "minecraft:adventure/kill_all_mobs", HARM, LIGHT, SCATTER),
    TEMPEST(5000, 0x8FB2FF, "minecraft:adventure/very_very_frightening", STORM, WATER, LIFT),
    GENESIS(5000, 0x6FD94F, "minecraft:adventure/adventuring_time", GROW, WATER, GENERATE),
    GREAT_WHEEL(10000, 0xFFF4D8, "gyromancy:deeds/unison", LIGHT, STORM, HARM);

    /** What it costs, in charge. */
    public final int cost, color;
    /** The feat that earns it. */
    public final ResourceLocation feat;
    /** The first one is given with the feat. The two others have to be found. */
    public final List<Glyph> glyphs;

    Legend(int cost, int color, String feat, Glyph... glyphs) {
        this.cost = cost;
        this.color = color;
        this.feat = ResourceLocation.parse(feat);
        this.glyphs = List.of(glyphs);
    }

    @Nullable
    public static Legend of(Collection<Glyph> effects) {
        if (effects.size() != 3)
            return null;
        for (Legend l : values())
            if (effects.containsAll(l.glyphs))
                return l;
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its names in the list of what a player has discovered: the feat is done, and the words have been found. */
    public String earned() {
        return "feat." + id();
    }

    public String known() {
        return "legend." + id();
    }

    public String key() {
        return "legend.gyromancy." + id();
    }

    public MutableComponent title() {
        return Component.translatable(key());
    }
}
