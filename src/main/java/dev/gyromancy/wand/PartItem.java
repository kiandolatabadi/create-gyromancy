package dev.gyromancy.wand;

import dev.gyromancy.wand.WandParts.Gear;
import dev.gyromancy.wand.WandParts.Handle;
import dev.gyromancy.wand.WandParts.Jewel;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A handle, a jewel or a gear, before it is screwed onto a wand. */
public class PartItem extends Item {
    public final StringRepresentable part;

    public PartItem(StringRepresentable part, Properties properties) {
        super(properties);
        this.part = part;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        switch (part) {
            case Handle h -> lines.add(Component.translatable("item.gyromancy.handle.info", h.charge).withStyle(ChatFormatting.LIGHT_PURPLE));
            case Jewel j -> lines.add(Component.translatable("item.gyromancy.wand.slots", j.slots).withStyle(ChatFormatting.LIGHT_PURPLE));
            case Gear g -> lines.add(Component.translatable("gear.gyromancy." + g.getSerializedName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            default -> {}
        }
        lines.add(Component.translatable("item.gyromancy.part.how").withStyle(ChatFormatting.GRAY));
    }
}
