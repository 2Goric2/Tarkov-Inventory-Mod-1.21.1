package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import com.tarkovinventory.health.BodyHealth.DebuffView;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Compact body-condition HUD: six HP bars plus the strongest active debuffs.
 * It is hidden while a screen is open (the gear screen draws its own panel)
 * and in creative/spectator mode.
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class BodyHudRenderer {
    private static final int PANEL = 0xC0101214;
    private static final int BORDER = 0xFF2C3036;
    private static final int TEXT = 0xFFC9CDD2;
    private static final int MUTED = 0xFF7B8087;
    private static final int GREEN = 0xFF7ED07E;
    private static final int YELLOW = 0xFFE0C060;
    private static final int RED = 0xFFE06060;
    private static final int BLACK = 0xFF802020;

    private static final int PANEL_W = 124;
    private static final int PANEL_H = 128;

    private BodyHudRenderer() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        BodyHealth body = player.getData(ModAttachments.BODY_HEALTH);
        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();

        drawPainOverlay(graphics, screenWidth, screenHeight, body, player);

        int x = 6;
        int y = Math.max(6, screenHeight / 2 - PANEL_H / 2);
        graphics.fill(x, y, x + PANEL_W, y + PANEL_H, PANEL);
        outline(graphics, x, y, PANEL_W, PANEL_H, BORDER);

        graphics.drawString(minecraft.font,
                Component.translatable("gui.tarkovinventory.body_condition"),
                x + 5, y + 5, MUTED, false);

        int rowY = y + 17;
        for (BodyPart part : BodyPart.values()) {
            float hp = body.hp(part);
            int color = colorFor(hp);
            graphics.drawString(minecraft.font, Component.translatable(part.shortKey()),
                    x + 5, rowY, TEXT, false);

            int barX = x + 43;
            int barW = 48;
            graphics.fill(barX, rowY + 1, barX + barW, rowY + 5, 0xFF2A2E34);
            graphics.fill(barX, rowY + 1,
                    barX + (int) (barW * Mth.clamp(hp / BodyHealth.MAX_PART_HP, 0.0F, 1.0F)),
                    rowY + 5, color);

            graphics.drawString(minecraft.font, Component.literal(Integer.toString(Math.round(hp))),
                    x + 96, rowY, color, false);
            rowY += 11;
        }

        List<DebuffView> debuffs = body.activeDebuffs();
        int debuffY = rowY + 4;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 5, debuffY, 0.0F);
        pose.scale(0.7F, 0.7F, 1.0F);
        if (debuffs.isEmpty()) {
            graphics.drawString(minecraft.font,
                    Component.translatable("gui.tarkovinventory.no_debuffs"),
                    0, 0, GREEN, false);
        } else {
            int shown = Math.min(4, debuffs.size());
            for (int i = 0; i < shown; i++) {
                DebuffView debuff = debuffs.get(i);
                Component text = Component.translatable(debuff.translationKey());
                if (debuff.part() != null) {
                    text = text.copy().append(" ").append(Component.translatable(debuff.part().shortKey()));
                }
                int color = debuff.severity() >= 3 ? RED : debuff.severity() == 2 ? 0xFFFF9040 : YELLOW;
                graphics.drawString(minecraft.font, text, 0, i * 10, color, false);
            }
            if (debuffs.size() > shown) {
                graphics.drawString(minecraft.font, Component.literal("+" + (debuffs.size() - shown)),
                        0, shown * 10, MUTED, false);
            }
        }
        pose.popPose();
    }

    private static void drawPainOverlay(GuiGraphics graphics, int width, int height,
                                        BodyHealth body, Player player) {
        int pain = body.painLevel();
        boolean lowVital = body.hp(BodyPart.HEAD) < 25.0F || body.hp(BodyPart.TORSO) < 25.0F;
        if (pain <= 0 && !lowVital) {
            return;
        }

        float pulse = 0.75F + 0.25F * Mth.sin((player.tickCount + 0.0F) * 0.15F);
        int baseAlpha = pain >= 3 || lowVital ? 0x70 : pain == 2 ? 0x50 : 0x30;
        int alpha = (int) (baseAlpha * pulse);
        int color = (alpha << 24) | 0xAA0000;
        int thickness = pain >= 3 || lowVital ? 16 : pain == 2 ? 10 : 6;

        graphics.fillGradient(0, 0, width, thickness, color, 0x00AA0000);
        graphics.fillGradient(0, height - thickness, width, height, 0x00AA0000, color);
        graphics.fill(0, 0, thickness, height, color);
        graphics.fill(width - thickness, 0, width, height, color);
    }

    private static int colorFor(float hp) {
        if (hp <= 0.0F) {
            return BLACK;
        }
        if (hp < 30.0F) {
            return RED;
        }
        if (hp < 60.0F) {
            return YELLOW;
        }
        return GREEN;
    }

    private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }
}
