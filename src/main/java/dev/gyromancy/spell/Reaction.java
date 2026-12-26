package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import java.util.Locale;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Two glyphs in a row that fuse into something of their own: two effects, or a projectile and an effect. The order doesn't matter. */
public enum Reaction {
    FIREWAVE(Glyph.FLAME, Glyph.PUSH), FREEZING_GALE(Glyph.FROST, Glyph.PUSH), ICE_BRIDGE(Glyph.FROST, Glyph.GENERATE),
    HOT_HARVEST(Glyph.FLAME, Glyph.GATHER), MOTHERLODE(Glyph.CONDENSE, Glyph.BREAK), CLEAN_MINING(Glyph.GATHER, Glyph.BREAK),
    CHAIN_SHOCK(Glyph.STORM, Glyph.WATER), SINGULARITY(Glyph.STORM, Glyph.IMPLODE), METEOR(Glyph.SLAM, Glyph.EXPLODE),
    QUIET_BLAST(Glyph.SILENCE, Glyph.EXPLODE), SUNLANCE(Glyph.LIGHT, Glyph.HARM), LIFESTEAL(Glyph.MEND, Glyph.HARM),
    SECOND_WIND(Glyph.HASTEN, Glyph.MEND), PHASE_STEP(Glyph.SHIELD, Glyph.BLINK), DECOY(Glyph.VEIL, Glyph.BLINK),
    GUIDED_FLIGHT(Glyph.SEEK, Glyph.LIFT), FORTRESS(Glyph.SHIELD, Glyph.GENERATE), ROT_BLOOM(Glyph.WITHER, Glyph.GROW),
    STEAM_BURST(Glyph.WATER, Glyph.FLAME), STASIS(Glyph.SLOW, Glyph.SILENCE), DISARM(Glyph.STRIP, Glyph.HARM),
    HUNTERS_SIGHT(Glyph.SHADE, Glyph.SEEK), DOUBLED_ALCHEMY(Glyph.YIELD, Glyph.TRANSFORM), LIVING_RAIN(Glyph.WATER, Glyph.GROW),
    GRAPPLE(Glyph.PULL, Glyph.LIFT), SUPPLY_DROP(Glyph.SCATTER, Glyph.SUMMON), POTION_MIST(Glyph.APPLY, Glyph.WATER),
    BRITTLE(Glyph.PARCH, Glyph.EXPOSE), UNDO(Glyph.REVERT, Glyph.BREAK),

    FIRE_BOLT(Glyph.BOLT, Glyph.FLAME), ICE_SHARD(Glyph.BOLT, Glyph.FROST), BLINK_BOLT(Glyph.BOLT, Glyph.BLINK), SHOOTING_STAR(Glyph.BOLT, Glyph.LIGHT),
    FIRE_BEAM(Glyph.BEAM, Glyph.FLAME), ARC_BEAM(Glyph.BEAM, Glyph.STORM), PORTAL(Glyph.BEAM, Glyph.BLINK), UPDRAFT(Glyph.BEAM, Glyph.LIFT),
    WARD_ORBIT(Glyph.ORBIT, Glyph.SHIELD), MAGNET(Glyph.ORBIT, Glyph.GATHER), FIREFLIES(Glyph.ORBIT, Glyph.LIGHT), GUARDIANS(Glyph.ORBIT, Glyph.SEEK);

    public final Glyph first, second;

    Reaction(Glyph first, Glyph second) {
        this.first = first;
        this.second = second;
    }

    /** True for a projectile that has taken an effect into itself. */
    public boolean isCharm() {
        return first.kind == Glyph.Kind.PROJECTILE;
    }

    @Nullable
    public static Reaction of(Glyph a, Glyph b) {
        for (Reaction r : values())
            if (r.first == a && r.second == b || r.first == b && r.second == a)
                return r;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("reaction.gyromancy." + name().toLowerCase(Locale.ROOT));
    }
}
