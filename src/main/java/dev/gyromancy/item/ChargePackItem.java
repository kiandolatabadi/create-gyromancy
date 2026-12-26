package dev.gyromancy.item;

import dev.gyromancy.Stuff;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;

/** A tank for the back. One bucket of liquid amethyst is a thousand charge. */
public class ChargePackItem extends Item implements Equipable {
    public static final int ROOM = 8000;

    public ChargePackItem(Properties properties) {
        super(properties);
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(Stuff.FLUID.get(), SimpleFluidContent.EMPTY).getAmount();
    }

    static void setCharge(ItemStack stack, int amount) {
        stack.set(Stuff.FLUID.get(), SimpleFluidContent.copyOf(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Stuff.LIQUID_AMETHYST.get(), amount)));
    }

    /** What pipes, spouts and tanks see. */
    public static class Tank extends FluidHandlerItemStack {
        public Tank(ItemStack container) {
            super(Stuff.FLUID, container, ROOM);
        }

        @Override
        public boolean canFillFluidType(FluidStack fluid) {
            return fluid.is(Stuff.LIQUID_AMETHYST.get());
        }
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * charge(stack) / ROOM);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xC79BFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.wand.charge", charge(stack), ROOM).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.gyromancy.charge_pack.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
