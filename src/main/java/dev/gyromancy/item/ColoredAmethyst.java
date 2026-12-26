package dev.gyromancy.item;

import dev.gyromancy.world.Current;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A shard that grew along a line and kept its color. */
public class ColoredAmethyst extends Item {
    public final Current kind;

    public ColoredAmethyst(Current kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.colored_amethyst.how", kind.title()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.gyromancy.colored_amethyst.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
