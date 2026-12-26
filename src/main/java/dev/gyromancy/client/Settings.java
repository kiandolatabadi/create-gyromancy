package dev.gyromancy.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player can set for themselves, in the list of mods or in the grimoire. */
public final class Settings {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.IntValue MELODY = BUILDER.comment("How loud the melody of each spell is, in percent. 0 turns it off.")
            .translation("gyromancy.configuration.melody").defineInRange("melody", 70, 0, 100);
    private static final ModConfigSpec SPEC = BUILDER.build();

    static void register(ModContainer mod) {
        mod.registerConfig(ModConfig.Type.CLIENT, SPEC);
        mod.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    /** From 0 to 1. */
    public static float melody() {
        return SPEC.isLoaded() ? MELODY.get() / 100F : 0.7F;
    }

    /** 70, 35, off, and back. */
    public static void nextMelody() {
        MELODY.set(MELODY.get() > 50 ? 35 : MELODY.get() > 0 ? 0 : 70);
        MELODY.save();
    }

    private Settings() {}
}
