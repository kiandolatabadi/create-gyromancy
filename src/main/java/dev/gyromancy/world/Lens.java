package dev.gyromancy.world;

import dev.gyromancy.item.LensItem;
import dev.gyromancy.net.Payloads.Lines;
import dev.gyromancy.net.Payloads.Piece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells players where the lines around them run. Lines held by pylons are there for all to see. The wild ones need a lens. */
public final class Lens {
    private static final int EVERY = 10;
    private static final double RANGE = 72, LENS_RANGE = 104;
    private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> SENT = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, Boolean> HELD = new java.util.HashMap<>();

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % EVERY != 0)
            return;
        boolean lens = LensItem.isHeld(player);
        // Lines rarely change: they are only sent again after a few steps, or now and then.
        var last = SENT.get(player.getUUID());
        boolean changed = !Boolean.valueOf(lens).equals(HELD.put(player.getUUID(), lens));
        if (!changed && last != null && last.distanceToSqr(player.position()) < 64 && player.tickCount / EVERY % (lens ? 4 : 8) != 0)
            return;
        SENT.put(player.getUUID(), player.position());
        List<Piece> pieces = new ArrayList<>();
        Flows.view(player.serverLevel(), player.getEyePosition(), lens ? LENS_RANGE : RANGE, lens, (flow, start, points) -> {
            if (pieces.size() < 200)
                pieces.add(new Piece(flow.braid().bits(), flow.rpm(), flow.stress(), flow.held(), start, points));
        });
        PacketDistributor.sendToPlayer(player, new Lines(pieces));
    }

    private Lens() {}
}
