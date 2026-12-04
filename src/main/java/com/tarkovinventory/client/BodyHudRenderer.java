package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Compact, readable body-condition HUD with per-part values. */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class BodyHudRenderer {
    private static final int PANEL = 0xD9101214;
    private static final int BORDER = 0xFF343A40;
    private static final int TEXT = 0xFFD8DDE2;
    private static final int MUTED = 0xFF929AA3;
    private static final int GREEN = 0xFF78A95A;
    private static final int YELLOW = 0xFFD8B84A;
    private static final int RED = 0xFFD05245;
    private static final int BLACK = 0xFF381719;

    private static final int PANEL_W = 184;
    private static final int PANEL_H = 65;

    private BodyHudRenderer() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null
                || player.isCreative() || player.isSpectator()) {
            return;
        }

        BodyHealth body = player.getData(ModAttachments.BODY_HEALTH);
        drawPainOverlay(graphics, graphics.guiWidth(), graphics.guiHeight(), body, player);

        int x = 6;
        int y = 6;
        graphics.fill(x, y, x + PANEL_W, y + PANEL_H, PANEL);
        outline(graphics, x, y, PANEL_W, PANEL_H, BORDER);
        graphics.fill(x + 1, y + 1, x + PANEL_W - 1, y + 2, 0x66464D55);
        graphics.drawString(minecraft.font, Component.translatable("gui.tarkovinventory.health"),
                x + 5, y + 5, TEXT, false);

        String total = Math.round(body.totalHp()) + " / " + Math.round(body.maxTotalHp());
        graphics.drawString(minecraft.font, total, x + PANEL_W - 5 - minecraft.font.width(total), y + 5,
                colorFor(body.totalHp() / body.maxTotalHp()), false);

        BodyPart[] parts = BodyPart.values();
        for (int i = 0; i < parts.length; i++) {
            int column = i % 2;
            int row = i / 2;
            drawPart(graphics, minecraft, x + 5 + column * 91, y + 19 + row * 14, body, parts[i]);
        }

        int pipX = x + PANEL_W - 8;
        int pipY = y + PANEL_H - 5;
        if (body.painLevel() > 0) {
            graphics.fill(pipX - 4, pipY - 4, pipX, pipY, YELLOW);
            pipX -= 7;
        }
        for (BodyPart part : parts) {
            if (body.isFractured(part)) {
                graphics.fill(pipX - 4, pipY - 4, pipX, pipY, 0xFFFF9040);
                pipX -= 7;
                break;
            }
        }
        if (body.hasBleeding()) {
            graphics.fill(pipX - 4, pipY - 4, pipX, pipY, RED);
        }
    }

    private static void drawPart(GuiGraphics graphics, Minecraft minecraft, int x, int y,
                                 BodyHealth body, BodyPart part) {
        int color = colorFor(body.ratio(part));
        scaledText(graphics, minecraft, Component.translatable(part.shortKey()), x, y, MUTED);
        graphics.fill(x + 28, y + 1, x + 69, y + 7, 0xFF050607);
        graphics.fill(x + 29, y + 2, x + 29 + Math.round(39.0F * body.ratio(part)), y + 6, color);
        String hp = Integer.toString(body.hpInt(part));
        graphics.drawString(minecraft.font, hp, x + 84 - minecraft.font.width(hp), y, color, false);
    }

    private static void scaledText(GuiGraphics graphics, Minecraft minecraft, Component text,
                                   int x, int y, int color) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(0.65F, 0.65F, 1.0F);
        graphics.drawString(minecraft.font, text, 0, 0, color, false);
        pose.popPose();
    }

    private static int colorFor(float ratio) {
        if (ratio <= 0.0F) return BLACK;
        if (ratio < 0.30F) return RED;
        if (ratio < 0.60F) return YELLOW;
        return GREEN;
    }

    private static void drawPainOverlay(GuiGraphics graphics, int width, int height,
                                        BodyHealth body, Player player) {
        int pain = body.painLevel();
        boolean lowVital = body.ratio(BodyPart.HEAD) < 0.25F || body.ratio(BodyPart.TORSO) < 0.25F;
        if (pain <= 0 && !lowVital) return;

        float pulse = 0.80F + 0.20F * Mth.sin(player.tickCount * 0.15F);
        int baseAlpha = pain >= 3 || lowVital ? 0x50 : pain == 2 ? 0x38 : 0x24;
        int color = ((int) (baseAlpha * pulse) << 24) | 0xAA0000;
        int thickness = pain >= 3 || lowVital ? 12 : pain == 2 ? 8 : 5;
        graphics.fillGradient(0, 0, width, thickness, color, 0x00AA0000);
        graphics.fillGradient(0, height - thickness, width, height, 0x00AA0000, color);
        graphics.fill(0, 0, thickness, height, color);
        graphics.fill(width - thickness, 0, width, height, color);
    }

    private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        ResourceLocation name = event.getName();
        if (name.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || name.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || name.equals(VanillaGuiLayers.HOTBAR)
                || name.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            event.setCanceled(true);
        }
    }
}
