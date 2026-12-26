package dev.gyromancy.spell;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Invisible hands that cast for blocks and spirits. */
public final class Hands {
    public static ServerPlayer at(ServerLevel level, String who, Vec3 eye, Vec3 look) {
        ServerPlayer hand = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("gyromancy " + who).getBytes(StandardCharsets.UTF_8)), "[Gyromancy]"));
        hand.setGameMode(GameType.SURVIVAL);
        Vec3 d = look.normalize();
        float yaw = (float) Math.toDegrees(Mth.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(d.y, -1, 1)));
        hand.moveTo(eye.x, eye.y - hand.getEyeHeight(), eye.z, yaw, pitch);
        hand.setYHeadRot(yaw);
        return hand;
    }

    private Hands() {}
}
