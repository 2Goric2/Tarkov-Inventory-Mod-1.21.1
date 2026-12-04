package com.tarkovinventory.network;

import com.tarkovinventory.ItemFootprint;
import com.tarkovinventory.TarkovInventoryMenu;
import com.tarkovinventory.TarkovInventoryMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RotateCarriedPayload() implements CustomPacketPayload {
    public static final Type<RotateCarriedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "rotate_carried"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RotateCarriedPayload> STREAM_CODEC =
            StreamCodec.unit(new RotateCarriedPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RotateCarriedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof TarkovInventoryMenu menu) {
                ItemFootprint.toggle(menu.getCarried());
                menu.broadcastChanges();
            }
        });
    }
}
