package dev.gyromancy.world;

import com.mojang.serialization.Codec;
import dev.gyromancy.net.GlowOptions.Look;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * The six currents, the fifteen blends that two of them make, and Unison, when all six run together.
 * Each current does three things that no other does: one to whoever stands in it, one to spells, one to the land.
 * A blend keeps what both of its currents do and adds a gift of its own. All of it is in Breath, Gifts and Land.
 */
public enum Current implements StringRepresentable {
    WIND(0x9BE870, 32, 800, Look.LEAF), TIDE(0x3FA2FF, 24, 1000, Look.DROP), DEEP(0xA070FF, 16, 1200, Look.SPARK),
    SKY(0xC8F2FF, 64, 2400, Look.MOTE), EMBER(0xFF7A3C, 48, 3600, Look.EMBER), VOID(0xFF5BD8, 32, 4800, Look.SMOKE),

    STORM(WIND, TIDE, Look.SPARK), ECHO(WIND, DEEP, Look.SPARK), ZEPHYR(WIND, SKY, Look.LEAF), SIROCCO(WIND, EMBER, Look.EMBER), MIRAGE(WIND, VOID, Look.SMOKE),
    VERDANT(TIDE, DEEP, Look.LEAF), AURORA(TIDE, SKY, Look.MOTE), STEAM(TIDE, EMBER, Look.SMOKE), ABYSS(TIDE, VOID, Look.DROP),
    PRISM(DEEP, SKY, Look.SPARK), FORGE(DEEP, EMBER, Look.EMBER), GRAVITY(DEEP, VOID, Look.SHARD),
    SUN(SKY, EMBER, Look.SPARK), STAR(SKY, VOID, Look.SPARK), RUIN(EMBER, VOID, Look.EMBER),
    UNISON(0xFFF4D8, 64, 13800, Look.SPARK);

    public static final Codec<Current> CODEC = StringRepresentable.fromEnum(Current::values);
    /** The currents that exist on their own. */
    public static final Current[] PURE = {WIND, TIDE, DEEP, SKY, EMBER, VOID};

    public final int color;
    /** Natural speed in RPM, and stress units at full strength. */
    public final int rpm, stress;
    public final Look look;
    @Nullable
    public final Current first, second;

    Current(int color, int rpm, int stress, Look look) {
        this.color = color;
        this.rpm = rpm;
        this.stress = stress;
        this.look = look;
        first = second = null;
    }

    Current(Current first, Current second, Look look) {
        color = dev.gyromancy.glyph.Glyph.mix(first.color, second.color, 0.5F);
        rpm = Math.max(first.rpm, second.rpm);
        stress = first.stress + second.stress;
        this.look = look;
        this.first = first;
        this.second = second;
    }

    @Nullable
    public static Current byName(String name) {
        for (Current c : values())
            if (c.getSerializedName().equals(name))
                return c;
        return null;
    }

    public boolean isPure() {
        return ordinal() < PURE.length;
    }

    /** One of the fifteen meetings of two currents. */
    public boolean isBlend() {
        return first != null;
    }

    /** What two currents become where they meet, or null. */
    @Nullable
    public static Current blend(Current a, Current b) {
        for (Current c : values())
            if (c.isBlend() && (c.first == a && c.second == b || c.first == b && c.second == a))
                return c;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("current.gyromancy." + getSerializedName()).withColor(color);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
