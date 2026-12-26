package dev.gyromancy.item;

import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.wand.WandItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Air that has passed through amethyst makes things resonate. */
public class Resonating implements FanProcessingType {
    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.LARGE_AMETHYST_BUD);
    }

    @Override
    public int getPriority() {
        return 700;
    }

    private static @Nullable Item becomes(ItemStack stack) {
        if (stack.is(com.simibubi.create.AllItems.ANDESITE_ALLOY.get()))
            return Stuff.RESONANT_ANDESITE.get();
        if (stack.is(Items.BOOK))
            return Gyromancy.GRIMOIRE.get();
        if (stack.is(Items.SMOOTH_STONE_SLAB))
            return Gyromancy.BLANK_RUNE.get();
        return null;
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return becomes(stack) != null;
    }

    @Override
    public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
        Item item = becomes(stack);
        return item == null ? null : List.of(new ItemStack(item, stack.getCount()));
    }

    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        if (level.random.nextInt(6) == 0)
            level.addParticle(new GlowOptions(GlowOptions.Look.SPARK, 0xC79BFF, 0.07F, 16), pos.x, pos.y + 0.25, pos.z, 0, 0.03, 0);
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particles, RandomSource random) {
        particles.setColor(random.nextBoolean() ? 0xC79BFF : 0x8A5FD6);
        particles.setAlpha(0.8F);
        if (random.nextInt(24) == 0)
            particles.spawnExtraParticle(new GlowOptions(GlowOptions.Look.SHARD, 0xD9B8FF, 0.06F, 20), 0.2F);
    }

    /** Someone who stands in the wind gets their wand filled, slowly. */
    @Override
    public void affectEntity(Entity entity, Level level) {
        if (!level.isClientSide && entity instanceof LivingEntity e && level.getGameTime() % 10 == 0 && e.getMainHandItem().getItem() instanceof WandItem)
            WandItem.setCharge(e.getMainHandItem(), WandItem.charge(e.getMainHandItem()) + 5);
    }
}
