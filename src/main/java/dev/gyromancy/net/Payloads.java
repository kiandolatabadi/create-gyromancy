package dev.gyromancy.net;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Everything the client and the server say to each other. The server always decides. */
public final class Payloads {
    private static final StreamCodec<io.netty.buffer.ByteBuf, Vec3> VEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);

    /** The player finished a circle. @param round how close to a perfect circle it was, from 0 to 1 */
    public record Circle(boolean sunwise, float round) implements CustomPacketPayload {
        public static final Type<Circle> TYPE = new Type<>(Gyromancy.id("circle"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Circle> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, Circle::sunwise, ByteBufCodecs.FLOAT, Circle::round, Circle::new);

        @Override
        public Type<Circle> type() {
            return TYPE;
        }
    }

    /** The player drew a glyph for the first time. */
    public record Ink(Glyph glyph) implements CustomPacketPayload {
        public static final Type<Ink> TYPE = new Type<>(Gyromancy.id("ink"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ink> CODEC =
                StreamCodec.composite(Glyph.STREAM_CODEC.cast(), Ink::glyph, Ink::new);

        @Override
        public Type<Ink> type() {
            return TYPE;
        }
    }

    /** The player wrote a glyph on something held by a singing stand. A glyph of -1 erases. */
    public record Write(BlockPos pos, int slot, int glyph, boolean traced) implements CustomPacketPayload {
        public static final Type<Write> TYPE = new Type<>(Gyromancy.id("write"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Write> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Write::pos, ByteBufCodecs.VAR_INT, Write::slot, ByteBufCodecs.VAR_INT, Write::glyph,
                ByteBufCodecs.BOOL, Write::traced, Write::new);

        @Override
        public Type<Write> type() {
            return TYPE;
        }
    }

    /** New glyphs were unlocked. */
    public record Learned(List<Glyph> glyphs) implements CustomPacketPayload {
        public static final Type<Learned> TYPE = new Type<>(Gyromancy.id("learned"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Learned> CODEC =
                StreamCodec.composite(Glyph.STREAM_CODEC.apply(ByteBufCodecs.list(128)).cast(), Learned::glyphs, Learned::new);

        @Override
        public Type<Learned> type() {
            return TYPE;
        }
    }

    /** New chapters or pages of the journal can be read. */
    public record Opened(List<String> names) implements CustomPacketPayload {
        public static final Type<Opened> TYPE = new Type<>(Gyromancy.id("opened"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Opened> CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(256)).cast(), Opened::names, Opened::new);

        @Override
        public Type<Opened> type() {
            return TYPE;
        }
    }

    public enum FxKind { CAST, FAIL, BEAM, BURST, AREA, ARC, IMPACT, PILLAR, BLINK, WARNING, BLADE }

    /**
     * Something to draw.
     * @param a      where it starts or its centre
     * @param b      where it ends, or the direction it faces
     * @param glyphs glyphs shown on the magic circle
     */
    public record Fx(FxKind kind, Vec3 a, Vec3 b, float size, int color, int second, int ticks, boolean sunwise, List<Glyph> glyphs)
            implements CustomPacketPayload {
        public static final Type<Fx> TYPE = new Type<>(Gyromancy.id("fx"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((buf, fx) -> {
            buf.writeEnum(fx.kind);
            VEC.encode(buf, fx.a);
            VEC.encode(buf, fx.b);
            buf.writeFloat(fx.size);
            buf.writeInt(fx.color);
            buf.writeInt(fx.second);
            buf.writeVarInt(fx.ticks);
            buf.writeBoolean(fx.sunwise);
            Glyph.LIST_STREAM_CODEC.encode(buf, fx.glyphs);
        }, buf -> new Fx(buf.readEnum(FxKind.class), VEC.decode(buf), VEC.decode(buf), buf.readFloat(), buf.readInt(), buf.readInt(),
                buf.readVarInt(), buf.readBoolean(), Glyph.LIST_STREAM_CODEC.decode(buf)));

        @Override
        public Type<Fx> type() {
            return TYPE;
        }
    }

    /** Blocks to outline through walls, for Seek. */
    public record Reveal(List<BlockPos> blocks, List<Integer> colors, int ticks) implements CustomPacketPayload {
        public static final Type<Reveal> TYPE = new Type<>(Gyromancy.id("reveal"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reveal> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(512)).cast(), Reveal::blocks,
                ByteBufCodecs.INT.apply(ByteBufCodecs.list(512)).cast(), Reveal::colors,
                ByteBufCodecs.VAR_INT, Reveal::ticks, Reveal::new);

        @Override
        public Type<Reveal> type() {
            return TYPE;
        }
    }

    /** Which currents the player feels now, one bit for each. */
    public record Felt(int bits) implements CustomPacketPayload {
        public static final Type<Felt> TYPE = new Type<>(Gyromancy.id("felt"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Felt> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Felt::bits, Felt::new);

        @Override
        public Type<Felt> type() {
            return TYPE;
        }
    }

    /** The player turned the carousel in their hand. */
    public record Spin(boolean forward) implements CustomPacketPayload {
        public static final Type<Spin> TYPE = new Type<>(Gyromancy.id("spin"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Spin> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Spin::forward, Spin::new);

        @Override
        public Type<Spin> type() {
            return TYPE;
        }
    }

    /** Whoever rides a dragon holds the button that makes it breathe. */
    public record Breathe() implements CustomPacketPayload {
        public static final Type<Breathe> TYPE = new Type<>(Gyromancy.id("breathe"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Breathe> CODEC = StreamCodec.unit(new Breathe());

        @Override
        public Type<Breathe> type() {
            return TYPE;
        }
    }

    /** One piece of line. @param braid the bits of a Braid. @param held true for lines that pylons carry, which anyone can see */
    public record Piece(int braid, float rpm, float stress, boolean held, int start, List<Vec3> points) {
        static final StreamCodec<RegistryFriendlyByteBuf, Piece> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Piece::braid, ByteBufCodecs.FLOAT, Piece::rpm,
                ByteBufCodecs.FLOAT, Piece::stress, ByteBufCodecs.BOOL, Piece::held, ByteBufCodecs.VAR_INT, Piece::start, VEC.apply(ByteBufCodecs.list(512)).cast(), Piece::points, Piece::new);
    }

    public record Lines(List<Piece> pieces) implements CustomPacketPayload {
        public static final Type<Lines> TYPE = new Type<>(Gyromancy.id("lines"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Lines> CODEC = StreamCodec.composite(Piece.CODEC.apply(ByteBufCodecs.list(256)), Lines::pieces, Lines::new);

        @Override
        public Type<Lines> type() {
            return TYPE;
        }
    }

    private Payloads() {}
}
