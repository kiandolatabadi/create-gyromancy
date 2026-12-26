package dev.gyromancy.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;

/** A few things are private in Minecraft, but can be asked for through the saved data. */
final class CompoundTagBridge {
    static void startCure(ZombieVillager zombie, Player player) {
        CompoundTag tag = new CompoundTag();
        zombie.addAdditionalSaveData(tag);
        tag.putUUID("ConversionPlayer", player.getUUID());
        tag.putInt("ConversionTime", 60);
        zombie.readAdditionalSaveData(tag);
    }

    /** A marker armor stand can't be touched, so its armor can't be taken. */
    static void makeMarker(net.minecraft.world.entity.decoration.ArmorStand stand) {
        CompoundTag tag = new CompoundTag();
        stand.addAdditionalSaveData(tag);
        tag.putBoolean("Marker", true);
        tag.putBoolean("NoBasePlate", true);
        tag.putBoolean("ShowArms", true);
        stand.readAdditionalSaveData(tag);
    }

    private CompoundTagBridge() {}
}
