package dev.gyromancy.item;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring;
import dev.gyromancy.item.PlateItem.Fixed;
import dev.gyromancy.item.PlateItem.Grade;
import dev.gyromancy.item.PlateItem.When;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.spell.Later;
import dev.gyromancy.spell.Source;
import dev.gyromancy.spell.Targets.Aim;
import dev.gyromancy.spell.Targets.Spot;
import dev.gyromancy.world.Flows;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Gear that casts by itself. */
public final class Plates {
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int RESCUE = 5000;
    /** When each plate of each player may cast again. */
    private static final Map<UUID, Map<String, Long>> READY = new HashMap<>();
    private static final Map<UUID, Boolean> SNEAKING = new HashMap<>();

    public static void forget() {
        READY.clear();
        SNEAKING.clear();
    }

    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0)
            return;
        if (event.getSource().getEntity() != null && event.getSource().getEntity() != player)
            fire(player, When.HIT, false, on(event.getSource().getEntity()));
        if (player.isAlive() && player.getHealth() < player.getMaxHealth() * 0.3F)
            fire(player, When.HURT, false, on(event.getSource().getEntity()));
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && !(player instanceof FakePlayer))
            fire(player, When.KILL, true, on(event.getEntity()));
        if (event.getEntity() instanceof ServerPlayer player && fullHeartglass(player) && pay(player, RESCUE)) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth() / 2);
            player.invulnerableTime = 40;
            player.level().playSound(null, player.blockPosition(), Gyromancy.ZENITH_SOUND.get(), SoundSource.PLAYERS, 1, 1.5F);
        }
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer))
            Later.in(player.serverLevel(), 1, () -> fire(player, When.BREAK, true, new Aim(event.getPos().getCenter(), null, new Spot(event.getPos().immutable().below(), Direction.UP))));
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive())
            return;
        boolean sneaks = player.isShiftKeyDown();
        if (sneaks && !SNEAKING.getOrDefault(player.getUUID(), false))
            fire(player, When.SNEAK, true, null);
        SNEAKING.put(player.getUUID(), sneaks);
        if (player.fallDistance > 3.5F && player.getDeltaMovement().y < -0.5 && !player.isFallFlying())
            fire(player, When.FALL, false, null);
        if (player.tickCount % 20 != 0)
            return;
        fire(player, When.ALWAYS, true, null);
        float flow = -1;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            Fixed plate = stack.get(Stuff.PLATE.get());
            if (plate == null || plate.charge() >= plate.grade().charge)
                continue;
            if (flow < 0)
                flow = Flows.drink(player.serverLevel(), player.blockPosition());
            if (flow > 0)
                stack.set(Stuff.PLATE.get(), plate.charged(plate.charge() + 2 + Math.round(flow * plate.grade().charge / 60F)));
        }
    }

    public static void onTooltip(ItemTooltipEvent event) {
        Fixed plate = event.getItemStack().get(Stuff.PLATE.get());
        if (plate != null)
            plate.describe(event.getToolTip());
    }

    @Nullable
    private static Aim on(@Nullable Entity e) {
        return e == null ? null : new Aim(e.getBoundingBox().getCenter(), e, null);
    }

    /** @param what set the plate off, or null when Touch should simply follow the eyes */
    private static void fire(ServerPlayer player, When when, boolean held, @Nullable Aim what) {
        for (EquipmentSlot slot : WORN)
            fire(player, slot, when, what);
        if (held)
            fire(player, EquipmentSlot.MAINHAND, when, what);
    }

    private static void fire(ServerPlayer player, EquipmentSlot slot, When when, @Nullable Aim what) {
        ItemStack stack = player.getItemBySlot(slot);
        Fixed plate = stack.get(Stuff.PLATE.get());
        if (plate == null || player.isSpectator())
            return;
        for (boolean way : new boolean[] {true, false}) {
            if (plate.trigger().get(way) != when || plate.rings().get(way).isEmpty())
                continue;
            cast(player, stack, plate, slot, way, when, what);
            if (plate.grade().triggers == 1)
                return;
        }
    }

    private static void cast(ServerPlayer player, ItemStack stack, Fixed plate, EquipmentSlot slot, boolean way, When when, @Nullable Aim what) {
        Map<String, Long> ready = READY.computeIfAbsent(player.getUUID(), u -> new HashMap<>());
        long now = player.level().getGameTime();
        String key = slot + "" + way;
        if (ready.getOrDefault(key, 0L) > now)
            return;
        List<Glyph> ring = plate.rings().get(way);
        var reading = Ring.read(ring);
        if (!reading.works())
            return;
        Source src = Source.fromWand(player, way).with(what);
        if (!dev.gyromancy.spell.Spells.hasAim(src, reading.turns().getFirst()))
            return;
        ready.put(key, now + when.rest);
        var spell = reading.turns().getFirst();
        int cost = CastHandler.cost(spell);
        if (!player.hasInfiniteMaterials()) {
            if (plate.charge() >= cost)
                stack.set(Stuff.PLATE.get(), plate.charged(plate.charge() - cost));
            else if (!Charge.pay(player, cost))
                return;
        }
        CastHandler.release(src, ring, spell, player.position().add(0, slot == EquipmentSlot.FEET ? 0.1 : 1, 0), 0.5F);
    }

    private static boolean fullHeartglass(ServerPlayer player) {
        for (EquipmentSlot slot : WORN) {
            Fixed plate = player.getItemBySlot(slot).get(Stuff.PLATE.get());
            if (plate == null || plate.grade() != Grade.HEARTGLASS)
                return false;
        }
        return true;
    }

    /** From the worn plates first, then from what the player carries. */
    private static boolean pay(ServerPlayer player, int cost) {
        int have = Charge.carried(player);
        for (EquipmentSlot slot : WORN)
            have += player.getItemBySlot(slot).get(Stuff.PLATE.get()).charge();
        if (have < cost)
            return false;
        for (EquipmentSlot slot : WORN) {
            Fixed plate = player.getItemBySlot(slot).get(Stuff.PLATE.get());
            int part = Math.min(cost, plate.charge());
            player.getItemBySlot(slot).set(Stuff.PLATE.get(), plate.charged(plate.charge() - part));
            cost -= part;
        }
        Charge.draw(player, cost);
        return true;
    }

    private Plates() {}
}
