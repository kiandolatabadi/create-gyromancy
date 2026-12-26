package dev.gyromancy.wand;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A stone plate that carries one glyph, for spell wheels. */
public class RuneItem extends Item {
    public RuneItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Glyph glyph) {
        ItemStack stack = new ItemStack(Gyromancy.RUNE.get());
        stack.set(Gyromancy.GLYPH.get(), glyph);
        return stack;
    }

    public static Glyph glyph(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.GLYPH.get(), Glyph.TURN);
    }

    @Override
    public Component getName(ItemStack stack) {
        Glyph glyph = glyph(stack);
        return Component.translatable("item.gyromancy.rune.of", glyph.title()).withColor(glyph.lightColor());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(glyph(stack).description().withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.gyromancy.rune.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
