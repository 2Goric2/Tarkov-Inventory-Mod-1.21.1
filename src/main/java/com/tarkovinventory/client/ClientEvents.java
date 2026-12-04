package com.tarkovinventory.client;

import com.tarkovinventory.TarkovInventoryMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import com.tarkovinventory.network.OpenInventoryPayload;

/**
 * Replaces the vanilla player inventory with the Tarkov gear screen.
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof InventoryScreen) {
            // The menu must be created by the server (it owns the player's data attachment),
            // so block the vanilla screen and ask the server for ours instead.
            event.setNewScreen(null);
            event.setCanceled(true);
            if (Minecraft.getInstance().player != null) {
                PacketDistributor.sendToServer(new OpenInventoryPayload());
            }
        }
    }
}
