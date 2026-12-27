package dev.gyromancy.glyph;

import static dev.gyromancy.glyph.Glyph.*;

import dev.gyromancy.spell.Reaction;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * What each effect can work on and which settings mean something for it.
 * A ring with a glyph that would do nothing is not a spell, so this is where a ring learns why.
 */
public final class Nature {
    private static final Set<Glyph> NO_CREATURE = EnumSet.of(GENERATE);
    private static final Set<Glyph> NO_BLOCK = EnumSet.of(HARM, CONDENSE, GATHER, SLOW, EXPOSE, SILENCE, SUMMON);
    private static final Set<Glyph> ON_ITEMS = EnumSet.of(FLAME, MEND, PUSH, LIFT, TRANSFORM, SCATTER, WATER, WITHER, PULL, SLAM, BREAK, CONDENSE, GATHER, SUMMON);
    /** Effects that take time, so Longer can stretch them. */
    private static final Set<Glyph> LASTING = EnumSet.of(FLAME, LIFT, HASTEN, SHIELD, LIGHT, SEEK, WATER, FROST, WITHER, CONDENSE, SLOW, EXPOSE, SHADE, VEIL, PARCH, SILENCE, SUMMON);
    /** Effects that are all or nothing, so Stronger has nothing to add. */
    private static final Set<Glyph> WHOLE = EnumSet.of(LIGHT, SEEK, SHADE, SILENCE, CONDENSE, STRIP, REVERT, APPLY, VEIL, TRANSFORM, GENERATE, YIELD);
    private static final Set<Glyph> HARSH = EnumSet.of(FLAME, EXPLODE, STORM, PUSH, SCATTER, FROST, HARM, WITHER, PULL, SLAM, IMPLODE, EXPOSE, PARCH, BREAK, WATER);

    /** Infused spells that last, so Longer behind the effect means something, and those that Stronger can't improve. */
    private static final Set<Reaction> LASTING_ONES = EnumSet.of(Reaction.FIRE_BOLT, Reaction.ICE_SHARD, Reaction.FIRE_BEAM, Reaction.PORTAL, Reaction.UPDRAFT, Reaction.ICE_BRIDGE);
    private static final Set<Reaction> WHOLE_ONES = EnumSet.of(Reaction.BLINK_BOLT, Reaction.PORTAL, Reaction.ICE_BRIDGE, Reaction.WARD_ORBIT, Reaction.MAGNET, Reaction.FROST_STEP, Reaction.LIVING_RING);

    /** Whether a filter leaves anything for these effects to work on. */
    static boolean works(Glyph filter, List<Glyph> effects) {
        if (effects.isEmpty())
            return true;
        return switch (filter) {
            case ENEMIES, ALLIES -> !NO_CREATURE.contains(effects.getFirst());
            case CROPS, ORES -> !NO_BLOCK.contains(effects.getFirst());
            default -> ON_ITEMS.contains(effects.getFirst());
        };
    }

    static boolean touchesCreatures(List<Glyph> effects) {
        return !NO_CREATURE.contains(effects.getFirst());
    }

    /** Whether a setting changes anything about this effect. */
    static boolean suits(Glyph setting, List<Glyph> effects, @Nullable Reaction fused) {
        Glyph e = effects.getFirst();
        return switch (setting) {
            case LONGER -> fused != null ? LASTING_ONES.contains(fused) : LASTING.contains(e);
            case STRONGER -> fused != null ? !WHOLE_ONES.contains(fused) : !WHOLE.contains(e);
            case GENTLE -> HARSH.contains(e);
            case CHAIN -> fused == null && !NO_CREATURE.contains(e);
            default -> false;
        };
    }

    private Nature() {}
}
