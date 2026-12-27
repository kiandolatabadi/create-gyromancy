package dev.gyromancy.glyph;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.net.Payloads.Learned;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Teaches glyphs through achievements, including the ones a player already had, and four secret deeds. */
public final class Unlocks {
    private static final int CREEPERS = 30, TAMED = 10;

    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer))
            learn(player, event.getAdvancement().id());
    }

    /** Existing worlds: everything already done counts. */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        List<Glyph> found = new ArrayList<>();
        for (Glyph g : Glyph.awake()) {
            AdvancementHolder a = player.server.getAdvancements().get(g.advancement);
            if (a != null && player.getAdvancements().getOrStartProgress(a).isDone())
                found.add(g);
        }
        teach(player, found);
    }

    private static void learn(ServerPlayer player, ResourceLocation advancement) {
        List<Glyph> found = new ArrayList<>();
        for (Glyph g : Glyph.awake())
            if (g.advancement.equals(advancement))
                found.add(g);
        teach(player, found);
    }

    public static void teach(ServerPlayer player, List<Glyph> glyphs) {
        Knowledge known = Knowledge.of(player);
        List<Glyph> fresh = glyphs.stream().filter(g -> !Knowledge.of(player).unlocked().contains(g)).toList();
        if (fresh.isEmpty())
            return;
        for (Glyph g : fresh)
            known = known.unlock(g);
        player.setData(Gyromancy.KNOWLEDGE, known);
        PacketDistributor.sendToPlayer(player, new Learned(fresh));
        dev.gyromancy.spell.Sharing.glyphs(player, fresh);
    }

    // ------------------------------------------------------------------ secret deeds

    public static void onEffectEnd(MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance() != null
                && event.getEffectInstance().is(MobEffects.WITHER))
            award(player, "withered");
    }

    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer)
            return;
        if (dead instanceof Creeper && count(player, "gyromancy_creepers") >= CREEPERS)
            award(player, "creepers");
        if (dead instanceof Enemy && player.getHealth() <= 1)
            award(player, "half_heart");
    }

    public static void onTame(AnimalTameEvent event) {
        if (event.getTamer() instanceof ServerPlayer player && event.getAnimal() instanceof Animal && count(player, "gyromancy_tamed") >= TAMED)
            award(player, "tamer");
    }

    private static int count(ServerPlayer player, String key) {
        var data = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        int n = data.getInt(key) + 1;
        data.putInt(key, n);
        player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, data);
        return n;
    }

    public static void award(ServerPlayer player, String deed) {
        AdvancementHolder a = player.server.getAdvancements().get(Gyromancy.id("deeds/" + deed));
        if (a != null)
            player.getAdvancements().award(a, "deed");
    }

    private Unlocks() {}
}
