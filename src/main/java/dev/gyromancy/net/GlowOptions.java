package dev.gyromancy.net;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gyromancy.Gyromancy;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A glowing particle in any colour. The look decides the sprite and the way it moves. */
public record GlowOptions(Look look, int color, float size, int life) implements ParticleOptions {

    public enum Look { MOTE, SPARK, EMBER, FLAKE, LEAF, DROP, SHARD, SMOKE }

    public static final class Type extends ParticleType<GlowOptions> {
        private final MapCodec<GlowOptions> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, GlowOptions> streamCodec;

        public Type(Look look) {
            super(false);
            codec = RecordCodecBuilder.mapCodec(i -> i.group(
                    Codec.INT.fieldOf("color").forGetter(GlowOptions::color),
                    Codec.FLOAT.fieldOf("size").forGetter(GlowOptions::size),
                    Codec.INT.fieldOf("life").forGetter(GlowOptions::life)
            ).apply(i, (c, s, l) -> new GlowOptions(look, c, s, l)));
            streamCodec = StreamCodec.composite(ByteBufCodecs.INT, GlowOptions::color, ByteBufCodecs.FLOAT, GlowOptions::size,
                    ByteBufCodecs.VAR_INT, GlowOptions::life, (c, s, l) -> new GlowOptions(look, c, s, l));
        }

        @Override
        public MapCodec<GlowOptions> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GlowOptions> streamCodec() {
            return streamCodec;
        }
    }

    public static GlowOptions mote(int color, float size, int life) {
        return new GlowOptions(Look.MOTE, color, size, life);
    }

    @Override
    public ParticleType<?> getType() {
        return Gyromancy.PARTICLES_BY_LOOK.get(look).get();
    }
}
