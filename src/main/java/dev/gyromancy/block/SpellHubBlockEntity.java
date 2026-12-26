package dev.gyromancy.block;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.wand.RuneItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Holds the runes of a spell wheel, starting after the gap. Whichever way it turns, it says the same spell. */
public class SpellHubBlockEntity extends KineticBlockEntity {
    private final List<Glyph> runes = new ArrayList<>();

    public SpellHubBlockEntity(BlockPos pos, BlockState state) {
        super(Gyromancy.SPELL_HUB_ENTITY.get(), pos, state);
    }

    public SpellHubBlock.Size size() {
        return getBlockState().getBlock() instanceof SpellHubBlock hub ? hub.size : SpellHubBlock.Size.ANDESITE;
    }

    public List<Glyph> runes() {
        return runes;
    }

    /** Seen from the south, the east or above, a negative speed turns clockwise. */
    public boolean sunwise() {
        return getSpeed() < 0;
    }

    public List<Glyph> inOrder() {
        return List.copyOf(runes);
    }

    public Reading reading() {
        return Ring.read(runes);
    }

    /** Used by ruins, which come with their runes. */
    public void place(Glyph g) {
        if (runes.size() < size().runes)
            runes.add(g);
        setChanged();
    }

    boolean add(Player player, ItemStack stack) {
        if (runes.size() >= size().runes)
            return false;
        if (level.isClientSide)
            return true;
        runes.add(RuneItem.glyph(stack));
        if (!player.hasInfiniteMaterials())
            stack.shrink(1);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8F + 0.06F * runes.size());
        notifyUpdate();
        return true;
    }

    boolean removeLast(Player player) {
        if (runes.isEmpty())
            return false;
        if (level.isClientSide)
            return true;
        ItemHandlerHelper.giveItemToPlayer(player, RuneItem.of(runes.removeLast()));
        notifyUpdate();
        return true;
    }

    @Override
    public void destroy() {
        super.destroy();
        for (Glyph g : runes)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), RuneItem.of(g));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.wheel.runes", runes.size(), size().runes)).withStyle(ChatFormatting.GRAY));
        if (getSpeed() == 0)
            return true;
        Reading reading = reading();
        tooltip.add(Component.literal("    ").append(reading.works() ? Component.translatable("gyromancy.wheel.spells", reading.turns().size())
                .withStyle(ChatFormatting.GREEN) : reading.clue().copy().withStyle(ChatFormatting.RED)));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        ListTag list = new ListTag();
        for (Glyph g : runes)
            list.add(StringTag.valueOf(g.name()));
        tag.put("runes", list);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        runes.clear();
        for (Tag t : tag.getList("runes", Tag.TAG_STRING))
            for (Glyph g : Glyph.values())
                if (g.name().equals(t.getAsString()))
                    runes.add(g);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3);
    }
}
