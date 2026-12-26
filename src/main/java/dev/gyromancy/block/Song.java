package dev.gyromancy.block;

import dev.gyromancy.Stuff;
import dev.gyromancy.world.Current;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * What a crystal needs to climb a tier on a singing stand.
 * @param notes  the speeds in RPM, one after the other
 * @param needs  a current that must run here, or null when any will do
 */
public record Song(Item result, int[] notes, @Nullable Current needs) {
    /** Ticks that each note must be held. */
    public static final int HOLD = 160;
    public static final int AT_ONCE = 8;

    @Nullable
    public static Song of(ItemStack stack) {
        if (stack.is(Items.AMETHYST_SHARD))
            return new Song(Stuff.RESONANT_CRYSTAL.get(), new int[] {16}, null);
        if (stack.is(Stuff.RESONANT_CRYSTAL.get()))
            return new Song(Stuff.RADIANT_CRYSTAL.get(), new int[] {48}, null);
        if (stack.is(Stuff.RADIANT_CRYSTAL.get()))
            return new Song(Stuff.SOVEREIGN_CRYSTAL.get(), new int[] {16, 48, 96}, Current.SKY);
        return null;
    }

    public static boolean takes(ItemStack stack) {
        return of(stack) != null || stack.is(Stuff.SOVEREIGN_CRYSTAL.get());
    }
}
