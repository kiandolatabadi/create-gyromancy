package dev.gyromancy.glyph;

import com.mojang.serialization.Codec;
import dev.gyromancy.Gyromancy;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Every glyph of the mod.
 * The stroke is a path on a hexagonal grid: pairs of digits are axial coordinates shifted by two.
 * The last value is the advancement that teaches the glyph.
 */
public enum Glyph implements StringRepresentable {
    // What a spell does.
    FLAME(Kind.EFFECT, 0xFF7A1F, "203031322314131221", "minecraft:story/lava_bucket"),
    MEND(Kind.EFFECT, 0xFF8FB8, "122232231413122131", "minecraft:husbandry/breed_an_animal"),
    GROW(Kind.EFFECT, 0x6FD94F, "203040413223141322", "minecraft:husbandry/plant_seed"),
    PUSH(Kind.EFFECT, 0xD8EFA0, "203040312213040312", "create:encased_fan"),
    LIFT(Kind.EFFECT, 0xA8ECFF, "122223241413121120", "create:windmill"),
    EXPLODE(Kind.EFFECT, 0xFF4E2A, "122232231312213031", "gyromancy:deeds/creepers"),
    GENERATE(Kind.EFFECT, 0xD9A860, "213132332414040313", "create:mechanical_crafter"),
    TRANSFORM(Kind.EFFECT, 0xE46BE8, "203031322313122122", "create:fan_processing"),
    YIELD(Kind.EFFECT, 0xFFC93C, "203031322314040313", "create:crushing_wheel"),
    SCATTER(Kind.EFFECT, 0xF2E07A, "122232231303122130", "create:chute"),
    APPLY(Kind.EFFECT, 0x4FE0B0, "213141322313031222", "minecraft:nether/brew_potion"),
    HASTEN(Kind.EFFECT, 0xFFE14D, "112131413223141322", "create:shifting_gears"),
    SHIELD(Kind.EFFECT, 0x5FB8FF, "304041322313121120", "minecraft:story/deflect_arrow"),
    LIGHT(Kind.EFFECT, 0xFFF3B0, "122232231413122130", "minecraft:adventure/sleep_in_bed"),
    SEEK(Kind.EFFECT, 0x43E8D8, "213132231404031222", "minecraft:story/follow_ender_eye"),
    WATER(Kind.EFFECT, 0x3F8CFF, "213132231413121120", "create:water_supply"),
    STORM(Kind.EFFECT, 0xA8B8FF, "2030403122130312", "minecraft:adventure/lightning_rod_with_villager_no_fire"),
    BLINK(Kind.EFFECT, 0xC04DFF, "122232231312112021", "minecraft:story/enter_the_nether"),
    FROST(Kind.EFFECT, 0x8FE3FF, "403021121314233231", "minecraft:story/form_obsidian"),
    HARM(Kind.EFFECT, 0xE0305A, "322212131423323121", "minecraft:adventure/kill_a_mob"),
    WITHER(Kind.EFFECT, 0x7A6488, "403020111213142322", "gyromancy:deeds/withered"),
    PULL(Kind.EFFECT, 0x9C8CFF, "403020212223243332", "minecraft:husbandry/fishy_business"),
    SLAM(Kind.EFFECT, 0xC09468, "322213041423324140", "create:mechanical_press"),
    IMPLODE(Kind.EFFECT, 0x8A4BF0, "322212132332313021", "create:hose_pulley"),
    BREAK(Kind.EFFECT, 0xC2BAAE, "312112030414243323", "minecraft:story/mine_stone"),
    REVERT(Kind.EFFECT, 0x9AD1C4, "403021121323323122", "minecraft:story/cure_zombie_villager"),
    CONDENSE(Kind.EFFECT, 0xE0954A, "403021121314243323", "create:compacting"),
    GATHER(Kind.EFFECT, 0x57D7A0, "231303041424232221", "create:funnel"),
    STRIP(Kind.EFFECT, 0xE8B98C, "312111121323333222", "create:saw_processing"),
    SLOW(Kind.EFFECT, 0x8CA6BE, "413121111213142322", "minecraft:adventure/honey_block_slide"),
    EXPOSE(Kind.EFFECT, 0xFF9A6B, "302011121323324140", "minecraft:adventure/whos_the_pillager_now"),
    SHADE(Kind.EFFECT, 0x6A5CB0, "322212131423323130", "create:haunted_bell"),
    VEIL(Kind.EFFECT, 0xC7B6E9, "302011121323323121", "create:cardboard_armor"),
    PARCH(Kind.EFFECT, 0xE6C36A, "312112131423324140", "create:drain"),
    SILENCE(Kind.EFFECT, 0x7F8BC8, "3121111213142423", "minecraft:adventure/avoid_vibration"),
    SUMMON(Kind.EFFECT, 0x9EF0D0, "231303041423323122", "minecraft:adventure/summon_iron_golem"),

