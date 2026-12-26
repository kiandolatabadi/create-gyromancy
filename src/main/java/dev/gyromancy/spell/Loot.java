package dev.gyromancy.spell;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Breaking blocks, and turning items into other items with Minecraft's and Create's own recipes. */
public final class Loot {
    private record Broken(ResourceKey<Level> dimension, BlockPos pos, BlockState state) {}

    private static final Map<UUID, Deque<Broken>> HISTORY = new HashMap<>();
    private static final int HISTORY_SIZE = 256;

    static void forget() {
        HISTORY.clear();
    }

    // ------------------------------------------------------------------ breaking

    /** Magic digs like an iron pickaxe, a diamond one with Stronger, and a netherite one with two. */
    static boolean canBreak(Strike k, BlockPos pos) {
        BlockState state = k.level.getBlockState(pos);
        if (state.isAir() || state.liquid() || state.getDestroySpeed(k.level, pos) < 0 || !Effects.mayChange(k, pos))
            return false;
        return !state.is(k.power >= 2.2F ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : k.power >= 1.4F
                ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_IRON_TOOL);
    }

    static boolean breakBlock(Strike k, BlockPos pos, int fortune) {
        if (!canBreak(k, pos))
            return false;
        BlockState state = k.level.getBlockState(pos);
        if (!(k.caster instanceof net.neoforged.neoforge.common.util.FakePlayer)
                && CommonHooks.fireBlockBreak(k.level, k.caster.gameMode.getGameModeForPlayer(), k.caster, pos, state).isCanceled())
            return false;
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (k.gentle)
            enchant(k.level, tool, Enchantments.SILK_TOUCH, 1);
        else if (fortune > 0)
            enchant(k.level, tool, Enchantments.FORTUNE, fortune);
        BlockEntity be = k.level.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, k.level, pos, be, k.caster, tool);
        int xp = k.gentle ? 0 : state.getExpDrop(k.level, pos, be, k.caster, tool);
        remember(k, pos, state);
        k.level.destroyBlock(pos, false, k.caster);
        if (xp > 0)
            state.getBlock().popExperience(k.level, pos, xp);
        for (ItemStack drop : drops)
            if (k.keepLoot)
                add(k.loot, drop);
            else
                Block.popResource(k.level, pos, drop);
        return true;
    }

    private static void enchant(ServerLevel level, ItemStack tool, ResourceKey<Enchantment> key, int amount) {
        level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key).ifPresent(h -> tool.enchant(h, amount));
    }

    private static void add(List<ItemStack> list, ItemStack stack) {
        for (ItemStack s : list)
            if (ItemStack.isSameItemSameComponents(s, stack)) {
                s.grow(stack.getCount());
                return;
            }
        list.add(stack.copy());
    }

    /** Hands over the drops an effect kept back. */
    static void finish(Strike k) {
        if (k.loot.isEmpty())
            return;
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : k.loot) {
            List<ItemStack> made = k.smeltLoot ? smelt(k.level, stack) : k.compactLoot ? compact(k.level, stack) : null;
            if (made == null)
                out.add(stack);
            else
                out.addAll(made);
        }
        k.loot.clear();
        for (ItemStack stack : out)
            while (!stack.isEmpty()) {
                ItemStack part = stack.split(stack.getMaxStackSize());
                if (k.compactLoot && !k.smeltLoot)
                    Block.popResource(k.level, BlockPos.containing(k.center), part);
                else
                    ItemHandlerHelper.giveItemToPlayer(k.caster, part);
            }
    }

    private static void remember(Strike k, BlockPos pos, BlockState state) {
        Deque<Broken> history = HISTORY.computeIfAbsent(k.caster.getUUID(), u -> new ArrayDeque<>());
        history.push(new Broken(k.level.dimension(), pos.immutable(), state));
        if (history.size() > HISTORY_SIZE)
            history.removeLast();
    }

    /** Puts back the last blocks broken with magic, using the matching blocks from the inventory. */
    static void undo(Strike k, int amount) {
        Deque<Broken> history = HISTORY.getOrDefault(k.caster.getUUID(), new ArrayDeque<>());
        for (int i = 0; i < amount && !history.isEmpty(); i++) {
            Broken b = history.pop();
            if (b.dimension != k.level.dimension() || !k.level.isLoaded(b.pos) || !k.level.getBlockState(b.pos).canBeReplaced()
                    || !Effects.mayChange(k, b.pos))
                continue;
            ItemStack cost = new ItemStack(b.state.getBlock());
            if (!k.caster.hasInfiniteMaterials() && !cost.isEmpty()) {
                ItemStack have = k.caster.getInventory().items.stream()
                        .filter(s -> s.getItem() instanceof BlockItem && s.is(cost.getItem())
                                || Block.getDrops(b.state, k.level, b.pos, null).stream().anyMatch(d -> d.is(s.getItem()) && !s.isEmpty()))
                        .findFirst().orElse(ItemStack.EMPTY);
                if (have.isEmpty())
                    continue;
                have.shrink(1);
            }
            k.level.setBlockAndUpdate(b.pos, b.state);
            Effects.sparkle(k, b.pos.getCenter(), Glyph.REVERT, 4);
        }
    }

    // ------------------------------------------------------------------ recipes

    public static List<ItemStack> smelt(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).map(r -> {
            ItemStack result = r.value().assemble(input, level.registryAccess());
            result.setCount(result.getCount() * stack.getCount());
            return List.of(result);
        }).orElse(null);
    }

    static List<ItemStack> fan(FanProcessingType type, ServerLevel level, ItemStack stack) {
        return type.canProcess(stack, level) ? type.process(stack, level) : null;
    }

    static List<ItemStack> create(AllRecipeTypes type, ServerLevel level, ItemStack stack) {
        var found = type.<SingleRecipeInput, net.minecraft.world.item.crafting.Recipe<SingleRecipeInput>>find(new SingleRecipeInput(stack), level);
        if (found.isEmpty() || !(found.get().value() instanceof ProcessingRecipe<?, ?> recipe))
            return null;
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < stack.getCount(); i++)
            for (ItemStack s : recipe.rollResults(level.random))
                add(out, s);
        return out;
    }

    /** Nine into one, or four into one, whatever Minecraft's crafting allows. */
    static List<ItemStack> compact(ServerLevel level, ItemStack stack) {
        for (int side = 3; side >= 2; side--) {
            int n = side * side;
            if (stack.getCount() < n)
                continue;
            CraftingInput input = CraftingInput.of(side, side, Collections.nCopies(n, stack.copyWithCount(1)));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (recipe.isEmpty())
                continue;
            ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
            if (result.isEmpty())
                continue;
            int times = stack.getCount() / n;
            result.setCount(result.getCount() * times);
            List<ItemStack> out = new ArrayList<>(List.of(result));
            if (stack.getCount() % n > 0)
                out.add(stack.copyWithCount(stack.getCount() % n));
            return out;
        }
        return null;
    }

    /** What an effect does to items lying on the ground, if anything. This is where magic meets Create. */
    static boolean process(Strike k, ItemEntity entity, Glyph effect, int multiply) {
        Function<ItemStack, List<ItemStack>> recipe = switch (effect) {
            case FLAME -> s -> {
                List<ItemStack> r = fan(AllFanProcessingTypes.BLASTING, k.level, s);
                return r != null ? r : smelt(k.level, s);
            };
            case WATER -> s -> fan(AllFanProcessingTypes.SPLASHING, k.level, s);
            case WITHER -> s -> fan(AllFanProcessingTypes.HAUNTING, k.level, s);
            case SLAM -> s -> create(AllRecipeTypes.PRESSING, k.level, s);
            case BREAK -> s -> create(AllRecipeTypes.MILLING, k.level, s);
            case TRANSFORM -> s -> create(AllRecipeTypes.SANDPAPER_POLISHING, k.level, s);
            case CONDENSE -> s -> compact(k.level, s);
            default -> s -> null;
        };
        ItemStack all = entity.getItem();
        int limit = effect == Glyph.CONDENSE ? 64 : Math.max(1, Math.round(16 * k.power));
        ItemStack part = all.copyWithCount(Math.min(all.getCount(), limit));
        List<ItemStack> made = recipe.apply(part);
        if (made == null || made.isEmpty() || made.size() == 1 && ItemStack.matches(made.getFirst(), part))
            return false;
        Vec3 at = entity.position();
        ItemStack rest = all.copyWithCount(all.getCount() - part.getCount());
        if (rest.isEmpty())
            entity.discard();
        else
            entity.setItem(rest);
        for (ItemStack stack : made) {
            ItemStack total = stack.copyWithCount(stack.getCount() * multiply);
            while (!total.isEmpty()) {
                ItemEntity drop = new ItemEntity(k.level, at.x, at.y + 0.1, at.z, total.split(total.getMaxStackSize()), 0, 0.12, 0);
                drop.setDefaultPickUpDelay();
                k.level.addFreshEntity(drop);
            }
        }
        Effects.sparkle(k, at.add(0, 0.2, 0), effect, 8);
        return true;
    }

    private Loot() {}
}
