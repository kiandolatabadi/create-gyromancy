package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Small rules that make lasting effects work: safe landings, silenced creatures, summoned helpers. */
public final class Rules {

    public static void onFall(LivingFallEvent event) {
        LivingEntity e = event.getEntity();
        if (e.getPersistentData().getLong(Effects.SAFE_FALL) > e.level().getGameTime())
            event.setCanceled(true);
    }

    /** Silenced creatures can't shoot, and creepers can't explode. Helpers left over from a closed world vanish. */
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity e = event.getEntity();
        if (event.getLevel().isClientSide)
            return;
        if (e instanceof Projectile p && p.getOwner() instanceof LivingEntity owner && owner.hasEffect(Gyromancy.SILENCED))
            event.setCanceled(true);
        if (event.loadedFromDisk() && e.getPersistentData().getBoolean(Effects.SUMMONED))
            event.setCanceled(true);
    }

    public static void onTeleport(EntityTeleportEvent.EnderEntity event) {
        if (event.getEntityLiving().hasEffect(Gyromancy.SILENCED))
            event.setCanceled(true);
    }

    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Creeper c && !c.level().isClientSide && c.hasEffect(Gyromancy.SILENCED))
            c.setSwellDir(-1);
    }

    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(Effects.SUMMONED) || event.getEntity().getPersistentData().getBoolean(Timeline.BARE))
            event.setCanceled(true);
    }

    public static void onExperience(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(Timeline.BARE))
            event.setCanceled(true);
    }

    private Rules() {}
}
