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

    private static final Set<Reaction> ON_CREATURES_ONLY = EnumSet.of(Reaction.SINGULARITY, Reaction.SUNLANCE, Reaction.LIFESTEAL, Reaction.SECOND_WIND, Reaction.STASIS, Reaction.DISARM, Reaction.BRITTLE);
    private static final Set<Reaction> ON_BLOCKS_ONLY = EnumSet.of(Reaction.MOTHERLODE, Reaction.QUIET_BLAST);
    private static final Set<Reaction> WITH_ITEMS = EnumSet.of(Reaction.HOT_HARVEST, Reaction.CLEAN_MINING, Reaction.DOUBLED_ALCHEMY);
    private static final Set<Reaction> LASTING_PAIRS = EnumSet.of(Reaction.FIREWAVE, Reaction.FREEZING_GALE, Reaction.ICE_BRIDGE, Reaction.CHAIN_SHOCK, Reaction.SUNLANCE, Reaction.SECOND_WIND,
            Reaction.ROT_BLOOM, Reaction.STASIS, Reaction.DISARM, Reaction.POTION_MIST, Reaction.BRITTLE, Reaction.FORTRESS, Reaction.FIRE_BOLT, Reaction.ICE_SHARD, Reaction.FIRE_BEAM,
            Reaction.PORTAL, Reaction.UPDRAFT);
    private static final Set<Reaction> WHOLE_PAIRS = EnumSet.of(Reaction.DECOY, Reaction.HUNTERS_SIGHT, Reaction.ICE_BRIDGE, Reaction.SUPPLY_DROP, Reaction.STASIS, Reaction.HOT_HARVEST,
            Reaction.DOUBLED_ALCHEMY, Reaction.LIVING_RAIN, Reaction.BLINK_BOLT, Reaction.SHOOTING_STAR, Reaction.PORTAL, Reaction.WARD_ORBIT, Reaction.MAGNET, Reaction.FIREFLIES);

    /** Whether a filter leaves anything for these effects to work on. */
    static boolean works(Glyph filter, List<Glyph> effects, @Nullable Reaction fused) {
        if (effects.isEmpty())
            return true;
        boolean pair = fused != null && !fused.isCharm();
        return switch (filter) {
            case ENEMIES, ALLIES -> pair ? !ON_BLOCKS_ONLY.contains(fused) && fused != Reaction.HOT_HARVEST && fused != Reaction.DOUBLED_ALCHEMY : !NO_CREATURE.contains(effects.getFirst());
            case CROPS, ORES -> pair ? !ON_CREATURES_ONLY.contains(fused) && fused != Reaction.HOT_HARVEST : !NO_BLOCK.contains(effects.getFirst());
            default -> pair ? WITH_ITEMS.contains(fused) : ON_ITEMS.contains(effects.getFirst());
        };
    }

    static boolean touchesCreatures(List<Glyph> effects, @Nullable Reaction fused) {
        return fused != null ? !ON_BLOCKS_ONLY.contains(fused) : !NO_CREATURE.contains(effects.getFirst());
    }

    /** Whether a setting changes anything about these effects. */
    static boolean suits(Glyph setting, List<Glyph> effects, @Nullable Reaction fused) {
        Glyph e = effects.getFirst();
        return switch (setting) {
            case LONGER -> fused != null ? LASTING_PAIRS.contains(fused) : LASTING.contains(e);
            case STRONGER -> fused != null ? !WHOLE_PAIRS.contains(fused) : !WHOLE.contains(e);
            case GENTLE -> effects.stream().anyMatch(HARSH::contains);
            case CHAIN -> fused != null ? !fused.isCharm() && !ON_BLOCKS_ONLY.contains(fused) : !NO_CREATURE.contains(e);
            default -> false;
        };
    }

    private Nature() {}
}
