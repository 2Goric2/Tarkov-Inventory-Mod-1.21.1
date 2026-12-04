package com.tarkovinventory.network;

import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHealth;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client snapshot of a player's body health. NeoForge 1.21.1 does
 * not sync data attachments on its own, so the server sends this packet when
 * the state changes and after login/respawn.
 */
public record BodyHealthSyncPayload(BodyHealth body) implements CustomPacketPayload {
    public static final Type<BodyHealthSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "body_health_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyHealthSyncPayload> STREAM_CODEC =
            BodyHealth.STREAM_CODEC.map(BodyHealthSyncPayload::new, BodyHealthSyncPayload::body);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BodyHealthSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> context.player().setData(ModAttachments.BODY_HEALTH, payload.body()));
    }
}
