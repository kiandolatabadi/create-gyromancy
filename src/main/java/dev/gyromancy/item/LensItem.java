package dev.gyromancy.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** A small spyglass. Held in either hand it shows the wild currents. Looked through, it brings them closer and names the one in the middle. */
public class LensItem extends Item {
    private static final int LONG = 1200;

    public LensItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeld(LivingEntity e) {
        return e.getMainHandItem().getItem() instanceof LensItem || e.getOffhandItem().getItem() instanceof LensItem;
    }

    public static boolean isLookedThrough(LivingEntity e) {
        return e.isUsingItem() && e.getUseItem().getItem() instanceof LensItem;
    }

    /** The game treats it as a spyglass: the view comes closer and the frame closes in. */
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SPYGLASS_SCOPE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return LONG;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPYGLASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.playSound(SoundEvents.SPYGLASS_USE, 1, 1.3F);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        entity.playSound(SoundEvents.SPYGLASS_STOP_USING, 1, 1.3F);
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        entity.playSound(SoundEvents.SPYGLASS_STOP_USING, 1, 1.3F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.current_lens.how").withStyle(ChatFormatting.GRAY));
    }
}
