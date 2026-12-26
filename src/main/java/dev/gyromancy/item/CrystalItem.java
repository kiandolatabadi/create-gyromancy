package dev.gyromancy.item;

import dev.gyromancy.Gyromancy;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A crystal that has sung. It is a battery: wands near it drink from it, and it fills again on a singing stand above a line. */
public class CrystalItem extends Item {
    public final int capacity;

    public CrystalItem(int capacity, Properties properties) {
        super(properties);
        this.capacity = capacity;
    }

    public int charge(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.CHARGE.get(), capacity);
    }

    /** A full crystal carries no number, so full crystals stack. */
    public void setCharge(ItemStack stack, int charge) {
        if (charge >= capacity)
            stack.remove(Gyromancy.CHARGE.get());
        else
            stack.set(Gyromancy.CHARGE.get(), Math.max(0, charge));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) < capacity;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * charge(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xC79BFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.wand.charge", charge(stack), capacity).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.gyromancy.crystal.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
