package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/** An infused spell: a projectile that takes one effect into itself and becomes something of its own. Six for each projectile. */
public enum Reaction {
    FIRE_BOLT(Glyph.BOLT, Glyph.FLAME), ICE_SHARD(Glyph.BOLT, Glyph.FROST), BLINK_BOLT(Glyph.BOLT, Glyph.BLINK),
    HOOKSHOT(Glyph.BOLT, Glyph.PULL), DRILL_BOLT(Glyph.BOLT, Glyph.BREAK), CANNONBALL(Glyph.BOLT, Glyph.SLAM),
    FIRE_BEAM(Glyph.BEAM, Glyph.FLAME), ARC_BEAM(Glyph.BEAM, Glyph.STORM), PORTAL(Glyph.BEAM, Glyph.BLINK),
    UPDRAFT(Glyph.BEAM, Glyph.LIFT), SIPHON(Glyph.BEAM, Glyph.MEND), ICE_BRIDGE(Glyph.BEAM, Glyph.FROST),
    WARD_ORBIT(Glyph.ORBIT, Glyph.SHIELD), MAGNET(Glyph.ORBIT, Glyph.GATHER), GUARDIANS(Glyph.ORBIT, Glyph.SEEK),
    SAW_RING(Glyph.ORBIT, Glyph.BREAK), FROST_STEP(Glyph.ORBIT, Glyph.FROST), LIVING_RING(Glyph.ORBIT, Glyph.GROW);

    /** The projectile, and what it has taken in. */
    public final Glyph first, second;

    Reaction(Glyph first, Glyph second) {
        this.first = first;
        this.second = second;
    }

    @Nullable
    public static Reaction of(Glyph a, Glyph b) {
        for (Reaction r : values())
            if (r.first == a && r.second == b)
                return r;
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its name in the list of what a player has discovered. */
    public String known() {
        return "spell." + id();
    }

    public String key() {
        return "reaction.gyromancy." + id();
    }

    public MutableComponent title() {
        return Component.translatable(key());
    }
}
