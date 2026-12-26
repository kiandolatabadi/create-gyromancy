package dev.gyromancy.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.gyromancy.Stuff;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** A cluster that grew on a line gives one more shard, in the color of that line. */
public class ColoredHarvest extends LootModifier {
    public static final MapCodec<ColoredHarvest> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ColoredHarvest::new));

    public ColoredHarvest(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> drops, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        Vec3 at = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || at == null || !state.is(Blocks.AMETHYST_CLUSTER) || drops.stream().anyMatch(s -> s.is(Blocks.AMETHYST_CLUSTER.asItem())))
            return drops;
        Flow flow = Flows.at(context.getLevel(), BlockPos.containing(at), 6);
        if (flow == null)
            return drops;
        for (Current c : flow.braid().pures())
            drops.add(new ItemStack(Stuff.COLORED.get(c).get()));
        return drops;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
