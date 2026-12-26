package dev.gyromancy.item;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Held by a Deployer, it stamps its glyph on blank runes, again and again. Its glyph is written on a singing stand. */
public class RuneStampItem extends Item {
    public RuneStampItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Glyph g = stack.get(Gyromancy.GLYPH.get());
        if (g != null)
            lines.add(g.title().withColor(g.lightColor()));
        lines.add(Component.translatable(g == null ? "item.gyromancy.rune_stamp.blank" : "item.gyromancy.rune_stamp.how").withStyle(ChatFormatting.GRAY));
    }
}
