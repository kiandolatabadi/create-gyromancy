package dev.gyromancy.wand;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** The three parts of a wand. Each one decides one thing. */
public record WandParts(Handle handle, Jewel jewel, Gear gear) {

    /** How much charge the wand carries. */
    public enum Handle implements StringRepresentable {
        ANDESITE(300), COPPER(800), BRASS(2500), PRECISION(6000), STURDY(15000), HEARTGLASS(50000);

        public final int charge;

        Handle(int charge) {
            this.charge = charge;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How many glyphs fit on each ring. */
    public enum Jewel implements StringRepresentable {
        AMETHYST(3), RESONANT(4), RADIANT(6), GEARED(8), SOVEREIGN(10), HEARTGLASS(12);

        public final int slots;

        Jewel(int slots) {
            this.slots = slots;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How the wand casts. */
    public enum Gear implements StringRepresentable {
        PLAIN, STEADY, TWIN, TURNING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final WandParts FIRST = new WandParts(Handle.ANDESITE, Jewel.AMETHYST, Gear.PLAIN);

    public static final Codec<WandParts> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Handle::values).fieldOf("handle").forGetter(WandParts::handle),
            StringRepresentable.fromEnum(Jewel::values).fieldOf("jewel").forGetter(WandParts::jewel),
            StringRepresentable.fromEnum(Gear::values).fieldOf("gear").forGetter(WandParts::gear)
    ).apply(i, WandParts::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WandParts> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Handle.class), WandParts::handle,
            NeoForgeStreamCodecs.enumCodec(Jewel.class), WandParts::jewel,
            NeoForgeStreamCodecs.enumCodec(Gear.class), WandParts::gear,
            WandParts::new);
}
