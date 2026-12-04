package com.tarkovinventory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkovinventory.MenuLayout;
import com.tarkovinventory.ModAttachments;
import com.tarkovinventory.SlotKind;
import com.tarkovinventory.TarkovInventoryMenu;
import com.tarkovinventory.health.BodyHealth;
import com.tarkovinventory.health.BodyPart;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Tarkov-style gear screen. Everything is drawn procedurally (no textures),
 * on a 500 x 300 design canvas which is scaled to fit the current window.
 */
public class TarkovInventoryScreen extends AbstractContainerScreen<TarkovInventoryMenu> {
    // --- palette ---------------------------------------------------------------
    private static final int OVERLAY = 0xC4060709;
    private static final int PANEL = 0xE8111316;
    private static final int PANEL_GRADIENT_TOP = 0x2A000000;
    private static final int PANEL_GRADIENT_BOTTOM = 0x76000000;
    private static final int BORDER = 0xFF2C3036;
    private static final int BORDER_LIGHT = 0xFF474C54;
    private static final int SLOT_BORDER = 0xFF2A2E34;
    private static final int SLOT_FILL = 0xFF0C0E10;
    private static final int TEXT = 0xFFC9CDD2;
    private static final int MUTED = 0xFF7B8087;
    private static final int DIM = 0xFF545A61;
    private static final int ACCENT = 0xFFC6B283;
    private static final int ACCENT_DARK = 0xFF7E7150;
    private static final int RED = 0xFFD24545;
    private static final int GREEN = 0xFF8FAE72;
    private static final int BLUE = 0xFF7C9FBF;
    private static final int YELLOW = 0xFFE0C060;
    private static final int ORANGE = 0xFFFF9040;

    // --- header close button (design coords) ----------------------------------
    private static final int CLOSE_X = MenuLayout.HEADER_X + MenuLayout.HEADER_W - 62;
    private static final int CLOSE_Y = MenuLayout.HEADER_Y + 4;
    private static final int CLOSE_W = 56;
    private static final int CLOSE_H = 11;

    private float uiScale = 1.0F;
    private int uiX;
    private int uiY;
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

    private void updateTransform() {
        float scaleX = (this.width - 8.0F) / MenuLayout.DESIGN_WIDTH;
        float scaleY = (this.height - 8.0F) / MenuLayout.DESIGN_HEIGHT;
        this.uiScale = Math.min(1.0F, Math.min(scaleX, scaleY));
        if (this.uiScale < 0.25F) {
            this.uiScale = 0.25F;
        }
        this.uiX = Math.round((this.width - MenuLayout.DESIGN_WIDTH * this.uiScale) / 2.0F);
        this.uiY = Math.round((this.height - MenuLayout.DESIGN_HEIGHT * this.uiScale) / 2.0F);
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
        this.hoveredBodyPart = null;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(this.uiX, this.uiY, 0.0F);
        pose.scale(this.uiScale, this.uiScale, 1.0F);

        this.drawHeader(graphics, designMouseX, designMouseY);
        this.drawGearPanel(graphics, designMouseX, designMouseY);
        this.drawStoragePanel(graphics);
        this.drawSlotFrames(graphics, hovered);
        this.drawSlotItems(graphics);
        this.drawSlotLabels(graphics, hovered);
        this.drawHover(graphics, hovered);
        this.drawCharacterSummary(graphics);
        this.drawStats(graphics);
        this.drawHealthBar(graphics, designMouseX, designMouseY);

        pose.popPose();

        ItemStack carried = this.menu.getCarried();
        if (hovered != null && hovered.hasItem() && carried.isEmpty()) {
            graphics.renderTooltip(this.font, hovered.getItem(), mouseX, mouseY);
        }
        if (this.hoveredBodyPart != null) {
            this.renderBodyTooltip(graphics, mouseX, mouseY);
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

    private void drawHeader(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = MenuLayout.HEADER_X;
        int y = MenuLayout.HEADER_Y;
        int w = MenuLayout.HEADER_W;
        int h = MenuLayout.HEADER_H;

        drawPanel(graphics, x, y, w, h);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, ACCENT_DARK);

        // little accent block before the title
        graphics.fill(x + 7, y + 5, x + 9, y + h - 4, ACCENT);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.screen_title"),
                x + 13, y + 6, ACCENT, 0.75F, false);

        // decorative section tabs (the other pages are not implemented yet)
        Component[] tabs = {
                Component.translatable("gui.tarkovinventory.tab.health"),
                Component.translatable("gui.tarkovinventory.tab.skills"),
                Component.translatable("gui.tarkovinventory.tab.map"),
                Component.translatable("gui.tarkovinventory.tab.tasks")
        };
        int tabX = x + 115;
        for (Component tab : tabs) {
            drawScaledText(graphics, tab, tabX, y + 7, DIM, 0.5F, false);
            tabX += (int) (this.font.width(tab) * 0.5F) + 11;
            graphics.fill(tabX - 6, y + 7, tabX - 5, y + 12, 0x66FFFFFF);
        }

        // close button
        boolean hovered = mouseX >= CLOSE_X && mouseX < CLOSE_X + CLOSE_W
                && mouseY >= CLOSE_Y && mouseY < CLOSE_Y + CLOSE_H;
        graphics.fill(CLOSE_X, CLOSE_Y, CLOSE_X + CLOSE_W, CLOSE_Y + CLOSE_H,
                hovered ? 0x33C6B283 : 0x22000000);
        outline(graphics, CLOSE_X, CLOSE_Y, CLOSE_W, CLOSE_H, hovered ? ACCENT : BORDER);
        drawScaledCenteredText(graphics, Component.translatable("gui.tarkovinventory.back"),
                CLOSE_X + CLOSE_W / 2.0F, CLOSE_Y + 3, hovered ? ACCENT : MUTED, 0.5F);
    }

