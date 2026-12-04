package com.tarkovinventory.client;

import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHealth;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Small camera sway for tremor and strong pain. It is intentionally subtle:
 * the player should feel injured, not motion-sick.
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class BodyHealthClientEvents {
    private BodyHealthClientEvents() {
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.screen != null) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        BodyHealth body = player.getData(ModAttachments.BODY_HEALTH);
        boolean tremor = body.tremorTicks() > 0;
        boolean strongPain = body.painLevel() >= 2;
        if (!tremor && !strongPain) {
            return;
        }

        float time = player.tickCount + (float) event.getPartialTick();
        float amplitude = tremor ? 0.9F : 0.35F;
        event.setRoll(event.getRoll() + Mth.sin(time * 0.9F) * amplitude);
        event.setPitch(event.getPitch() + Mth.cos(time * 1.3F) * amplitude * 0.4F);
    }
}
