package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkovinventory.MenuLayout;
import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.SlotKind;
import com.tarkovinventory.TarkovInventoryMenu;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tarkov-style gear screen. The whole interface is drawn procedurally on a
 * 520 x 340 design canvas (410 tall when the storage grid is unlocked) and
 * scaled to the window.
 *
 * <p>Layout mirrors the Tarkov inventory: earpiece, armband, dogtag and
 * weapons on the left; headwear and body armour around the character in the
 * centre; face cover, eyewear, holster and sheath in the third column; and
 * tactical rig, pockets, backpack and pouch on the right.</p>
 */
public class TarkovInventoryScreen extends AbstractContainerScreen<TarkovInventoryMenu> {
    // --- palette ---------------------------------------------------------------
    private static final int OVERLAY = 0xE808090B;
    private static final int TOP_BAR = 0xF00B0C0D;
    private static final int TOP_BAR_LINE = 0xFF26292D;
    private static final int FRAME_BORDER = 0xFF2A2D31;
    private static final int FRAME_BORDER_HOVER = 0xFFC6B283;
    private static final int FRAME_FILL = 0xFF0B0D0F;
    private static final int FRAME_FILL_FILLED = 0xFF101214;
    private static final int FRAME_FILL_HOVER = 0xFF16191C;
    private static final int HEADER_BG = 0xE0141618;
    private static final int HEADER_LINE = 0xFF23262A;
    private static final int TEXT = 0xFFC9CDD2;
    private static final int MUTED = 0xFF8A9097;
    private static final int DIM = 0xFF5A6067;
    private static final int ACCENT = 0xFFC6B283;
    private static final int ACCENT_DARK = 0xFF8A7B57;
    private static final int GREEN = 0xFF6E9C4E;
    private static final int YELLOW = 0xFFD8B84A;
    private static final int RED = 0xFFC0392B;

    private static final int GHOST = 0x18FFFFFF;
    private static final int GHOST_DETAIL = 0x10FFFFFF;

    private float uiScale = 1.0F;
    private int uiX;
    private int uiY;

    public TarkovInventoryScreen(TarkovInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = MenuLayout.DESIGN_WIDTH;
        this.imageHeight = MenuLayout.DESIGN_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        this.updateTransform();
    }

    private int designHeight() {
        return this.menu.isStorageUnlocked()
                ? MenuLayout.DESIGN_HEIGHT_STORAGE
                : MenuLayout.DESIGN_HEIGHT;
    }

    private void updateTransform() {
        float designHeight = this.designHeight();
        float scaleX = (this.width - 8.0F) / MenuLayout.DESIGN_WIDTH;
        float scaleY = (this.height - 8.0F) / designHeight;
        this.uiScale = Math.min(3.0F, Math.min(scaleX, scaleY));
        if (this.uiScale < 0.25F) {
            this.uiScale = 0.25F;
        }
        this.uiX = Math.round((this.width - MenuLayout.DESIGN_WIDTH * this.uiScale) / 2.0F);
        this.uiY = Math.round((this.height - designHeight * this.uiScale) / 2.0F);
        this.leftPos = 0;
        this.topPos = 0;
    }

    private double designX(double mouseX) {
        return (mouseX - this.uiX) / this.uiScale;
    }

    private double designY(double mouseY) {
        return (mouseY - this.uiY) / this.uiScale;
    }

    // ==========================================================================
    // Rendering
    // ==========================================================================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.updateTransform();
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int designMouseX = (int) this.designX(mouseX);
        int designMouseY = (int) this.designY(mouseY);

        Slot hovered = this.slotAt(mouseX, mouseY);
        this.hoveredSlot = hovered;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(this.uiX, this.uiY, 0.0F);
        pose.scale(this.uiScale, this.uiScale, 1.0F);

        this.drawBackdrop(graphics);
        this.drawTopBar(graphics, designMouseX, designMouseY);
        this.drawCharacter(graphics);
        this.drawFrames(graphics, hovered);
        this.drawHeaders(graphics, designMouseX, designMouseY);
        this.drawItems(graphics);
        this.drawHover(graphics, hovered);
        this.drawLockedStorageHint(graphics);

        pose.popPose();

