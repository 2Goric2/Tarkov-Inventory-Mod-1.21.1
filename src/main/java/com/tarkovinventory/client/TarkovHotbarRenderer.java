package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Dark, Tarkov-style replacement for the vanilla hotbar. It keeps the nine
 * vanilla hotbar slots and their normal interaction, but draws them as a row
 * of flat, bordered cells with the selected slot highlighted in brass.
 */
public final class TarkovHotbarRenderer {
    private static final int SLOT = 18;
    private static final int STEP = 20;
    private static final int SLOTS = 9;

    private static final int SLOT_FILL = 0xCC0C0E10;
    private static final int SLOT_FILL_SELECTED = 0xFF1A1C1F;
    private static final int SLOT_BORDER = 0xFF2C3036;
    private static final int ACCENT = 0xFFC6B283;
    private static final int NAME = 0xFFE6E1D6;

    private TarkovHotbarRenderer() {
    }

    /** Registered by {@link ClientSetup} as a GUI layer. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }
        if (player.isSpectator()) {
            return;
        }

        Inventory inventory = player.getInventory();
        int totalWidth = SLOTS * STEP - (STEP - SLOT);
        int x = (graphics.guiWidth() - totalWidth) / 2;
        int y = graphics.guiHeight() - 22;

        ItemStack selected = inventory.getSelected();
        if (!selected.isEmpty()) {
            Component name = selected.getHoverName();
            int textWidth = minecraft.font.width(name);
            int nameX = (graphics.guiWidth() - textWidth) / 2;
            graphics.fill(nameX - 4, y - 14, nameX + textWidth + 4, y - 2, 0x99000000);
            graphics.drawString(minecraft.font, name, nameX, y - 11, NAME, false);
        }

        for (int i = 0; i < SLOTS; i++) {
            int slotX = x + i * STEP;
            boolean isSelected = i == inventory.selected;

            graphics.fill(slotX - 1, y - 1, slotX + SLOT + 1, y + SLOT + 1,
                    isSelected ? ACCENT : SLOT_BORDER);
            graphics.fill(slotX, y, slotX + SLOT, y + SLOT,
                    isSelected ? SLOT_FILL_SELECTED : SLOT_FILL);

            ItemStack stack = inventory.items.get(i);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, slotX + 1, y + 1);
                graphics.renderItemDecorations(minecraft.font, stack, slotX + 1, y + 1);
            }

            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(slotX + 1, y + 1, 0.0F);
            pose.scale(0.5F, 0.5F, 1.0F);
            graphics.drawString(minecraft.font, Integer.toString(i + 1), 0, 0,
                    isSelected ? ACCENT : 0x66FFFFFF, false);
            pose.popPose();
        }
    }
}