    TOUCH(Kind.TARGET, "1323221213", "minecraft:story/root"),
    BOLT(Kind.PROJECTILE, "13232221120313", "minecraft:adventure/shoot_arrow"),
    BEAM(Kind.PROJECTILE, "0212222131223242", "minecraft:adventure/bullseye"),
    BURST(Kind.RESERVE, "223231302111121322", "create:mechanical_pump_0"),
    AREA(Kind.MODIFIER, "13233231211213", "create:andesite_casing"),
    AURA(Kind.RESERVE, "14243332312112030414", "minecraft:nether/create_beacon"),
    WALL(Kind.RESERVE, "132332312111020313", "minecraft:story/obtain_armor"),
    TRAIL(Kind.RESERVE, "021221313242", "create:contraption_actors"),
    RAIN(Kind.RESERVE, "22323121121322", "minecraft:adventure/throw_trident"),
    ORBIT(Kind.PROJECTILE, "2232312112132322", "create:clockwork_bearing"),
    DOME(Kind.RESERVE, "223231211222", "create:diving_suit"),
    ZENITH(Kind.RESERVE, "22323130211203132322", "minecraft:end/levitate"),

    SELF(Kind.TARGET, "03131221221323", "minecraft:story/upgrade_tools"),
    SIGHT(Kind.RESERVE, "122231322213", "minecraft:story/root"),
    ATTACKER(Kind.RESERVE, "03132333323130", "minecraft:story/deflect_arrow"),
    CLOSEST(Kind.TARGET, "02122130313242", "minecraft:adventure/kill_a_mob"),
    WEAKEST(Kind.RESERVE, "0414242322211203", "gyromancy:deeds/half_heart"),
    ENEMIES(Kind.FILTER, "14242322212011", "minecraft:adventure/voluntary_exile"),
    ALLIES(Kind.FILTER, "0313122131322333", "minecraft:adventure/trade"),
    PETS(Kind.RESERVE, "2333323121120313", "minecraft:husbandry/tame_an_animal"),
    BEASTS(Kind.RESERVE, "1323221221223231", "gyromancy:deeds/tamer"),
    CROPS(Kind.FILTER, "13233231302011", "minecraft:husbandry/plant_seed"),
    ORES(Kind.FILTER, "14242332222112", "minecraft:story/smelt_iron"),
    VEIN(Kind.RESERVE, "122221312232", "minecraft:story/shiny_gear"),
    ITEMS(Kind.FILTER, "031323323130", "create:funnel"),
    MACHINES(Kind.RESERVE, "12223141322213", "create:wrench_goggles"),
    CONTAINERS(Kind.RESERVE, "1121304041322213", "create:packager"),
    MARKED(Kind.RESERVE, "0414233231", "minecraft:nether/use_lodestone"),

    WIDER(Kind.RESERVE, "23333222121121", "create:andesite_casing"),
    STRONGER(Kind.MODIFIER, "0313232221203040", "create:millstone"),
    LONGER(Kind.MODIFIER, "0212223242", "create:belt"),
    FASTER(Kind.MODIFIER, "03131222323141", "create:water_wheel"),
    GENTLE(Kind.MODIFIER, "0414232212112030", "minecraft:husbandry/safely_harvest_honey"),
    CHAIN(Kind.MODIFIER, "0414231322122131", "minecraft:adventure/two_birds_one_arrow"),
    SPLIT(Kind.MODIFIER, "021213222333", "create:arm_many_targets"),
    DELAYED(Kind.RESERVE, "1323322212021121", "create:cuckoo_clock"),
    BOUNCE(Kind.MODIFIER, "02122122233242", "create:ejector_maxed"),
    PIERCE(Kind.RESERVE, "30403122130414", "minecraft:adventure/sniper_duel"),
    LINGER(Kind.RESERVE, "2030312221121323", "minecraft:end/dragon_breath"),
    RETURN(Kind.MODIFIER, "20303122131424", "create:extendo_grip"),
    REFLECT(Kind.RESERVE, "11213122132333", "minecraft:nether/return_to_sender"),
    HOMING(Kind.MODIFIER, "112122131424", "minecraft:nether/ride_strider_in_overworld_lava"),
    ECHO(Kind.RESERVE, "1121121322231424", "create:steam_whistle"),

    IMPACT(Kind.TRIGGER, "0313222131222333", "minecraft:adventure/ol_betsy"),
    TIMER(Kind.TRIGGER, "1323322221302011", "create:linked_controller"),
    FADE(Kind.TRIGGER, "0414242332424140", "minecraft:nether/get_wither_skull"),
    PAIR(Kind.GROUP, "02122122313242", "create:fist_bump"),
    TRIO(Kind.GROUP, "0212031322322333", "create:potato_cannon_collide"),
    TURN(Kind.RESERVE, "0414232213122131", "create:copper_casing"),

