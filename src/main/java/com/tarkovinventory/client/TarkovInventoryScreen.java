package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkovinventory.ItemFootprint;
import com.tarkovinventory.MenuLayout;
import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.SlotKind;
import com.tarkovinventory.TarkovInventoryMenu;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import com.tarkovinventory.network.RotateCarriedPayload;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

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

    /** True when the health tab is active: the left block shows body parts. */
    private boolean healthView;
    @Nullable
    private BodyPart hoveredBodyPart;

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
        return MenuLayout.DESIGN_HEIGHT_STORAGE;
    }

    private void updateTransform() {
        float designHeight = this.designHeight();
        float scaleX = (this.width - 8.0F) / MenuLayout.DESIGN_WIDTH;
        float scaleY = (this.height - 8.0F) / designHeight;
        this.uiScale = Math.min(3.0F, Math.min(scaleX, scaleY));
        if (this.uiScale < 0.25F) {
            this.uiScale = 0.25F;
        }
        // The gear screen is anchored to the left edge of the window. The
        // strip to the right of the 520-wide canvas is reserved for the future
        // rig/backpack storage grids; the backdrop is extended to fill it.
        this.uiX = 0;
        this.uiY = Math.round((this.height - designHeight * this.uiScale) / 2.0F);
        this.leftPos = 0;
        this.topPos = 0;
    }

    /**
     * Right edge of the backdrop in design pixels. The backdrop spans from the
     * left canvas edge to the right edge of the window, leaving the reserved
     * rig/backpack area on a matching grey background.
     */
    private int backdropWidth() {
        return Math.max(MenuLayout.DESIGN_WIDTH,
                (int) Math.ceil((this.width - this.uiX) / this.uiScale));
    }

    /** Bottom edge of the backdrop in design pixels; spans to the window edge. */
    private int backdropHeight() {
        return Math.max(this.designHeight(),
                (int) Math.ceil((this.height - this.uiY) / this.uiScale));
    }

    /** Vertical centre of the character, centred in the extended left block. */
    private int modelCenterY() {
        return (27 + this.backdropHeight()) / 2;
    }

    private double designX(double mouseX) {
        return (mouseX - this.uiX) / this.uiScale;
    }

    /** Design x of the ESC button, docked to the right edge of the backdrop. */
    private int closeX() {
        return this.backdropWidth() - MenuLayout.CLOSE_W - 6;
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
        this.drawCharacter(graphics, designMouseX, designMouseY);
        this.drawBodyPartIndicators(graphics, designMouseX, designMouseY);
        this.drawFrames(graphics, hovered);
        this.drawHeaders(graphics, designMouseX, designMouseY);
        this.drawStorageGrid(graphics, designMouseX, designMouseY);
        if (this.healthView) this.drawBodyCondition(graphics);
        this.drawItems(graphics);
        this.drawHover(graphics, hovered);

        pose.popPose();
        if (this.hoveredBodyPart != null) {
            graphics.renderComponentTooltip(this.font, this.buildPartTooltip(this.hoveredBodyPart), mouseX, mouseY);
        }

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
        int height = this.backdropHeight();
        int width = this.backdropWidth();
        graphics.fillGradient(0, 20, width, height, 0xD9101214, 0xF0080A0C);
        // Both blocks run down to the bottom of the window.
        panel(graphics, 8, 27, 346, height - 27);
        panel(graphics, 358, 27, 206, height - 27);
    }

    private static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0xB0121518);
        outline(graphics, x, y, w, h, 0xFF292E33);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x33464D55);
    }

    private void drawTopBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int width = this.backdropWidth();
        graphics.fill(0, 0, width, MenuLayout.TOP_BAR_HEIGHT, TOP_BAR);
        graphics.fill(0, MenuLayout.TOP_BAR_HEIGHT - 1, width, MenuLayout.TOP_BAR_HEIGHT, TOP_BAR_LINE);

        boolean equipHovered = mouseY >= 4 && mouseY <= 15 && mouseX >= 14 && mouseX < 112;
        boolean healthHovered = mouseY >= 4 && mouseY <= 15 && mouseX >= 126 && mouseX < 220;
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.tab.equipment"),
                14, 6, !this.healthView ? ACCENT : equipHovered ? MUTED : DIM, 0.75F, false);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.tab.health"),
                126, 6, this.healthView ? ACCENT : healthHovered ? MUTED : DIM, 0.75F, false);
        graphics.fill(112, 5, 113, 15, 0x44FFFFFF);

        int closeX = this.closeX();
        boolean closeHovered = mouseX >= closeX && mouseX < closeX + MenuLayout.CLOSE_W
                && mouseY >= MenuLayout.CLOSE_Y && mouseY < MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H;
        graphics.fill(closeX, MenuLayout.CLOSE_Y,
                closeX + MenuLayout.CLOSE_W, MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H,
                closeHovered ? 0x33C6B283 : 0x22000000);
        outline(graphics, closeX, MenuLayout.CLOSE_Y, MenuLayout.CLOSE_W, MenuLayout.CLOSE_H,
                closeHovered ? ACCENT : FRAME_BORDER);
        drawScaledCenteredText(graphics, Component.literal("ESC"),
                closeX + MenuLayout.CLOSE_W / 2.0F, MenuLayout.CLOSE_Y + 3,
                closeHovered ? ACCENT : MUTED, 0.5F);
    }

    private void drawCharacter(GuiGraphics graphics, int mouseX, int mouseY) {
        PlayerPreview.renderLocalPlayer(graphics, MenuLayout.MODEL_CENTER_X, this.modelCenterY(),
                MenuLayout.MODEL_SCALE, mouseX, mouseY);
    }

    /**
     * Health view: body parts with their HP drawn around the character model,
     * Tarkov style. Only visible while the health tab is active.
     */
    private void drawBodyPartIndicators(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.healthView) {
            this.hoveredBodyPart = null;
            return;
        }
        BodyHealth body = this.bodyHealth();
        if (body == null) {
            this.hoveredBodyPart = null;
            return;
        }
        this.hoveredBodyPart = null;
        int yOffset = this.modelCenterY() - MenuLayout.MODEL_CENTER_Y;
        for (BodyPart part : BodyPart.values()) {
            int[] pos = partIndicatorPos(part);
            int x = pos[0];
            int y = pos[1] + yOffset;
            boolean hovered = mouseX >= x - 30 && mouseX < x + 30 && mouseY >= y - 8 && mouseY < y + 11;
            if (hovered) {
                this.hoveredBodyPart = part;
            }
            int color = bodyColor(body.ratio(part));
            drawScaledCenteredText(graphics, Component.translatable(part.shortKey()),
                    x, y - 8, hovered ? ACCENT : MUTED, 0.60F);
            graphics.fill(x - 20, y, x + 20, y + 4, 0xFF070809);
            graphics.fill(x - 19, y + 1, x - 19 + Math.round(38.0F * body.ratio(part)), y + 3, color);
            drawScaledCenteredText(graphics,
                    Component.literal(body.hpInt(part) + "/" + Math.round(part.maxHp())),
                    x, y + 6, color, 0.55F);
        }
    }

    private static int[] partIndicatorPos(BodyPart part) {
        return switch (part) {
            case HEAD -> new int[]{180, 92};
            case TORSO -> new int[]{180, 150};
            case LEFT_ARM -> new int[]{96, 168};
            case RIGHT_ARM -> new int[]{264, 168};
            case LEFT_LEG -> new int[]{146, 262};
            case RIGHT_LEG -> new int[]{214, 262};
        };
    }

    private List<Component> buildPartTooltip(BodyPart part) {
        List<Component> tooltip = new ArrayList<>();
        BodyHealth body = this.bodyHealth();
        tooltip.add(Component.translatable(part.translationKey()));
        if (body != null) {
            tooltip.add(Component.literal("HP: " + body.hpInt(part) + " / " + Math.round(part.maxHp())));
            for (BodyHealth.DebuffView debuff : body.activeDebuffs()) {
                if (debuff.part() == part) {
                    tooltip.add(Component.translatable(debuff.translationKey()));
                }
            }
        }
        return tooltip;
    }

    private static MenuLayout.Frame placementFrame(int slotIndex, ItemStack stack) {
        int cell = slotIndex - MenuLayout.INV_SLOT_INDEX;
        MenuLayout.Frame base = MenuLayout.storageFrame(cell);
        ItemFootprint size = ItemFootprint.of(stack);
        return new MenuLayout.Frame(base.x(), base.y(),
                size.width() * MenuLayout.STORAGE_STEP - 2,
                size.height() * MenuLayout.STORAGE_STEP - 2);
    }

    private void drawStorageGrid(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean unlocked = this.menu.isStorageUnlocked();
        for (int i = 0; i < MenuLayout.STORAGE_COLS * MenuLayout.STORAGE_ROWS; i++) {
            MenuLayout.Frame frame = MenuLayout.storageFrame(i);
            boolean covered = unlocked && this.menu.isCovered(MenuLayout.INV_SLOT_INDEX + i);
            int fill = !unlocked ? 0xFF090A0B : covered ? 0xFF14191D : FRAME_FILL;
            graphics.fill(frame.x(), frame.y(), frame.right(), frame.bottom(), 0xFF30353A);
            graphics.fill(frame.x() + 1, frame.y() + 1, frame.right() - 1, frame.bottom() - 1, fill);
            if (covered) {
                graphics.fill(frame.x() + 2, frame.y() + 2, frame.right() - 2, frame.y() + 3, 0x33464D55);
            }
        }
        ItemStack carried = this.menu.getCarried();
        Slot hovered = this.hoveredSlot;
        if (!carried.isEmpty() && hovered != null
                && TarkovInventoryMenu.kindFor(hovered.index) == SlotKind.PLAYER_INV) {
            int ignore = hovered.hasItem() ? hovered.index : -1;
            boolean valid = this.menu.canPlaceAt(hovered.index, carried, ignore);
            MenuLayout.Frame area = placementFrame(hovered.index, carried);
            outline(graphics, area.x() - 1, area.y() - 1, area.w() + 2, area.h() + 2,
                    valid ? 0xFF78A95A : 0xFFD05245);
            graphics.fill(area.x(), area.y(), area.right(), area.bottom(), valid ? 0x2878A95A : 0x28D05245);
        }
    }

    private void drawBodyCondition(GuiGraphics graphics) {
        BodyHealth body = this.bodyHealth();
        if (body == null) {
            return;
        }
        int x = 244;
        int y = 250;
        panel(graphics, x - 6, y - 10, 146, 104);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.body_condition"),
                x, y - 6, ACCENT, 0.70F, false);
        BodyPart[] parts = BodyPart.values();
        for (int i = 0; i < parts.length; i++) {
            BodyPart part = parts[i];
            int rowY = y + 8 + i * 12;
            int color = bodyColor(body.ratio(part));
            drawScaledText(graphics, Component.translatable(part.shortKey()), x, rowY, MUTED, 0.65F, false);
            graphics.fill(x + 44, rowY + 1, x + 102, rowY + 7, 0xFF070809);
            graphics.fill(x + 45, rowY + 2,
                    x + 45 + Math.round(56.0F * body.ratio(part)), rowY + 6, color);
            drawScaledText(graphics, Component.literal(body.hpInt(part) + "/" + Math.round(part.maxHp())),
                    x + 106, rowY, color, 0.60F, false);
        }
        int debuffs = body.activeDebuffs().size();
        Component status = debuffs == 0
                ? Component.translatable("gui.tarkovinventory.no_debuffs")
                : Component.translatable("gui.tarkovinventory.debuff_count", debuffs);
        drawScaledText(graphics, status, x, 390, debuffs == 0 ? GREEN : YELLOW, 0.65F, false);
    }

    private void drawFrames(GuiGraphics graphics, @Nullable Slot hovered) {
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive()) {
                continue;
            }
            SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
            if (kind == null || kind == SlotKind.PLAYER_INV) {
                continue;
            }
            if (!this.visibleInCurrentView(kind)) {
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
            if (!this.visibleInCurrentView(entry.getKey())) {
                continue;
            }
            MenuLayout.Frame frame = entry.getValue();
            int headerY = frame.y() + (this.inLeftBlock(entry.getKey()) ? this.layoutOffsetY() : 0);
            this.drawHeader(graphics, entry.getKey().labelKey(),
                    frame.x(), headerY - 10, frame.w(), mouseX, mouseY);
        }

        this.drawHeader(graphics, "gui.tarkovinventory.section.pockets",
                MenuLayout.POCKET_FRAME_X, MenuLayout.POCKET_FRAME_Y - 10,
                MenuLayout.POCKET_COLS * MenuLayout.POCKET_STEP - 2, mouseX, mouseY);
    }

    private void drawHeader(GuiGraphics graphics, String key, int x, int y, int width,
                            int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + 10;
        graphics.fill(x, y, x + width, y + 9, hovered ? 0xE01A1D20 : HEADER_BG);
        graphics.fill(x, y, x + width, y + 1, HEADER_LINE);
        graphics.fill(x, y + 9, x + width, y + 10, HEADER_LINE);
        drawScaledText(graphics, Component.translatable(key), x + 3, y + 2,
                hovered ? ACCENT : MUTED, 0.65F, false);
    }

    private void drawItems(GuiGraphics graphics) {
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive() || !slot.hasItem()) {
                continue;
            }
            SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
            if (!this.visibleInCurrentView(kind)) {
                continue;
            }
            MenuLayout.Frame frame = this.frameFor(slot);
            ItemStack stack = slot.getItem();

            float itemScale = Math.min(2.5F, Math.min(frame.w() - 8, frame.h() - 8) / 16.0F);
            float scaleX = itemScale;
            float scaleY = itemScale;
            int width = Math.round(16.0F * itemScale);
            int height = Math.round(16.0F * itemScale);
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
        if (!this.visibleInCurrentView(TarkovInventoryMenu.kindFor(hovered.index))) {
            return;
        }
        MenuLayout.Frame frame = this.frameFor(hovered);
        outline(graphics, frame.x() - 1, frame.y() - 1, frame.w() + 2, frame.h() + 2, ACCENT);
        graphics.fill(frame.x(), frame.y(), frame.right(), frame.bottom(), 0x14FFFFFF);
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

    /** Slots hidden from the screen: hotbar and grid are gone, gear hidden in health view. */
    private boolean visibleInCurrentView(@Nullable SlotKind kind) {
        if (kind == null) {
            return true;
        }
        // The hotbar and the player inventory grid are no longer part of the
        // screen; the right block is the storage area.
        if (kind == SlotKind.HOTBAR || kind == SlotKind.PLAYER_INV) {
            return false;
        }
        if (!this.healthView) {
            return true;
        }
        return switch (kind) {
            case HELMET, ARMOR, EARSET, ARMBAND, DOGTAG, WEAPON_PRIMARY, WEAPON_SECONDARY,
                 FACE_COVER, EYEWEAR, HOLSTER, MELEE -> false;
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
        MenuLayout.Frame frame = switch (kind) {
            case POCKET -> MenuLayout.pocketFrame(slot.index - MenuLayout.POCKET_SLOT_INDEX);
            case HOTBAR -> MenuLayout.hotbarFrame(slot.index - MenuLayout.HOTBAR_SLOT_INDEX);
            case PLAYER_INV -> slot.hasItem()
                    ? placementFrame(slot.index, slot.getItem())
                    : MenuLayout.storageFrame(slot.index - MenuLayout.INV_SLOT_INDEX);
            default -> MenuLayout.gearFrame(kind);
        };
        if (this.inLeftBlock(kind)) {
            return new MenuLayout.Frame(frame.x(), frame.y() + this.layoutOffsetY(), frame.w(), frame.h());
        }
        return frame;
    }

    /** Vertical shift of the gear slots around the centred character. */
    private int layoutOffsetY() {
        return this.modelCenterY() - MenuLayout.MODEL_CENTER_Y;
    }

    /** Gear belonging to the left block, which moves with the character. */
    private static boolean inLeftBlock(SlotKind kind) {
        return switch (kind) {
            case HELMET, ARMOR, EARSET, ARMBAND, DOGTAG, WEAPON_PRIMARY, WEAPON_SECONDARY,
                 FACE_COVER, EYEWEAR, HOLSTER, MELEE -> true;
            default -> false;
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
                if (!this.visibleInCurrentView(TarkovInventoryMenu.kindFor(slot.index))) {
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

    private static int bodyColor(float ratio) {
        if (ratio <= 0.0F) {
            return 0xFF802020;
        }
        if (ratio < 0.30F) {
            return RED;
        }
        if (ratio < 0.60F) {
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
        if (button == 0 && my >= 4 && my <= 15) {
            if (mx >= 14 && mx < 112) {
                this.healthView = false;
                return true;
            }
            if (mx >= 126 && mx < 220) {
                this.healthView = true;
                return true;
            }
        }
        if (button == 0 && mx >= this.closeX() && mx < this.closeX() + MenuLayout.CLOSE_W
                && my >= MenuLayout.CLOSE_Y && my < MenuLayout.CLOSE_Y + MenuLayout.CLOSE_H) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 82 && !this.menu.getCarried().isEmpty()) {
            ItemFootprint normal = ItemFootprint.withoutRotation(this.menu.getCarried());
            if (normal.width() != normal.height()) {
                ItemFootprint.toggle(this.menu.getCarried());
                PacketDistributor.sendToServer(new RotateCarriedPayload());
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
