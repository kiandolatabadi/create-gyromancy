package dev.gyromancy.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.wand.Rings;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * A plate for armor and tools. Its ring is written on a singing stand, like a wand, but a trigger takes the place of the shape.
 * It is fixed on any piece of gear at a smithing table.
 */
public class PlateItem extends Item {
    public enum Grade implements StringRepresentable {
        ETCHED(3, 1, 0), INLAID(4, 1, 600), GEARED(6, 1, 1500), STURDY_CAST(8, 2, 4000), HEARTGLASS(10, 2, 10000);

        public final int slots, triggers, charge;

        Grade(int slots, int triggers, int charge) {
            this.slots = slots;
            this.triggers = triggers;
            this.charge = charge;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What makes the gear cast by itself. Self is then whoever wears it, and Touch is whatever set it off. */
    public enum When implements StringRepresentable {
        HIT(20), FALL(30), SNEAK(20), HURT(200), KILL(10), BREAK(4), ALWAYS(160);

        /** Ticks of rest between two casts. */
        public final int rest;

        When(int rest) {
            this.rest = rest;
        }

        public MutableComponent title() {
            return Component.translatable("gyromancy.when." + getSerializedName()).withColor(0xFF6A9A);
        }

        When next() {
            return values()[(ordinal() + 1) % values().length];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** One trigger per ring. Simple plates use the same one for both. */
    public record Trigger(When sunwise, When widdershins) {
        public static final Trigger FIRST = new Trigger(When.HIT, When.HIT);
        private static final Codec<When> WHEN = StringRepresentable.fromEnum(When::values);
        public static final Codec<Trigger> CODEC = RecordCodecBuilder.create(i -> i.group(WHEN.fieldOf("sunwise").forGetter(Trigger::sunwise),
                WHEN.fieldOf("widdershins").forGetter(Trigger::widdershins)).apply(i, Trigger::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Trigger> STREAM_CODEC = StreamCodec.composite(NeoForgeStreamCodecs.enumCodec(When.class), Trigger::sunwise,
                NeoForgeStreamCodecs.enumCodec(When.class), Trigger::widdershins, Trigger::new);

        public When get(boolean way) {
            return way ? sunwise : widdershins;
        }
    }

    /** A plate that sits on a piece of gear. */
    public record Fixed(Grade grade, Rings rings, Trigger trigger, int charge) {
        public static final Codec<Fixed> CODEC = RecordCodecBuilder.create(i -> i.group(StringRepresentable.fromEnum(Grade::values).fieldOf("grade").forGetter(Fixed::grade),
                Rings.CODEC.fieldOf("rings").forGetter(Fixed::rings), Trigger.CODEC.fieldOf("trigger").forGetter(Fixed::trigger),
                Codec.INT.fieldOf("charge").forGetter(Fixed::charge)).apply(i, Fixed::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fixed> STREAM_CODEC = StreamCodec.composite(NeoForgeStreamCodecs.enumCodec(Grade.class), Fixed::grade,
                Rings.STREAM_CODEC, Fixed::rings, Trigger.STREAM_CODEC, Fixed::trigger, ByteBufCodecs.VAR_INT, Fixed::charge, Fixed::new);

        public Fixed charged(int amount) {
            return new Fixed(grade, rings, trigger, Math.clamp(amount, 0, grade.charge));
        }

        public void describe(List<Component> lines) {
            lines.add(Component.translatable("gyromancy.plate." + grade.getSerializedName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (grade.charge > 0)
                lines.add(Component.literal(" ").append(Component.translatable("item.gyromancy.wand.charge", charge, grade.charge)).withStyle(ChatFormatting.DARK_PURPLE));
            PlateItem.rings(lines, rings, trigger);
        }
    }

    static void rings(List<Component> lines, Rings rings, Trigger trigger) {
        for (boolean way : new boolean[] {true, false}) {
            List<Glyph> ring = rings.get(way);
            if (ring.isEmpty())
                continue;
            MutableComponent line = Component.literal(way ? " ↻ " : " ↺ ").withColor(way ? 0xFFB347 : 0x7FB8FF).append(trigger.get(way).title()).append(" : ");
            for (int i = 0; i < ring.size(); i++)
                line.append(i == 0 ? "" : " · ").append(ring.get(i).title().withColor(ring.get(i).lightColor()));
            lines.add(line);
        }
    }

    public final Grade grade;

    public PlateItem(Grade grade, Properties properties) {
        super(properties);
        this.grade = grade;
    }

    public static Trigger trigger(ItemStack stack) {
        return stack.getOrDefault(Stuff.TRIGGER.get(), Trigger.FIRST);
    }

    public Fixed fixed(ItemStack stack) {
        return new Fixed(grade, stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY), trigger(stack), grade.charge);
    }

    /** Using the plate changes when it casts. Plates with two triggers change the second one while sneaking. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Trigger t = trigger(stack);
            boolean second = grade.triggers > 1 && player.isShiftKeyDown();
            When now = t.get(!second).next();
            stack.set(Stuff.TRIGGER.get(), grade.triggers == 1 ? new Trigger(now, now) : second ? new Trigger(t.sunwise, now) : new Trigger(now, t.widdershins));
            player.displayClientMessage(Component.translatable("gyromancy.plate.casts", now.title()), true);
            level.playSound(null, player.blockPosition(), Gyromancy.DOT_SOUND.get(), player.getSoundSource(), 0.7F, 0.8F + now.ordinal() * 0.12F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.wand.slots", grade.slots).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gyromancy.plate.casts", trigger(stack).sunwise.title()).withStyle(ChatFormatting.GRAY));
        rings(lines, stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY), trigger(stack));
        lines.add(Component.translatable("item.gyromancy.plate.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