        ItemStack carried = this.menu.getCarried();
        if (hovered != null && hovered.hasItem() && carried.isEmpty()) {
            graphics.renderTooltip(this.font, hovered.getItem(), mouseX, mouseY);
        }
        if (!carried.isEmpty()) {
            graphics.renderItem(carried, mouseX - 8, mouseY - 8);
            graphics.renderItemDecorations(this.font, carried, mouseX - 8, mouseY - 8);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBlurredBackground(partialTick);
        graphics.fill(0, 0, this.width, this.height, OVERLAY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Everything is drawn in render().
    }

    private void drawBackdrop(GuiGraphics graphics) {
        int height = this.designHeight();
        int width = MenuLayout.DESIGN_WIDTH;
        graphics.fillGradient(0, 0, width, 64, 0x66000000, 0x00000000);
        graphics.fillGradient(0, height - 80, width, height, 0x00000000, 0x99000000);
        graphics.fill(0, 0, 24, height, 0x44000000);
        graphics.fill(width - 24, 0, width, height, 0x44000000);

        // Faint scanline texture, very subtle.
        for (int y = MenuLayout.TOP_BAR_HEIGHT + 4; y < height; y += 4) {
            graphics.fill(0, y, width, y + 1, 0x05000000);
        }
    }

    private void drawTopBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int width = MenuLayout.DESIGN_WIDTH;
        graphics.fill(0, 0, width, MenuLayout.TOP_BAR_HEIGHT, TOP_BAR);
        graphics.fill(0, MenuLayout.TOP_BAR_HEIGHT - 1, width, MenuLayout.TOP_BAR_HEIGHT, TOP_BAR_LINE);

        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.tab.equipment"),
                14, 6, ACCENT, 0.75F, false);

        String[] tabs = {"health", "skills", "map", "tasks"};
        int tabX = 118;
        for (String tab : tabs) {
            Component label = Component.translatable("gui.tarkovinventory.tab." + tab);
            drawScaledText(graphics, label, tabX, 7, DIM, 0.5F, false);
            tabX += (int) (this.font.width(label) * 0.5F) + 15;
            graphics.fill(tabX - 7, 6, tabX - 6, 13, 0x33FFFFFF);
        }

        BodyHealth body = this.bodyHealth();
        if (body != null) {
            int max = Math.round(BodyHealth.MAX_PART_HP * BodyPart.values().length);
            int hp = Math.round(body.totalHp());
            int color = bodyColor(body.totalHp() / BodyPart.values().length);
            drawScaledText(graphics, Component.literal("HP"), 372, 7, DIM, 0.5F, false);
            drawScaledText(graphics, Component.literal(hp + "/" + max), 385, 7, color, 0.5F, false);
        }

