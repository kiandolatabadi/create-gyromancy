package dev.gyromancy.client;

import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Current;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What the player feels now, and the one gift that lives on the client: in a Zephyr, holding jump turns a fall into a glide. */
final class Glide {
    static Braid felt = Braid.NONE;

    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) {
            felt = Braid.NONE;
            return;
        }
        if (!felt.has(Current.ZEPHYR) || !p.input.jumping || p.onGround() || p.isInWater() || p.isFallFlying() || p.getAbilities().flying || p.onClimbable())
            return;
        Vec3 v = p.getDeltaMovement();
        if (v.y > -0.08)
            return;
        Vec3 ahead = p.getLookAngle().multiply(1, 0, 1);
        Vec3 push = ahead.lengthSqr() < 0.01 ? Vec3.ZERO : ahead.normalize().scale(0.045);
        double flat = Math.hypot(v.x + push.x, v.z + push.z), slow = flat > 0.62 ? 0.62 / flat : 1;
        p.setDeltaMovement((v.x + push.x) * slow, -0.1, (v.z + push.z) * slow);
        p.resetFallDistance();
    }

    private Glide() {}
}
