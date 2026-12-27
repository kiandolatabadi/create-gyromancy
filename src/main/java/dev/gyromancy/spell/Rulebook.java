package dev.gyromancy.spell;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What whoever runs the world decides, in config/gyromancy-common.toml. */
public final class Rulebook {
    /** Who learns what one player discovers. */
    public enum Share { ALONE, TEAM, EVERYONE }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.EnumValue<Share> SHARE = BUILDER
            .comment("Who shares discoveries: glyphs, spells, currents, feats, pages of the journal and advancements.",
                    "ALONE: everyone discovers for themselves. TEAM: the party of FTB Teams, or the scoreboard team. EVERYONE: the whole server.")
            .translation("gyromancy.configuration.share").defineEnum("share_discoveries", Share.ALONE);
    private static final ModConfigSpec.BooleanValue SHARE_ADVANCEMENTS = BUILDER
            .comment("When discoveries are shared, share every advancement of the game too. Otherwise only what the mod needs is shared.")
            .translation("gyromancy.configuration.share_advancements").define("share_advancements", true);
    private static final ModConfigSpec.BooleanValue BREAK = BUILDER
            .comment("Whether Legends change the land: craters, black holes, forests. Ward stones always protect what is around them.")
            .translation("gyromancy.configuration.legends_break").define("legends_change_blocks", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    public static Share share() {
        return SPEC.isLoaded() ? SHARE.get() : Share.ALONE;
    }

    public static boolean shareAdvancements() {
        return SPEC.isLoaded() && SHARE_ADVANCEMENTS.get();
    }

    public static boolean legendsBreak() {
        return !SPEC.isLoaded() || BREAK.get();
    }

    private Rulebook() {}
}
