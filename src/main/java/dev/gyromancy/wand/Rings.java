package dev.gyromancy.wand;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** The two rings of a wand, one per direction, each in reading order. */
public record Rings(List<Glyph> sunwise, List<Glyph> widdershins) {
    public static final Rings EMPTY = new Rings(List.of(), List.of());

    public static final Codec<Rings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Glyph.CODEC.listOf().fieldOf("sunwise").forGetter(Rings::sunwise),
            Glyph.CODEC.listOf().fieldOf("widdershins").forGetter(Rings::widdershins)
    ).apply(i, Rings::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Rings> STREAM_CODEC = StreamCodec.composite(
            Glyph.LIST_STREAM_CODEC.cast(), Rings::sunwise, Glyph.LIST_STREAM_CODEC.cast(), Rings::widdershins, Rings::new);

    public List<Glyph> get(boolean sunwise) {
        return sunwise ? this.sunwise : widdershins;
    }

    public Rings with(boolean sunwise, List<Glyph> ring) {
        return sunwise ? new Rings(List.copyOf(ring), widdershins) : new Rings(this.sunwise, List.copyOf(ring));
    }
}
