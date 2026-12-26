package dev.gyromancy.wand;

import dev.gyromancy.Gyromancy;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Where glyphs are drawn and rings are written. */
public class GrimoireItem extends Item {
    /** Opens the screen. Set by the client only, so the server never loads screen classes. */
    public static Runnable open = () -> {};

    public GrimoireItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            open.run();
            player.playSound(Gyromancy.PAGE_SOUND.get(), 0.8F, 1);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.grimoire.how").withStyle(ChatFormatting.GRAY));
    }
}
