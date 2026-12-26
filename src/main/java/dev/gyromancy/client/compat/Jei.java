package dev.gyromancy.client.compat;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.SpellHubBlock;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.item.PlateItem;
import dev.gyromancy.wand.RuneItem;
import dev.gyromancy.wand.WandItem;
import dev.gyromancy.wand.WandParts;
import dev.gyromancy.world.Current;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

/** What no crafting table makes, for those who play with JEI: resonating, singing, and a few things that only the world gives. */
@JeiPlugin
public class Jei implements IModPlugin {
    /** One thing that becomes another, and a sentence that says how. */
    public record Step(List<ItemStack> from, ItemStack to, Component how) {}

    private static final RecipeType<Step> RESONATING = type("resonating"), SINGING = type("singing"), STAND = type("stand"), FINDING = type("finding");

    private static RecipeType<Step> type(String name) {
        return RecipeType.create("gyromancy", name, Step.class);
    }

    /** Opens the pages of one kind, for tests. */
    public static void open(String name) {
        for (RecipeType<Step> t : List.of(RESONATING, SINGING, STAND, FINDING))
            if (runtime != null && t.getUid().getPath().equals(name))
                runtime.getRecipesGui().showTypes(List.of(t));
    }

    private static IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) {
        runtime = jei;
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("gyromancy", "jei");
    }

    /** Runes and wands share an item: what they carry tells them apart. */
    private record Carried(Supplier<? extends DataComponentType<?>> what) implements ISubtypeInterpreter<ItemStack> {
        @Override
        public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
            return stack.get(what.get());
        }

        @Override
        public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
            return String.valueOf(stack.get(what.get()));
        }
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration r) {
        r.registerSubtypeInterpreter(Gyromancy.RUNE.get(), new Carried(Gyromancy.GLYPH));
        r.registerSubtypeInterpreter(Stuff.RUNE_STAMP.get(), new Carried(Gyromancy.GLYPH));
        r.registerSubtypeInterpreter(Gyromancy.WAND.get(), new Carried(Gyromancy.PARTS));
    }

    private static final class Category extends AbstractRecipeCategory<Step> {
        Category(IRecipeCategoryRegistration r, RecipeType<Step> type, ItemLike icon) {
            super(type, Component.translatable("gyromancy.jei." + type.getUid().getPath()), r.getJeiHelpers().getGuiHelper().createDrawableItemLike(icon), 160, 72);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Step step, IFocusGroup focuses) {
            int left = 62 - step.from.size() * 18;
            for (int i = 0; i < step.from.size(); i++)
                builder.addInputSlot(left + i * 18, 5).setStandardSlotBackground().addItemStack(step.from.get(i));
            builder.addOutputSlot(102, 5).setOutputSlotBackground().addItemStack(step.to);
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Step step, IFocusGroup focuses) {
            builder.addRecipeArrow().setPosition(68, 5);
            builder.addText(step.how, 156, 44).setPosition(2, 28).setColor(0xFF505050).setLineSpacing(1).alignHorizontalCenter();
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        r.addRecipeCategories(new Category(r, RESONATING, Items.AMETHYST_BLOCK), new Category(r, SINGING, Stuff.RESONANT_CRYSTAL), new Category(r, STAND, Gyromancy.SINGING_STAND), new Category(r, FINDING, Stuff.CURRENT_LENS));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        r.addRecipeCatalyst(AllBlocks.ENCASED_FAN.asStack(), RESONATING);
        r.addRecipeCatalyst(new ItemStack(Items.AMETHYST_BLOCK), RESONATING);
        r.addRecipeCatalyst(new ItemStack(Gyromancy.SINGING_STAND.get()), SINGING, STAND);
    }

    private static Step step(String how, ItemLike to, ItemLike... from) {
        return step(how, new ItemStack(to), from);
    }

    private static Step step(String how, ItemStack to, ItemLike... from) {
        List<ItemStack> all = new ArrayList<>();
        for (ItemLike i : from)
            all.add(new ItemStack(i));
        return new Step(all, to, Component.translatable("gyromancy.jei.how." + how));
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        r.addRecipes(RESONATING, List.of(step("fan", Stuff.RESONANT_ANDESITE, AllItems.ANDESITE_ALLOY), step("fan", Gyromancy.GRIMOIRE, Items.BOOK), step("fan", Gyromancy.BLANK_RUNE, Items.SMOOTH_STONE_SLAB)));
        r.addRecipes(SINGING, List.of(step("note1", Stuff.RESONANT_CRYSTAL, Items.AMETHYST_SHARD), step("note2", Stuff.RADIANT_CRYSTAL, Stuff.RESONANT_CRYSTAL), step("note3", Stuff.SOVEREIGN_CRYSTAL, Stuff.RADIANT_CRYSTAL)));

        List<Step> stand = new ArrayList<>();
        for (int i = 0; i < WandParts.Handle.values().length; i++) {
            WandParts parts = new WandParts(WandParts.Handle.values()[i], WandParts.Jewel.values()[Math.min(i, WandParts.Jewel.values().length - 1)], WandParts.Gear.values()[Math.min(i, WandParts.Gear.values().length - 1)]);
            stand.add(step("wand", WandItem.assemble(parts), Gyromancy.GEARS.get(parts.gear()), Gyromancy.HANDLES.get(parts.handle()), Gyromancy.JEWELS.get(parts.jewel())));
        }
        stand.add(step("rune", RuneItem.of(Glyph.GROW), Gyromancy.BLANK_RUNE));
        r.addRecipes(STAND, stand);

        List<Step> finding = new ArrayList<>();
        for (Current c : Current.PURE)
            finding.add(new Step(List.of(new ItemStack(Items.BUDDING_AMETHYST)), new ItemStack(Stuff.COLORED.get(c).get()), Component.translatable("gyromancy.jei.how.color", Component.translatable("current.gyromancy." + c.getSerializedName()))));
        finding.add(step("nexus", Stuff.HEARTGLASS, Stuff.NEXUS.get(dev.gyromancy.block.NexusBlock.Size.HEARTGLASS), Stuff.SOVEREIGN_CRYSTAL));
        finding.add(step("keeper", Stuff.HEARTGLASS, Stuff.RADIANT_CRYSTAL));
        finding.add(step("slain", Stuff.KEEPER_HALO, Stuff.RADIANT_CRYSTAL));
        ItemStack clad = new ItemStack(Items.IRON_CHESTPLATE);
        PlateItem etched = Stuff.PLATES.get(PlateItem.Grade.ETCHED).get();
        clad.set(Stuff.PLATE.get(), etched.fixed(new ItemStack(etched)));
        finding.add(step("plate", clad, etched, Items.IRON_CHESTPLATE, Stuff.AMETHYST_DUST));
        r.addRecipes(FINDING, finding);
        r.addIngredientInfo(new ItemStack(Gyromancy.HUBS.get(SpellHubBlock.Size.ANCIENT).get()), VanillaTypes.ITEM_STACK, Component.translatable("gyromancy.jei.how.ancient"));
    }
}
