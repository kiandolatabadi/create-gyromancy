package dev.gyromancy.glyph;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gyromancy.Gyromancy;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/** The glyphs a player has unlocked, and the ones they have drawn at least once. */
public record Knowledge(List<Glyph> unlocked, List<Glyph> inked) {
    public static final Knowledge NONE = new Knowledge(List.of(), List.of());

    public static final Codec<Knowledge> CODEC = RecordCodecBuilder.create(i -> i.group(
            Glyph.CODEC.listOf().fieldOf("unlocked").forGetter(Knowledge::unlocked),
            Glyph.CODEC.listOf().fieldOf("inked").forGetter(Knowledge::inked)
    ).apply(i, Knowledge::new));

    private static final StreamCodec<io.netty.buffer.ByteBuf, List<Glyph>> ALL =
            Glyph.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list(128));
    public static final StreamCodec<RegistryFriendlyByteBuf, Knowledge> STREAM_CODEC =
            StreamCodec.composite(ALL.cast(), Knowledge::unlocked, ALL.cast(), Knowledge::inked, Knowledge::new);

    public static Knowledge of(Player player) {
        return player.getData(Gyromancy.KNOWLEDGE);
    }

    /** Creative players know everything, so designs can be tried freely. */
    public static boolean unlocked(Player player, Glyph glyph) {
        return player.isCreative() || of(player).unlocked.contains(glyph);
    }

    public static boolean inked(Player player, Glyph glyph) {
        return player.isCreative() || of(player).inked.contains(glyph);
    }

    public Knowledge unlock(Glyph glyph) {
        return new Knowledge(plus(unlocked, glyph), inked);
    }

    public Knowledge ink(Glyph glyph) {
        return new Knowledge(unlocked, plus(inked, glyph));
    }

    private static List<Glyph> plus(List<Glyph> list, Glyph glyph) {
        Set<Glyph> set = new TreeSet<>(list);
        set.add(glyph);
        return List.copyOf(set);
    }
}