    private void drawGearPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = MenuLayout.LEFT_X;
        int y = MenuLayout.LEFT_Y;
        int w = MenuLayout.LEFT_W;
        int h = MenuLayout.LEFT_H;

        drawPanel(graphics, x, y, w, h);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.gear"),
                x + 6, y + 5, ACCENT_DARK, 0.5F, false);

        // backdrop for the character silhouette
        graphics.fillGradient(x + 46, y + 26, x + 146, y + h - 26,
                0x24000000, 0x64000000);
        graphics.fill(x + 46, y + 26, x + 146, y + 27, 0x302C3036);

        PlayerPreview.renderLocalPlayer(graphics, MenuLayout.MODEL_CENTER_X, MenuLayout.MODEL_CENTER_Y,
                MenuLayout.MODEL_SCALE, mouseX, mouseY);

        // thin frame corners around the model
        drawCorners(graphics, x + 44, y + 24, 104, h - 48, 10, 0x80C6B283);
    }

    private void drawStoragePanel(GuiGraphics graphics) {
        int x = MenuLayout.RIGHT_X;
        int y = MenuLayout.RIGHT_Y;
        int w = MenuLayout.RIGHT_W;
        int h = MenuLayout.RIGHT_H;
        drawPanel(graphics, x, y, w, h);

        drawSectionLabel(graphics, "gui.tarkovinventory.section.rig", 210, 39);
        drawSectionLabel(graphics, "gui.tarkovinventory.section.pockets", 338, 39);
        drawSectionLabel(graphics, "gui.tarkovinventory.section.container", 424, 39);
        drawSectionLabel(graphics, "gui.tarkovinventory.section.backpack", 210, 95);
        drawSectionLabel(graphics, "gui.tarkovinventory.section.inventory", 210, 169);
        drawSectionLabel(graphics, "gui.tarkovinventory.section.hotbar", 210, 235);

        // separators
        graphics.fill(x + 6, 90, x + w - 6, 91, 0x6630343A);
        graphics.fill(x + 6, 164, x + w - 6, 165, 0x6630343A);
        graphics.fill(x + 6, 232, x + w - 6, 233, 0x6630343A);
    }

    private void drawSlotFrames(GuiGraphics graphics, @Nullable Slot hovered) {
        for (Slot slot : this.menu.slots) {
            if (!slot.isActive()) {
                continue;
            }
            boolean isHovered = slot == hovered;
            int x = slot.x - 1;
            int y = slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, isHovered ? ACCENT : SLOT_BORDER);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
        }
    }

    private void drawSlotItems(GuiGraphics graphics) {
        for (Slot slot : this.menu.slots) {
            if (slot.isActive() && slot.hasItem()) {
                this.renderSlot(graphics, slot);
            }
        }
    }

    private void drawSlotLabels(GuiGraphics graphics, @Nullable Slot hovered) {
        for (Slot slot : this.menu.slots) {
            SlotKind kind = TarkovInventoryMenu.kindFor(slot.index);
            if (!isLabelledSlot(kind)) {
                continue;
            }
            drawScaledCenteredText(graphics, Component.translatable(kind.labelKey()),
                    slot.x + 8.0F, slot.y - 7.0F, slot == hovered ? ACCENT : MUTED, 0.5F);
        }
    }

    private static boolean isLabelledSlot(@Nullable SlotKind kind) {
        if (kind == null) {
            return false;
        }
        return switch (kind) {
            case HELMET, ARMOR, BODY_ARMOR, WEAPON_PRIMARY, WEAPON_SECONDARY, BACKPACK, RIG,
                 EARSET, FACE_COVER, EYEWEAR, HOLSTER, MELEE, ARMBAND, CONTAINER -> true;
            default -> false;
        };
    }

    private void drawHover(GuiGraphics graphics, @Nullable Slot hovered) {
        if (hovered != null) {
            graphics.fill(hovered.x, hovered.y, hovered.x + 16, hovered.y + 16, 0x33FFFFFF);
            outline(graphics, hovered.x - 1, hovered.y - 1, 18, 18, ACCENT);
        }
    }

    private void drawCharacterSummary(GuiGraphics graphics) {
        int x = 362;
        int y = 100;
        graphics.fill(x, y, 486, 164, 0x40000000);
        outline(graphics, x, y, 124, 64, 0x662C3036);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.loadout"), x + 6, y + 4, ACCENT_DARK, 0.5F, false);

        drawGearLine(graphics, "gui.tarkovinventory.slot.weapon_primary", this.menu.getSlot(3).getItem(), x + 6, y + 16);
        drawGearLine(graphics, "gui.tarkovinventory.slot.weapon_secondary", this.menu.getSlot(4).getItem(), x + 6, y + 28);
        drawGearLine(graphics, "gui.tarkovinventory.slot.backpack", this.menu.getSlot(5).getItem(), x + 6, y + 40);
        drawGearLine(graphics, "gui.tarkovinventory.slot.rig", this.menu.getSlot(6).getItem(), x + 6, y + 52);
    }

    private void drawGearLine(GuiGraphics graphics, String labelKey, ItemStack stack, int x, int y) {
        drawScaledText(graphics, Component.translatable(labelKey), x, y, DIM, 0.5F, false);
        Component name = stack.isEmpty() ? Component.literal("—") : stack.getHoverName();
        String fitted = this.fit(name.getString(), 150);
        drawScaledText(graphics, Component.literal(fitted), x + 52, y, stack.isEmpty() ? DIM : TEXT, 0.5F, false);
    }

    private void drawStats(GuiGraphics graphics) {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        BodyHealth body = this.bodyHealth();
        if (player == null || body == null) {
            return;
        }
        int x = 376;
        int y = 168;
        graphics.fill(x, y, 486, 266, 0x40000000);
        outline(graphics, x, y, 110, 98, 0x662C3036);
        drawScaledText(graphics, Component.translatable("gui.tarkovinventory.body_condition"),
                x + 6, y + 4, ACCENT_DARK, 0.45F, false);

        drawStatLine(graphics, "gui.tarkovinventory.total_hp",
                Math.round(body.totalHp()) + " / " + Math.round(BodyHealth.MAX_PART_HP * BodyPart.values().length),
                x + 6, y + 15, bodyColor(body.totalHp() / BodyPart.values().length));

        String pain = body.painLevel() == 0
                ? "—"
                : Component.translatable(painKey(body.painLevel())).getString();
        int painColor = body.painLevel() >= 3 ? RED : body.painLevel() == 2 ? ORANGE
                : body.painLevel() == 1 ? YELLOW : DIM;
        drawStatLine(graphics, "gui.tarkovinventory.pain", pain, x + 6, y + 26, painColor);

        int bleedCount = 0;
        int strongestBleed = 0;
        for (BodyPart part : BodyPart.values()) {
            if (body.bleedLevel(part) > 0) {
                bleedCount++;
                strongestBleed = Math.max(strongestBleed, body.bleedLevel(part));
            }
        }
        String bleed = bleedCount == 0
                ? "—"
                : bleedCount + " (" + Component.translatable(levelKey(strongestBleed)).getString() + ")";
        drawStatLine(graphics, "gui.tarkovinventory.bleeding", bleed, x + 6, y + 37,
                bleedCount == 0 ? DIM : RED);

        int fractures = 0;
        for (BodyPart part : BodyPart.values()) {
            if (body.isFractured(part)) {
                fractures++;
            }
        }
        drawStatLine(graphics, "gui.tarkovinventory.fractures",
                fractures == 0 ? "—" : Integer.toString(fractures), x + 6, y + 48,
                fractures == 0 ? DIM : ORANGE);

        String poison = body.poisonLevel() == 0
                ? "—"
                : Component.translatable(levelKey(body.poisonLevel())).getString();
        drawStatLine(graphics, "gui.tarkovinventory.poison", poison, x + 6, y + 59,
                body.poisonLevel() == 0 ? DIM : GREEN);

        String other = otherDebuffs(body);
        drawStatLine(graphics, "gui.tarkovinventory.other", this.fit(other, 50), x + 6, y + 70,
                other.equals("—") ? DIM : TEXT);

        drawStatLine(graphics, "gui.tarkovinventory.armor", Integer.toString(player.getArmorValue()),
                x + 6, y + 81, BLUE);
        drawStatLine(graphics, "gui.tarkovinventory.food", Integer.toString(player.getFoodData().getFoodLevel()),
                x + 6, y + 92, GREEN);
    }

    private void drawStatLine(GuiGraphics graphics, String labelKey, String value, int x, int y, int valueColor) {
        drawScaledText(graphics, Component.translatable(labelKey), x, y, DIM, 0.45F, false);
        drawScaledText(graphics, Component.literal(value), x + 58, y, valueColor, 0.45F, false);
    }

    private void drawHealthBar(GuiGraphics graphics, int mouseX, int mouseY) {
        BodyHealth body = this.bodyHealth();
        if (body == null) {
            return;
        }

        int x = MenuLayout.HEALTH_X;
        int y = MenuLayout.HEALTH_Y;
        int w = MenuLayout.HEALTH_W;
        int h = MenuLayout.HEALTH_H;
        drawPanel(graphics, x, y, w, h);

        BodyPart[] parts = BodyPart.values();
        int cellW = (w - 12) / parts.length;
        for (int i = 0; i < parts.length; i++) {
            BodyPart part = parts[i];
            int px = x + 6 + i * cellW;
            float hp = body.hp(part);
            int color = bodyColor(hp);

            drawScaledText(graphics, Component.translatable(part.shortKey()), px, y + 3, MUTED, 0.45F, false);
            drawScaledText(graphics, Component.literal(Integer.toString(Math.round(hp))),
                    px + 50, y + 3, color, 0.45F, false);

            int barY = y + 13;
            graphics.fill(px, barY, px + 68, barY + 4, 0xFF2A2E34);
            graphics.fill(px, barY,
                    px + (int) (68.0F * Mth.clamp(hp / BodyHealth.MAX_PART_HP, 0.0F, 1.0F)),
                    barY + 4, color);

            if (mouseX >= px && mouseX < px + 68 && mouseY >= y && mouseY < y + h) {
                this.hoveredBodyPart = part;
            }
        }
    }

    private void renderBodyTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        BodyHealth body = this.bodyHealth();
        if (body == null || this.hoveredBodyPart == null) {
            return;
        }
        BodyPart part = this.hoveredBodyPart;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(part.translationKey())
                .append(": " + Math.round(body.hp(part)) + " / " + Math.round(BodyHealth.MAX_PART_HP)));
        if (body.bleedLevel(part) > 0) {
            lines.add(Component.translatable(body.bleedLevel(part) >= 2
                    ? "debuff.tarkovinventory.bleeding_strong"
                    : "debuff.tarkovinventory.bleeding_weak"));
        }
        if (body.isFractured(part)) {
            lines.add(Component.translatable("debuff.tarkovinventory.fracture"));
        }
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    @Nullable
    private BodyHealth bodyHealth() {
        return this.minecraft == null || this.minecraft.player == null
                ? null
                : this.minecraft.player.getData(ModAttachments.BODY_HEALTH);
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

    private static String painKey(int level) {
        return switch (level) {
            case 3 -> "debuff.tarkovinventory.pain_strong";
            case 2 -> "debuff.tarkovinventory.pain_medium";
            default -> "debuff.tarkovinventory.pain_weak";
        };
    }

    private static String levelKey(int level) {
        return level >= 2 ? "gui.tarkovinventory.level_strong" : "gui.tarkovinventory.level_weak";
    }

    private static String otherDebuffs(BodyHealth body) {
        List<String> names = new ArrayList<>();
        if (body.blindnessTicks() > 0) {
            names.add(Component.translatable("debuff.tarkovinventory.blindness").getString());
        }
        if (body.tremorTicks() > 0) {
            names.add(Component.translatable("debuff.tarkovinventory.tremor").getString());
        }
        if (body.tunnelTicks() > 0) {
            names.add(Component.translatable("debuff.tarkovinventory.tunnel_syndrome").getString());
        }
        return names.isEmpty() ? "—" : String.join(", ", names);
    }

    // ==========================================================================
    // Helpers
    // ==========================================================================

    private void drawSectionLabel(GuiGraphics graphics, String key, int x, int y) {
        drawScaledText(graphics, Component.translatable(key), x, y, MUTED, 0.5F, false);
        int width = (int) (this.font.width(Component.translatable(key)) * 0.5F);
        graphics.fill(x, y + 6, x + width, y + 7, 0x402C3036);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, PANEL_GRADIENT_TOP, PANEL_GRADIENT_BOTTOM);
        graphics.fill(x, y, x + w, y + 1, BORDER_LIGHT);
        graphics.fill(x, y + h - 1, x + w, y + h, BORDER);
        graphics.fill(x, y, x + 1, y + h, BORDER);
        graphics.fill(x + w - 1, y, x + w, y + h, BORDER);
    }

    private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static void drawCorners(GuiGraphics graphics, int x, int y, int w, int h, int length, int color) {
        graphics.fill(x, y, x + length, y + 1, color);
        graphics.fill(x, y, x + 1, y + length, color);
        graphics.fill(x + w - length, y, x + w, y + 1, color);
        graphics.fill(x + w - 1, y, x + w, y + length, color);
        graphics.fill(x, y + h - 1, x + length, y + h, color);
        graphics.fill(x, y + h - length, x + 1, y + h, color);
        graphics.fill(x + w - length, y + h - 1, x + w, y + h, color);
        graphics.fill(x + w - 1, y + h - length, x + w, y + h, color);
    }

    private void drawScaledText(GuiGraphics graphics, Component text, float x, float y, int color, float scale, boolean shadow) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, color, shadow);
        pose.popPose();
    }

    private void drawScaledCenteredText(GuiGraphics graphics, Component text, float centerX, float y, int color, float scale) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, -this.font.width(text) / 2, 0, color, false);
        pose.popPose();
    }

    private String fit(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth * 2) {
            return text;
        }
        String result = text;
        while (!result.isEmpty() && this.font.width(result + "…") > maxWidth * 2) {
            result = result.substring(0, result.length() - 1);
        }
        return result + "…";
    }

    @Nullable
    private Slot slotAt(double mouseX, double mouseY) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        for (Slot slot : this.menu.slots) {
            if (slot.isActive() && mx >= slot.x - 1 && mx < slot.x + 17 && my >= slot.y - 1 && my < slot.y + 17) {
                return slot;
            }
        }
        return null;
    }

    // ==========================================================================
    // Input
    // ==========================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        if (button == 0 && mx >= CLOSE_X && mx < CLOSE_X + CLOSE_W
                && my >= CLOSE_Y && my < CLOSE_Y + CLOSE_H) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        return mx >= x - 1 && mx < x + width + 1 && my >= y - 1 && my < y + height + 1;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        double mx = this.designX(mouseX);
        double my = this.designY(mouseY);
        return mx < 0 || my < 0 || mx >= MenuLayout.DESIGN_WIDTH || my >= MenuLayout.DESIGN_HEIGHT;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
