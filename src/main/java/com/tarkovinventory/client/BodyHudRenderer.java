package com.tarkovinventory.client;

import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Tarkov-style body condition HUD.
 *
 * <p>A small pixel-art silhouette in the top-left corner shows the six damage
 * zones. Each zone is coloured by its condition: green (healthy), yellow
 * (damaged), red (critical) and black (destroyed). Vanilla hearts, hunger,
 * armour and the hotbar are hidden by this class; the hotbar is replaced by
 * {@link TarkovHotbarRenderer}.</p>
 */
@EventBusSubscriber(modid = TarkovInventoryMod.MODID, value = Dist.CLIENT)
public final class BodyHudRenderer {
    private static final int PANEL = 0xB0101214;
    private static final int BORDER = 0xFF2C3036;
    private static final int TEXT = 0xFFC9CDD2;
    private static final int MUTED = 0xFF7B8087;

    private static final int GREEN = 0xFF6E9C4E;
    private static final int YELLOW = 0xFFD8B84A;
    private static final int RED = 0xFFC0392B;
    private static final int BLACK = 0xFF171717;

    private static final int GREEN_DARK = 0xFF3F5C2C;
    private static final int YELLOW_DARK = 0xFF7A6520;
    private static final int RED_DARK = 0xFF6E1F18;
    private static final int BLACK_DARK = 0xFF3A0E0E;

    private static final int PANEL_W = 64;
    private static final int PANEL_H = 96;

    private BodyHudRenderer() {
    }

    /** Registered by {@link ClientSetup} as a GUI layer above the vanilla hotbar. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        BodyHealth body = player.getData(ModAttachments.BODY_HEALTH);
        drawPainOverlay(graphics, graphics.guiWidth(), graphics.guiHeight(), body, player);

        int x = 6;
        int y = 6;
        graphics.fill(x, y, x + PANEL_W, y + PANEL_H, PANEL);
        outline(graphics, x, y, PANEL_W, PANEL_H, BORDER);
        graphics.fill(x + 1, y + 1, x + PANEL_W - 1, y + 2, 0x553C4148);

        graphics.drawString(minecraft.font, "BODY", x + 5, y + 4, MUTED, false);

        drawPart(graphics, x + 26, y + 15, 12, 11, body, BodyPart.HEAD);
        drawPart(graphics, x + 22, y + 27, 20, 24, body, BodyPart.TORSO);
        drawPart(graphics, x + 14, y + 27, 7, 22, body, BodyPart.LEFT_ARM);
        drawPart(graphics, x + 43, y + 27, 7, 22, body, BodyPart.RIGHT_ARM);
        drawPart(graphics, x + 23, y + 52, 8, 28, body, BodyPart.LEFT_LEG);
        drawPart(graphics, x + 33, y + 52, 8, 28, body, BodyPart.RIGHT_LEG);

        float total = body.totalHp();
        int totalColor = colorFor(total / BodyHealth.MAX_PART_HP);
        graphics.drawString(minecraft.font, Integer.toString(Math.round(total)),
                x + 5, y + PANEL_H - 14, totalColor, false);

        // Tiny status pips: bleeding (red), fracture (orange), pain (yellow).
        int pipX = x + 38;
        int pipY = y + PANEL_H - 13;
        if (body.hasBleeding()) {
            graphics.fill(pipX, pipY, pipX + 4, pipY + 4, RED);
            pipX += 6;
        }
        boolean fracture = false;
        for (BodyPart part : BodyPart.values()) {
            if (body.isFractured(part)) {
                fracture = true;
                break;
            }
        }
        if (fracture) {
            graphics.fill(pipX, pipY, pipX + 4, pipY + 4, 0xFFFF9040);
            pipX += 6;
        }
        if (body.painLevel() > 0) {
            graphics.fill(pipX, pipY, pipX + 4, pipY + 4, YELLOW);
        }
    }

    private static void drawPart(GuiGraphics graphics, int x, int y, int w, int h,
                                 BodyHealth body, BodyPart part) {
        float hp = body.hp(part);
        int fill = colorFor(hp / BodyHealth.MAX_PART_HP);
        int dark = darkFor(hp / BodyHealth.MAX_PART_HP);
        // 1px dark outline keeps the silhouette readable on any background.
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, dark);
        graphics.fill(x, y, x + w, y + h, fill);
        // Slight highlight on the left edge for the Minecraft pixel look.
        graphics.fill(x, y, x + 1, y + h, 0x22FFFFFF);
    }

    private static int colorFor(float ratio) {
        if (ratio <= 0.0F) {
            return BLACK;
        }
        if (ratio < 0.30F) {
            return RED;
        }
        if (ratio < 0.60F) {
            return YELLOW;
        }
        return GREEN;
    }

    private static int darkFor(float ratio) {
        if (ratio <= 0.0F) {
            return BLACK_DARK;
        }
        if (ratio < 0.30F) {
            return RED_DARK;
        }
        if (ratio < 0.60F) {
            return YELLOW_DARK;
        }
        return GREEN_DARK;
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

    private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    /**
     * Hides the vanilla survival HUD elements that the Tarkov HUD replaces.
     * Air bubbles, effects and chat are intentionally left alone.
     */
    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        ResourceLocation name = event.getName();
        if (name.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || name.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || name.equals(VanillaGuiLayers.FOOD_LEVEL)
                || name.equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || name.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)
                || name.equals(VanillaGuiLayers.HOTBAR)
                || name.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)
                || name.equals(VanillaGuiLayers.JUMP_METER)) {
            event.setCanceled(true);
        }
    }
}
