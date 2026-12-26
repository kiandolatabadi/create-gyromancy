package dev.gyromancy.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The charge a player carries besides the wand: a pack on the back first, then crystals, the smallest first. */
public final class Charge {
    /** Takes up to this much and returns how much there was. */
    public static int draw(Player player, int wanted) {
        int got = 0;
        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        if (worn.getItem() instanceof ChargePackItem) {
            got = Math.min(wanted, ChargePackItem.charge(worn));
            if (got > 0)
                ChargePackItem.setCharge(worn, ChargePackItem.charge(worn) - got);
        }
        if (got >= wanted)
            return got;
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).getItem() instanceof CrystalItem c && c.charge(inventory.getItem(i)) > 0)
                slots.add(i);
        // Crystals that are already open come first, so that full ones stay in their stack.
        slots.sort(Comparator.comparingInt(i -> {
            ItemStack s = inventory.getItem(i);
            CrystalItem c = (CrystalItem) s.getItem();
            return c.capacity * 2 + (c.charge(s) == c.capacity ? 1 : 0);
        }));
        for (int i : slots) {
            ItemStack stack = inventory.getItem(i);
            CrystalItem crystal = (CrystalItem) stack.getItem();
            int take = Math.min(wanted - got, crystal.charge(stack));
            if (stack.getCount() > 1) {
                ItemStack one = stack.split(1);
                crystal.setCharge(one, crystal.charge(one) - take);
                if (!inventory.add(one))
                    player.drop(one, false);
            } else
                crystal.setCharge(stack, crystal.charge(stack) - take);
            got += take;
            if (got >= wanted)
                break;
        }
        return got;
    }

    /** All or nothing. */
    public static boolean pay(Player player, int cost) {
        if (player.hasInfiniteMaterials())
            return true;
        if (carried(player) < cost)
            return false;
        draw(player, cost);
        return true;
    }

    public static int carried(Player player) {
        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        int sum = worn.getItem() instanceof ChargePackItem ? ChargePackItem.charge(worn) : 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).getItem() instanceof CrystalItem c)
                sum += c.charge(inventory.getItem(i)) * inventory.getItem(i).getCount();
        return sum;
    }

    private Charge() {}
}
