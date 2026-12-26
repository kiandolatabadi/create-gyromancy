package dev.gyromancy.wand;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.item.PlateItem;
import dev.gyromancy.item.SpiritCrystalItem;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Everything besides wands that can stand on a singing stand and carry glyphs. */
public final class Writing {
    /** Things the stand holds, to write on them. */
    public static boolean takes(ItemStack stack) {
        return slots(stack) > 0;
    }

    public static int slots(ItemStack stack) {
        if (stack.getItem() instanceof PlateItem plate)
            return plate.grade.slots;
        if (stack.getItem() instanceof SpiritCrystalItem)
            return SpiritCrystalItem.SLOTS;
        return single(stack) ? 1 : 0;
    }

    private static boolean single(ItemStack stack) {
        return stack.is(Gyromancy.BLANK_RUNE.get()) || stack.is(Gyromancy.RUNE.get()) || stack.is(Stuff.RUNE_STAMP.get());
    }

    public static List<Glyph> ring(ItemStack stack, boolean sunwise) {
        if (single(stack))
            return stack.has(Gyromancy.GLYPH.get()) ? List.of(stack.get(Gyromancy.GLYPH.get())) : List.of();
        return stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY).get(sunwise);
    }

    /** Returns the written item. A whole stack of blank runes becomes a stack of the same rune. */
    public static ItemStack write(ItemStack stack, boolean sunwise, List<Glyph> ring) {
        ItemStack out = stack.copy();
        if (stack.is(Stuff.RUNE_STAMP.get())) {
            if (ring.isEmpty())
                out.remove(Gyromancy.GLYPH.get());
            else
                out.set(Gyromancy.GLYPH.get(), ring.getFirst());
            return out;
        }
        if (single(stack))
            return ring.isEmpty() ? new ItemStack(Gyromancy.BLANK_RUNE.get(), stack.getCount()) : RuneItem.of(ring.getFirst()).copyWithCount(stack.getCount());
        out.set(Gyromancy.RINGS.get(), stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY).with(sunwise, ring));
        return out;
    }

    private Writing() {}
}