    IF(Kind.RESERVE, "03131221313241", "create:brass_casing"),
    ELSE(Kind.RESERVE, "03131222313241", "create:brass_casing"),
    REPEAT(Kind.RESERVE, "2333322213030212", "create:deployer"),
    WAIT(Kind.RESERVE, "04141322213020", "create:rose_quartz"),
    SENSE(Kind.RESERVE, "0313223223223130", "create:display_link"),
    COUNT(Kind.RESERVE, "0212212213142333", "create:stressometer"),
    REMEMBER(Kind.RESERVE, "1424233231212011", "create:precision_mechanism");

    public enum Kind {
        EFFECT(0xFFB347), TARGET(0xE9DAFF), FILTER(0x8FE8DC), PROJECTILE(0xFFD9F0), MODIFIER(0xF4C27A), TRIGGER(0xFF9DB0), GROUP(0xFFB3E6),
        /** Glyphs that nobody can learn for now. Some of them still name the forms that a target takes, such as Rain. */
        RESERVE(0x9A94A6);

        public final int color;

        Kind(int color) {
            this.color = color;
        }
    }

    public static final float BASE_PRICE = 10;
    private static final Glyph[] VALUES = values();
    private static final List<Glyph> AWAKE = java.util.Arrays.stream(VALUES).filter(g -> !g.sleeps()).toList();
    public static final Codec<Glyph> CODEC = StringRepresentable.fromEnum(() -> VALUES);
    public static final StreamCodec<ByteBuf, Glyph> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(Glyph::ordinal, VALUES, ByIdMap.OutOfBoundsStrategy.ZERO), Glyph::ordinal);
    public static final StreamCodec<ByteBuf, List<Glyph>> LIST_STREAM_CODEC = STREAM_CODEC.apply(ByteBufCodecs.list(64));

    public final Kind kind;
    public final int color;
    public final ResourceLocation advancement;
    /** Points of the stroke, as x, y pairs centred on the glyph and scaled to fit in a circle of radius 1. */
    public final float[] stroke;
    /** The same points on the grid, as (q, r) pairs from -2 to 2. */
    public final int[] path;

    Glyph(Kind kind, String stroke, String advancement) {
        this(kind, kind.color, stroke, advancement);
    }

    Glyph(Kind kind, int color, String stroke, String advancement) {
        this.kind = kind;
        this.color = color;
        this.advancement = ResourceLocation.parse(advancement);
        this.path = stroke.chars().map(c -> c - '2').toArray();
        this.stroke = centred(path);
    }

    private static float[] centred(int[] path) {
        float[] points = new float[path.length];
        float minX = 9, maxX = -9, minY = 9, maxY = -9;
        for (int i = 0; i < path.length; i += 2) {
            points[i] = gridX(path[i], path[i + 1]);
            points[i + 1] = gridY(path[i + 1]);
            minX = Math.min(minX, points[i]);
            maxX = Math.max(maxX, points[i]);
            minY = Math.min(minY, points[i + 1]);
            maxY = Math.max(maxY, points[i + 1]);
        }
        float size = Math.max(1.9F, Math.max(maxX - minX, maxY - minY)) / 2;
        for (int i = 0; i < points.length; i += 2) {
            points[i] = (points[i] - (minX + maxX) / 2) / size;
            points[i + 1] = (points[i + 1] - (minY + maxY) / 2) / size;
        }
        return points;
    }

    public static float gridX(int q, int r) {
        return q + r / 2F;
    }

    public static float gridY(int r) {
        return r * 0.8660254F;
    }

    /** Every glyph that can be learned and written. */
    public static List<Glyph> awake() {
        return AWAKE;
    }

    public boolean sleeps() {
        return kind == Kind.RESERVE;
    }

    /** What this glyph multiplies the price of its spell by. Every spell starts at {@link #BASE_PRICE}. */
    public float price() {
        return switch (this) {
            case CLOSEST, FASTER, BOLT, BOUNCE, HOMING, RETURN, IMPACT, TIMER, FADE -> 1.2F;
            case BEAM, PAIR -> 1.3F;
            case LONGER -> 1.4F;
            case AREA, STRONGER, CHAIN, ORBIT, TRIO -> 1.5F;
            case SPLIT -> 1.7F;
            case GENTLE -> 0.7F;
            case HARM, EXPLODE, STORM, IMPLODE, BLINK, SUMMON -> 2;
            case FROST, MEND, HASTEN, SHIELD, SEEK, VEIL, SHADE, SILENCE, EXPOSE, WITHER, TRANSFORM, REVERT, YIELD, GENERATE, SLAM -> 1.5F;
            default -> 1;
        };
    }

    public boolean isEffect() {
        return kind == Kind.EFFECT;
    }

    /** Colour of the glyph mixed with white, for cores and highlights. */
    public int lightColor() {
        return mix(color, 0xFFFFFF, 0.55F);
    }

    public static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    public MutableComponent title() {
        return Component.translatable("glyph.gyromancy." + getSerializedName());
    }

    public MutableComponent description() {
        return Component.translatable("glyph.gyromancy." + getSerializedName() + ".desc");
    }

    public MutableComponent riddle() {
        return Component.translatable("glyph.gyromancy." + getSerializedName() + ".riddle");
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
