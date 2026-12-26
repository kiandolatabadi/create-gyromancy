package dev.gyromancy.item;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.wand.Rings;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A spell sealed in a crystal. In a spirit lantern it wakes up and works by itself. */
public class SpiritCrystalItem extends Item {
    public static final int SLOTS = 8;

    public SpiritCrystalItem(Properties properties) {
        super(properties);
    }

    public static Rings rings(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY);
    }

    /** A spirit has one spell. The sunwise ring speaks first. */
    public static boolean way(ItemStack stack) {
        return !rings(stack).sunwise().isEmpty();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !rings(stack).equals(Rings.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        List<Glyph> ring = rings(stack).get(way(stack));
        if (!ring.isEmpty()) {
            MutableComponent line = Component.literal(way(stack) ? "↻ " : "↺ ");
            for (int i = 0; i < ring.size(); i++)
                line.append(i == 0 ? "" : " · ").append(ring.get(i).title().withColor(ring.get(i).lightColor()));
            lines.add(line);
        }
        lines.add(Component.translatable("item.gyromancy.spirit_crystal.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
