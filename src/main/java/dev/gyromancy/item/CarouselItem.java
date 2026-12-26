package dev.gyromancy.item;

import com.mojang.serialization.MapCodec;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.world.Flows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * Several wands in one slot, like the chambers of a revolver. The carousel is always the wand on top:
 * turning it swaps what it remembers with the next one.
 */
public class CarouselItem extends WandItem {
    private final int room;

    public CarouselItem(int room, Properties properties) {
        super(properties);
        this.room = room;
    }

    public static List<ItemStack> waiting(ItemStack carousel) {
        return carousel.getOrDefault(Stuff.STORED.get(), List.of());
    }

    private static void setWaiting(ItemStack carousel, List<ItemStack> wands) {
        carousel.set(Stuff.STORED.get(), List.copyOf(wands));
    }

    private static List<DataComponentType<?>> remembered() {
        return List.of(Gyromancy.PARTS.get(), Gyromancy.RINGS.get(), Gyromancy.CHARGE.get(), Gyromancy.NEXT.get(), Stuff.TINT.get());
    }

    private static void copy(ItemStack from, ItemStack to) {
        remembered().forEach(type -> copy(type, from, to));
    }

    private static <T> void copy(DataComponentType<T> type, ItemStack from, ItemStack to) {
        T value = from.get(type);
        if (value == null)
            to.remove(type);
        else
            to.set(type, value);
    }

    private static ItemStack top(ItemStack carousel) {
        ItemStack wand = WandItem.assemble(WandItem.parts(carousel));
        copy(carousel, wand);
        wand.set(Gyromancy.PARTS.get(), WandItem.parts(carousel));
        return wand;
    }

    public static void turn(ItemStack carousel, boolean forward) {
        List<ItemStack> wands = new ArrayList<>(waiting(carousel));
        if (wands.isEmpty())
            return;
        ItemStack before = top(carousel), next;
        if (forward) {
            wands.add(before);
            next = wands.removeFirst();
        } else {
            wands.addFirst(before);
            next = wands.removeLast();
        }
        copy(next, carousel);
        setWaiting(carousel, wands);
    }

    /** Right click with a wand to load it, with nothing to take out the one on top. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack carousel, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY)
            return false;
        List<ItemStack> wands = new ArrayList<>(waiting(carousel));
        if (other.is(Gyromancy.WAND.get()) && wands.size() < room - 1) {
            wands.add(other.split(1));
            setWaiting(carousel, wands);
        } else if (other.isEmpty() && !wands.isEmpty()) {
            access.set(top(carousel));
            copy(wands.removeFirst(), carousel);
            setWaiting(carousel, wands);
        } else
            return false;
        player.playSound(net.minecraft.sounds.SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.7F, 1.3F);
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!(level instanceof ServerLevel server) || level.getGameTime() % 40 != 0 || waiting(stack).stream().allMatch(w -> charge(w) >= maxCharge(w)))
            return;
        float flow = Flows.drink(server, entity.blockPosition());
        if (flow <= 0)
            return;
        List<ItemStack> wands = waiting(stack).stream().map(ItemStack::copy).toList();
        wands.forEach(w -> setCharge(w, charge(w) + Math.round(drinks(w) * flow * Math.max(4, maxCharge(w) / 40F))));
        setWaiting(stack, wands);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.carousel.holds", waiting(stack).size() + 1, room).withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, lines, flag);
        for (ItemStack wand : waiting(stack)) {
            WandParts p = parts(wand);
            lines.add(Component.literal("· ").append(Component.translatable("item.gyromancy." + p.jewel().getSerializedName() + "_jewel")).append(" ")
                    .append(Component.translatable("item.gyromancy.wand.charge", charge(wand), maxCharge(wand))).withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable("item.gyromancy.carousel.how").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A shapeless recipe where the wand or carousel that goes in stays inside. */
    public static class Recipe extends ShapelessRecipe {
        Recipe(ShapelessRecipe r) {
            super(r.getGroup(), r.category(), r.getResultItem(null), r.getIngredients());
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack out = super.assemble(input, registries);
            for (ItemStack s : input.items())
                if (s.getItem() instanceof WandItem) {
                    copy(s, out);
                    out.set(Gyromancy.PARTS.get(), WandItem.parts(s));
                    setWaiting(out, waiting(s));
                }
            return out;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return Stuff.CAROUSEL_RECIPE.get();
        }

        public static class Serializer implements RecipeSerializer<Recipe> {
            @Override
            public MapCodec<Recipe> codec() {
                return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(Recipe::new, r -> r);
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Recipe> streamCodec() {
                return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(Recipe::new, r -> r);
            }
        }
    }
}
