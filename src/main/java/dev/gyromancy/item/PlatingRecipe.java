package dev.gyromancy.item;

import com.mojang.serialization.MapCodec;
import dev.gyromancy.Stuff;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/** Fixes a plate on any armor or tool at a smithing table. The gear keeps everything it had. */
public class PlatingRecipe implements SmithingRecipe {
    /** There is only one, and the network code insists on meeting the same one again. */
    private static final PlatingRecipe ONLY = new PlatingRecipe();

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.getItem() instanceof PlateItem;
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.isDamageableItem() && stack.getMaxStackSize() == 1;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.is(Stuff.AMETHYST_DUST.get());
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template()) && isBaseIngredient(input.base()) && isAdditionIngredient(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack out = input.base().copyWithCount(1);
        if (input.template().getItem() instanceof PlateItem plate)
            out.set(Stuff.PLATE.get(), plate.fixed(input.template()));
        return out;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Stuff.PLATING.get();
    }

    public static class Serializer implements RecipeSerializer<PlatingRecipe> {
        @Override
        public MapCodec<PlatingRecipe> codec() {
            return MapCodec.unit(ONLY);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PlatingRecipe> streamCodec() {
            return StreamCodec.unit(ONLY);
        }
    }
}
