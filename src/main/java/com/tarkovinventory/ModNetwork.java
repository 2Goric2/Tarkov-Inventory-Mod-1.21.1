package com.tarkovinventory;

import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.network.BodyHealthSyncPayload;
import com.tarkovinventory.network.OpenInventoryPayload;
import com.tarkovinventory.network.RotateCarriedPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    private ModNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("2")
                .playToServer(
                        OpenInventoryPayload.TYPE,
                        OpenInventoryPayload.STREAM_CODEC,
                        OpenInventoryPayload::handle)
                .playToServer(
                        RotateCarriedPayload.TYPE,
                        RotateCarriedPayload.STREAM_CODEC,
                        RotateCarriedPayload::handle)
                .playToClient(
                        BodyHealthSyncPayload.TYPE,
                        BodyHealthSyncPayload.STREAM_CODEC,
                        BodyHealthSyncPayload::handle);
    }

    /** Sends the current body state to its owner. Safe to call on the server. */
    public static void syncBodyHealth(ServerPlayer player) {
        // Send a snapshot: the live attachment keeps ticking while the packet
        // waits in the connection queue.
        BodyHealth snapshot = new BodyHealth();
        snapshot.copyFrom(ModAttachments.getBodyHealth(player));
        PacketDistributor.sendToPlayer(player, new BodyHealthSyncPayload(snapshot));
    }
}
