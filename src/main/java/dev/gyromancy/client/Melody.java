package dev.gyromancy.client;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.Payloads;
import dev.gyromancy.net.Payloads.FxKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Every glyph has a note, so every spell has a little tune of its own. The notes come from one scale, so that any spell sounds right.
 * Targets are plucked low, effects ring like bells, and triggers are struck.
 */
public final class Melody {
    private static final int STEP = 2, MOST = 14;
    /** A pentatonic scale, in semitones. */
    private static final int[] SCALE = {-12, -9, -7, -5, -2, 0, 3, 5, 7, 10, 12};

    private record Note(Vec3 at, SoundEvent sound, float pitch, int due) {}

    private static final List<Note> NOTES = new ArrayList<>();
    private static int time;

    static void hear(Payloads.Fx fx) {
        if (fx.kind() == FxKind.CAST)
            play(fx.glyphs(), fx.a());
    }

    public static void play(List<Glyph> glyphs, Vec3 at) {
        if (Settings.melody() <= 0)
            return;
        for (int i = 0; i < Math.min(MOST, glyphs.size()); i++)
            NOTES.add(new Note(at, voice(glyphs.get(i)), pitch(glyphs.get(i)), time + i * STEP));
    }

    static float pitch(Glyph g) {
        return (float) Math.pow(2, SCALE[Math.floorMod(g.ordinal() * 7 + 3, SCALE.length)] / 12.0);
    }

    private static SoundEvent voice(Glyph g) {
        return switch (g.kind) {
            case TARGET, FILTER -> SoundEvents.NOTE_BLOCK_HARP.value();
            case PROJECTILE -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case MODIFIER -> SoundEvents.NOTE_BLOCK_HARP.value();
            case TRIGGER, GROUP -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            default -> SoundEvents.NOTE_BLOCK_BELL.value();
        };
    }

    static void onTick(ClientTickEvent.Post event) {
        time++;
        NOTES.removeIf(n -> {
            if (n.due > time)
                return false;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null)
                mc.getSoundManager().play(new SimpleSoundInstance(n.sound, SoundSource.PLAYERS, 0.45F * Settings.melody(), n.pitch, mc.level.random, n.at.x, n.at.y, n.at.z));
            return true;
        });
    }

    private Melody() {}
}
