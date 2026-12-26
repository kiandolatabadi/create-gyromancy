package dev.gyromancy.wand;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.item.Charge;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Flows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A wand made of three parts. Casting is started by the circle drawn on the client, see CastHandler. */
public class WandItem extends Item {
    private static final int REFILL_EVERY_TICKS = 10;

    public WandItem(Properties properties) {
        super(properties);
    }

    public static ItemStack assemble(WandParts parts) {
        ItemStack stack = new ItemStack(Gyromancy.WAND.get());
        stack.set(Gyromancy.PARTS.get(), parts);
        return stack;
    }

    public static WandParts parts(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.PARTS.get(), WandParts.FIRST);
    }

    public static Rings rings(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.RINGS.get(), Rings.EMPTY);
    }

    public static int maxCharge(ItemStack stack) {
        return parts(stack).handle().charge;
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(Gyromancy.CHARGE.get(), maxCharge(stack));
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.set(Gyromancy.CHARGE.get(), Mth.clamp(charge, 0, maxCharge(stack)));
    }

    /** Which spell of the ring comes next. Both rings are kept in one number. */
    public static int next(ItemStack stack, boolean sunwise) {
        int both = stack.getOrDefault(Gyromancy.NEXT.get(), 0);
        return sunwise ? both & 0xFF : both >> 8 & 0xFF;
    }

    public static void setNext(ItemStack stack, boolean sunwise, int next) {
        int both = stack.getOrDefault(Gyromancy.NEXT.get(), 0);
        both = sunwise ? both & 0xFF00 | next : both & 0xFF | next << 8;
        if (both == 0)
            stack.remove(Gyromancy.NEXT.get());
        else
            stack.set(Gyromancy.NEXT.get(), both);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // Consumed without a swing: holding the button is what lets the player draw a circle.
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server))
            return;
        if (!selected && slot != 40 && stack.has(Gyromancy.NEXT.get()))
            stack.remove(Gyromancy.NEXT.get()); // switching wands goes back to the first spell
        int max = maxCharge(stack);
        if (level.getGameTime() % REFILL_EVERY_TICKS == 0 && charge(stack) < max) {
            float flow = Flows.drink(server, entity.blockPosition());
            int twice = drinks(stack), more = Math.round(twice * flow * Math.max(2, max / 120F));
            // Away from any line, the wand drinks from what the player carries, and only then recovers a little by itself.
            if (more == 0 && entity instanceof Player player)
                more = Charge.draw(player, Math.min(max - charge(stack), twice * Math.max(5, max / 40)));
            if (more == 0 && level.getGameTime() % (REFILL_EVERY_TICKS * 4) == 0)
                more = twice;
            if (more > 0)
                setCharge(stack, charge(stack) + more);
        }
    }

    /** A jewel tuned to the Deep fills the wand twice as fast. */
    protected static int drinks(ItemStack stack) {
        return stack.get(Stuff.TINT.get()) == Current.DEEP ? 2 : 1;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem()) || !parts(oldStack).equals(parts(newStack));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) < maxCharge(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * charge(stack) / maxCharge(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xC79BFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        WandParts parts = parts(stack);
        lines.add(Component.translatable("item.gyromancy.wand.charge", charge(stack), parts.handle().charge)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.gyromancy.wand.slots", parts.jewel().slots).withStyle(ChatFormatting.GRAY));
        if (stack.has(Stuff.TINT.get()))
            lines.add(Component.translatable(drinks(stack) > 1 ? "item.gyromancy.wand.tint_deep" : "item.gyromancy.wand.tint", stack.get(Stuff.TINT.get()).title()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gear.gyromancy." + parts.gear().getSerializedName()).withStyle(ChatFormatting.GRAY));
        for (boolean sunwise : new boolean[] {true, false}) {
            List<Glyph> ring = rings(stack).get(sunwise);
            if (ring.isEmpty())
                continue;
            MutableComponent line = Component.literal(sunwise ? "↻ " : "↺ ").withColor(sunwise ? 0xFFB347 : 0x7FB8FF);
            for (int i = 0; i < ring.size(); i++) {
                Glyph g = ring.get(i);
                line.append(g.title().withColor(g.lightColor()));
                if (i < ring.size() - 1)
                    line.append(Component.literal(" · ").withColor(0x777788));
            }
            lines.add(line);
        }
        if (rings(stack).equals(Rings.EMPTY))
            lines.add(Component.translatable("item.gyromancy.wand.empty").withStyle(ChatFormatting.DARK_GRAY));
    }
}