        boolean closeHovered = mouseX >= MenuLayout.CLOSE_X && mouseX < MenuLayout.CLOSE_X + MenuLayout.CLOSE_W
                && mouseY >= MenuLayout.CLOSE_Y && mouseY < MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H;
        graphics.fill(MenuLayout.CLOSE_X, MenuLayout.CLOSE_Y,
                MenuLayout.CLOSE_X + MenuLayout.CLOSE_W, MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H,
                closeHovered ? 0x33C6B283 : 0x22000000);
        outline(graphics, MenuLayout.CLOSE_X, MenuLayout.CLOSE_Y, MenuLayout.CLOSE_W, MenuLayout.CLOSE_H,
                closeHovered ? ACCENT : FRAME_BORDER);
        drawScaledCenteredText(graphics, Component.literal("ESC"),
                MenuLayout.CLOSE_X + MenuLayout.CLOSE_W / 2.0F, MenuLayout.CLOSE_Y + 3,
                closeHovered ? ACCENT : MUTED, 0.5F);
    }

    private void drawCharacter(GuiGraphics graphics) {
        PlayerPreview.renderLocalPlayer(graphics, MenuLayout.MODEL_CENTER_X, MenuLayout.MODEL_CENTER_Y,
                MenuLayout.MODEL_SCALE, MenuLayout.MODEL_CENTER_X, MenuLayout.MODEL_CENTER_Y);
        // Mute the model into a dark Tarkov-style silhouette. The rectangle stops
        // before the helmet/armour column so it never dims those cells.
        graphics.fill(130, MenuLayout.TOP_BAR_HEIGHT + 4,
                226, this.designHeight() - 24, 0x880A0B0C);
    }

    private void drawFrames(GuiGraphics graphics, @Nullable Slot hovered) {
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive()) {
                continue;
            }
            SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
            if (kind == null) {
                continue;
            }
            MenuLayout.Frame frame = this.frameFor(slot);
            boolean isHovered = slot == hovered;
            this.drawFrame(graphics, frame, isHovered, slot.hasItem());
            if (!slot.hasItem()) {
                this.drawHatch(graphics, frame);
                if (isGearKind(kind)) {
                    this.drawGhostIcon(graphics, kind, frame);
                }
            }
        }
    }

    private void drawFrame(GuiGraphics graphics, MenuLayout.Frame frame, boolean hovered, boolean filled) {
        graphics.fill(frame.x(), frame.y(), frame.right(), frame.bottom(),
                hovered ? FRAME_BORDER_HOVER : FRAME_BORDER);
        graphics.fill(frame.x() + 1, frame.y() + 1, frame.right() - 1, frame.bottom() - 1,
                hovered ? FRAME_FILL_HOVER : filled ? FRAME_FILL_FILLED : FRAME_FILL);
        graphics.fill(frame.x() + 1, frame.y() + 1, frame.right() - 1, frame.y() + 2, 0x18FFFFFF);
        graphics.fill(frame.x() + 1, frame.bottom() - 2, frame.right() - 1, frame.bottom() - 1, 0x33000000);
    }

    /**
     * Diagonal hatching in empty cells, drawn procedurally so the interface
     * needs no GUI texture atlas.
     */
    private void drawHatch(GuiGraphics graphics, MenuLayout.Frame frame) {
        int left = frame.x() + 2;
        int right = frame.right() - 2;
        int top = frame.y() + 2;
        int bottom = frame.bottom() - 2;
        for (int y = top; y < bottom; y++) {
            int offset = (y - top) % 8;
            for (int x = left + offset; x < right; x += 8) {
                graphics.fill(x, y, Math.min(x + 1, right), y + 1, 0x0EFFFFFF);
            }
        }
    }

    private void drawHeaders(GuiGraphics graphics, int mouseX, int mouseY) {
        Map<SlotKind, MenuLayout.Frame> headers = new LinkedHashMap<>();
        headers.put(SlotKind.HELMET, MenuLayout.HEADWEAR_FRAME);
        headers.put(SlotKind.ARMOR, MenuLayout.BODY_ARMOR_FRAME);
        headers.put(SlotKind.EARSET, MenuLayout.EARPIECE_FRAME);
        headers.put(SlotKind.FACE_COVER, MenuLayout.FACE_FRAME);
        headers.put(SlotKind.EYEWEAR, MenuLayout.EYES_FRAME);
        headers.put(SlotKind.ARMBAND, MenuLayout.ARMBAND_FRAME);
        headers.put(SlotKind.DOGTAG, MenuLayout.DOGTAG_FRAME);
        headers.put(SlotKind.WEAPON_PRIMARY, MenuLayout.WEAPON1_FRAME);
        headers.put(SlotKind.WEAPON_SECONDARY, MenuLayout.WEAPON2_FRAME);
        headers.put(SlotKind.HOLSTER, MenuLayout.HOLSTER_FRAME);
        headers.put(SlotKind.MELEE, MenuLayout.MELEE_FRAME);
        headers.put(SlotKind.RIG, MenuLayout.RIG_FRAME);
        headers.put(SlotKind.BACKPACK, MenuLayout.BACKPACK_FRAME);
        headers.put(SlotKind.CONTAINER, MenuLayout.CONTAINER_FRAME);

        for (Map.Entry<SlotKind, MenuLayout.Frame> entry : headers.entrySet()) {
            MenuLayout.Frame frame = entry.getValue();
            this.drawHeader(graphics, entry.getKey().labelKey(),
                    frame.x(), frame.y() - 10, frame.w(), mouseX, mouseY);
        }

        this.drawHeader(graphics, "gui.tarkovinventory.section.pockets",
                MenuLayout.POCKET_FRAME_X, MenuLayout.POCKET_FRAME_Y - 10,
                MenuLayout.POCKET_COLS * MenuLayout.POCKET_STEP - 2, mouseX, mouseY);
        this.drawHeader(graphics, "gui.tarkovinventory.section.hotbar",
                MenuLayout.HOTBAR_FRAME_X, MenuLayout.HOTBAR_HEADER_Y,
                MenuLayout.HOTBAR_COLS * MenuLayout.HOTBAR_STEP - 2, mouseX, mouseY);

        if (this.menu.isStorageUnlocked()) {
            this.drawHeader(graphics, "gui.tarkovinventory.section.inventory",
                    MenuLayout.STORAGE_FRAME_X, MenuLayout.STORAGE_HEADER_Y,
                    MenuLayout.STORAGE_COLS * MenuLayout.STORAGE_STEP - 2, mouseX, mouseY);
        }
    }

    private void drawHeader(GuiGraphics graphics, String key, int x, int y, int width,
                            int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + 10;
        graphics.fill(x, y, x + width, y + 9, hovered ? 0xE01A1D20 : HEADER_BG);
        graphics.fill(x, y, x + width, y + 1, HEADER_LINE);
        graphics.fill(x, y + 9, x + width, y + 10, HEADER_LINE);
        drawScaledText(graphics, Component.translatable(key), x + 3, y + 2,
                hovered ? ACCENT : MUTED, 0.5F, false);
        drawScaledText(graphics, Component.literal(">"), x + width - 6, y + 2,
                hovered ? ACCENT : DIM, 0.5F, false);
    }

    private void drawItems(GuiGraphics graphics) {
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive() || !slot.hasItem()) {
                continue;
            }
            SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
            MenuLayout.Frame frame = this.frameFor(slot);
            ItemStack stack = slot.getItem();

            float scaleX = itemScaleX(kind);
            float scaleY = itemScaleY(kind);
            int width = Math.round(16.0F * scaleX);
            int height = Math.round(16.0F * scaleY);
            int x = frame.x() + (frame.w() - width) / 2;
            int y = frame.y() + (frame.h() - height) / 2;

            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0F);
            pose.scale(scaleX, scaleY, 1.0F);
            graphics.renderItem(stack, 0, 0);
            pose.popPose();

            if (stack.getCount() > 1) {
                String count = Integer.toString(stack.getCount());
                graphics.drawString(this.font, count,
                        frame.right() - this.font.width(count) - 2, frame.bottom() - 9,
                        0xFFFFFFFF, true);
            }

            if (stack.isDamaged() && stack.getMaxDamage() > 0) {
                float ratio = 1.0F - (float) stack.getDamageValue() / (float) stack.getMaxDamage();
                int barWidth = frame.w() - 6;
                int barX = frame.x() + 3;
                int barY = frame.bottom() - 3;
                int color = ratio > 0.5F ? GREEN : ratio > 0.25F ? YELLOW : RED;
                graphics.fill(barX, barY, barX + barWidth, barY + 2, 0xFF000000);
                graphics.fill(barX, barY, barX + Math.round(barWidth * ratio), barY + 2, color);
            }
        }
    }

    private void drawHover(GuiGraphics graphics, @Nullable Slot hovered) {
        if (hovered == null) {
            return;
        }
        MenuLayout.Frame frame = this.frameFor(hovered);
        outline(graphics, frame.x() - 1, frame.y() - 1, frame.w() + 2, frame.h() + 2, ACCENT);
        graphics.fill(frame.x(), frame.y(), frame.right(), frame.bottom(), 0x14FFFFFF);
    }

    private void drawLockedStorageHint(GuiGraphics graphics) {
        if (this.menu.isStorageUnlocked()) {
            return;
        }
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.storage_locked"),
                MenuLayout.POCKET_FRAME_X, 280, DIM, 0.45F, false);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.storage_hint"),
                MenuLayout.POCKET_FRAME_X, 289, DIM, 0.4F, false);
    }

    // ==========================================================================
    // Ghost silhouettes for empty equipment cells
    // ==========================================================================

    private static void drawGhostIcon(GuiGraphics graphics, SlotKind kind, MenuLayout.Frame frame) {
        int cx = frame.x() + frame.w() / 2;
        int cy = frame.y() + frame.h() / 2;
        switch (kind) {
            case WEAPON_PRIMARY, WEAPON_SECONDARY -> {
                int x = frame.x() + 12;
                int y = cy - 3;
                int length = frame.w() - 24;
                ghost(graphics, x, y, length, 4, GHOST);
                ghost(graphics, x, y + 4, length / 3, 3, GHOST_DETAIL);
                ghost(graphics, x + length / 3, y + 4, 8, 8, GHOST);
                ghost(graphics, x + length / 2, y + 4, 5, 6, GHOST_DETAIL);
                ghost(graphics, x + length - 10, y - 2, 10, 2, GHOST);
            }
            case HELMET -> {
                ghost(graphics, cx - 10, cy - 10, 20, 18, GHOST);
                ghost(graphics, cx - 13, cy + 8, 26, 4, GHOST);
                ghost(graphics, cx - 7, cy - 6, 14, 2, GHOST_DETAIL);
            }
            case ARMOR -> {
                int w = frame.w() - 18;
                int h = frame.h() - 26;
                int x = frame.x() + 9;
                int y = frame.y() + 14;
                ghost(graphics, x, y, w, h, GHOST);
                ghost(graphics, x - 6, y, 6, h / 3, GHOST);
                ghost(graphics, x + w, y, 6, h / 3, GHOST);
                ghost(graphics, cx - 3, y + 5, 6, h - 14, GHOST_DETAIL);
                ghost(graphics, x + 5, y + h / 2, w - 10, 3, GHOST_DETAIL);
            }
            case EARSET -> {
                ghost(graphics, cx - 11, cy - 10, 3, 20, GHOST);
                ghost(graphics, cx + 8, cy - 10, 3, 20, GHOST);
                ghost(graphics, cx - 11, cy - 12, 22, 3, GHOST);
                ghost(graphics, cx - 12, cy + 6, 6, 8, GHOST);
                ghost(graphics, cx + 6, cy + 6, 6, 8, GHOST);
            }
            case FACE_COVER -> {
                ghost(graphics, cx - 9, cy - 8, 18, 16, GHOST);
                ghost(graphics, cx - 6, cy - 4, 4, 3, GHOST_DETAIL);
                ghost(graphics, cx + 2, cy - 4, 4, 3, GHOST_DETAIL);
                ghost(graphics, cx - 4, cy + 4, 8, 2, GHOST_DETAIL);
            }
            case EYEWEAR -> {
                ghost(graphics, cx - 13, cy - 4, 11, 8, GHOST);
                ghost(graphics, cx + 2, cy - 4, 11, 8, GHOST);
                ghost(graphics, cx - 2, cy - 1, 4, 2, GHOST);
            }
            case ARMBAND -> ghost(graphics, frame.x() + 10, cy - 4, frame.w() - 20, 8, GHOST);
            case DOGTAG -> {
                ghost(graphics, cx - 6, frame.y() + 6, 12, 16, GHOST);
                ghost(graphics, cx - 2, frame.y() + 10, 4, 8, GHOST_DETAIL);
            }
            case HOLSTER -> {
                int x = frame.x() + 12;
                int y = cy - 6;
                ghost(graphics, x, y, 24, 6, GHOST);
                ghost(graphics, x + 4, y + 6, 6, 8, GHOST);
                ghost(graphics, x + 22, y + 2, 6, 3, GHOST_DETAIL);
            }
            case MELEE -> {
                int x = frame.x() + 10;
                ghost(graphics, x, cy - 2, 24, 4, GHOST);
                ghost(graphics, x + 24, cy - 1, 8, 6, GHOST_DETAIL);
            }
            case RIG -> {
                int w = frame.w() - 16;
                int h = frame.h() - 20;
                int x = frame.x() + 8;
                int y = frame.y() + 10;
                ghost(graphics, x, y, w, h, GHOST);
                ghost(graphics, x + 4, y + h / 2, w / 3, 6, GHOST_DETAIL);
                ghost(graphics, x + w / 2 - 4, y + h / 2, w / 3, 6, GHOST_DETAIL);
            }
            case BACKPACK -> {
                int w = frame.w() - 18;
                int h = frame.h() - 18;
                int x = frame.x() + 9;
                int y = frame.y() + 9;
                ghost(graphics, x, y, w, h, GHOST);
                ghost(graphics, x + 4, y + 4, w - 8, h / 3, GHOST_DETAIL);
                ghost(graphics, cx - 4, y + 2, 8, 4, GHOST_DETAIL);
            }
            case CONTAINER -> {
                int w = frame.w() - 18;
                int h = frame.h() - 14;
                int x = frame.x() + 9;
                int y = frame.y() + 8;
                ghost(graphics, x, y, w, h, GHOST);
                ghost(graphics, x, y, w, 4, GHOST_DETAIL);
                ghost(graphics, cx - 3, y + 6, 6, 4, GHOST_DETAIL);
            }
            default -> {
            }
        }
    }

    private static void ghost(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        if (width > 0 && height > 0) {
            graphics.fill(x, y, x + width, y + height, color);
        }
    }

    private static boolean isGearKind(SlotKind kind) {
        return switch (kind) {
            case POCKET, PLAYER_INV, HOTBAR, RIG_STORAGE, BACKPACK_STORAGE, CONTAINER_STORAGE -> false;
            default -> true;
        };
    }

    private static float itemScaleX(@Nullable SlotKind kind) {
        if (kind == null) {
            return 1.0F;
        }
        return switch (kind) {
            case WEAPON_PRIMARY, WEAPON_SECONDARY -> 3.0F;
            case ARMOR -> 2.5F;
            case HELMET, BACKPACK, RIG, CONTAINER, FACE_COVER -> 2.0F;
            case HOLSTER, MELEE, EYEWEAR, ARMBAND, DOGTAG, EARSET -> 1.5F;
            default -> 1.0F;
        };
    }

    private static float itemScaleY(@Nullable SlotKind kind) {
        if (kind == null) {
            return 1.0F;
        }
        return switch (kind) {
            case WEAPON_PRIMARY, WEAPON_SECONDARY -> 2.0F;
            case ARMOR -> 3.0F;
            case HELMET, BACKPACK, RIG, CONTAINER, FACE_COVER -> 2.0F;
            case HOLSTER, MELEE, EYEWEAR, ARMBAND, DOGTAG, EARSET -> 1.5F;
            default -> 1.0F;
        };
    }

    // ==========================================================================
    // Layout helpers
    // ==========================================================================

    private MenuLayout.Frame frameFor(Slot slot) {
        SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
        if (kind == null) {
            return new MenuLayout.Frame(slot.x - 1, slot.y - 1, 18, 18);
        }
        return switch (kind) {
            case POCKET -> MenuLayout.pocketFrame(slot.index - MenuLayout.POCKET_SLOT_INDEX);
            case HOTBAR -> MenuLayout.hotbarFrame(slot.index - MenuLayout.HOTBAR_SLOT_INDEX);
            case PLAYER_INV -> MenuLayout.storageFrame(slot.index - MenuLayout.INV_SLOT_INDEX);
            default -> MenuLayout.gearFrame(kind);
        };
    }

    @Nullable
    private Slot slotAt(double mouseX, double mouseY) {
        for (Slot slot : this.menu.slots) {
            if (slot.isActive() && this.isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                return slot;
            }
        }
        return null;
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        for (Slot slot : this.menu.slots) {
            if (slot.x == x && slot.y == y) {
                if (!slot.isActive()) {
                    return false;
                }
                MenuLayout.Frame frame = this.frameFor(slot);
                return mx >= frame.x() && mx < frame.right()
                        && my >= frame.y() && my < frame.bottom();
            }
        }
        return mx >= x - 1 && mx < x + width + 1 && my >= y - 1 && my < y + height + 1;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        return mx < 0 || my < 0 || mx >= MenuLayout.DESIGN_WIDTH || my >= this.designHeight();
    }

    // ==========================================================================
    // Text helpers
    // ==========================================================================

    private void drawScaledText(GuiGraphics graphics, Component text, float x, float y,
                                int color, float scale, boolean shadow) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, color, shadow);
        pose.popPose();
    }

    private void drawScaledCenteredText(GuiGraphics graphics, Component text, float centerX, float y,
                                        int color, float scale) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, -this.font.width(text) / 2, 0, color, false);
        pose.popPose();
    }

    private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Nullable
    private BodyHealth bodyHealth() {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        return player == null ? null : player.getData(ModAttachments.BODY_HEALTH);
    }

    private static int bodyColor(float hp) {
        if (hp <= 0.0F) {
            return 0xFF802020;
        }
        if (hp < 30.0F) {
            return RED;
        }
        if (hp < 60.0F) {
            return YELLOW;
        }
        return GREEN;
    }

    // ==========================================================================
    // Input
    // ==========================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        if (button == 0 && mx >= MenuLayout.CLOSE_X && mx < MenuLayout.CLOSE_X + MenuLayout.CLOSE_W
                && my >= MenuLayout.CLOSE_Y && my < MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
