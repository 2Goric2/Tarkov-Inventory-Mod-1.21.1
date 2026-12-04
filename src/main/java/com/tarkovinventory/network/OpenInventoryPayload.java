package com.tarkovinventory.network;

import com.tarkovinventory.ModNetwork;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.TarkovInventoryMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent by the client when the vanilla inventory screen is about to be opened.
 * The server replaces it with the Tarkov gear menu.
 */
public record OpenInventoryPayload() implements CustomPacketPayload {
    public static final Type<OpenInventoryPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "open_inventory"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenInventoryPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenInventoryPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenInventoryPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                // Creative and spectator keep the normal inventory.
                if (player.isCreative() || player.isSpectator()) {
                    return;
                }
                player.openMenu(new SimpleMenuProvider(
                        (containerId, inventory, p) -> new TarkovInventoryMenu(containerId, inventory),
                        Component.translatable("gui.tarkovinventory.title")));
                ModNetwork.syncBodyHealth(player);
            }
        });
    }
}
