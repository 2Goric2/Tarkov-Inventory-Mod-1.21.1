package com.tarkovinventory;

import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class TarkovInventoryMenu extends AbstractContainerMenu {
    private final Inventory playerInventory;
    private final EquipmentInventory equipment;

    public TarkovInventoryMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.TARKOV_INVENTORY.get(), containerId);
        this.playerInventory = playerInventory;
        this.equipment = ModAttachments.get(playerInventory.player);

        this.addSlots();
    }

    private void addSlots() {
        // 0: helmet, 1: body armor / chestplate (vanilla armor inventory)
        this.addSlot(new ArmorGearSlot(this.playerInventory, 39, EquipmentSlot.HEAD,
                MenuLayout.HELMET_X, MenuLayout.HELMET_Y));
        this.addSlot(new ArmorGearSlot(this.playerInventory, 38, EquipmentSlot.CHEST,
                MenuLayout.ARMOR_X, MenuLayout.ARMOR_Y));

        // 2..13: gear slots backed by the attachment
        int menuIndex = MenuLayout.EQUIP_SLOT_INDEX;
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 0, SlotKind.BODY_ARMOR,
                MenuLayout.BODY_ARMOR_X, MenuLayout.BODY_ARMOR_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 1, SlotKind.WEAPON_PRIMARY,
                MenuLayout.WEAPON1_X, MenuLayout.WEAPON1_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 2, SlotKind.WEAPON_SECONDARY,
                MenuLayout.WEAPON2_X, MenuLayout.WEAPON2_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 3, SlotKind.BACKPACK,
                MenuLayout.BACKPACK_X, MenuLayout.BACKPACK_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 4, SlotKind.RIG,
                MenuLayout.RIG_X, MenuLayout.RIG_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 5, SlotKind.EARSET,
                MenuLayout.EARSET_X, MenuLayout.EARSET_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 6, SlotKind.FACE_COVER,
                MenuLayout.FACE_X, MenuLayout.FACE_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 7, SlotKind.EYEWEAR,
                MenuLayout.EYES_X, MenuLayout.EYES_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 8, SlotKind.HOLSTER,
                MenuLayout.HOLSTER_X, MenuLayout.HOLSTER_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 9, SlotKind.MELEE,
                MenuLayout.MELEE_X, MenuLayout.MELEE_Y);
        menuIndex = this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 10, SlotKind.ARMBAND,
                MenuLayout.ARMBAND_X, MenuLayout.ARMBAND_Y);
        this.addGear(menuIndex, EquipmentInventory.EQUIP_START + 11, SlotKind.CONTAINER,
                MenuLayout.CONTAINER_X, MenuLayout.CONTAINER_Y);

        // 14..17: pockets
        for (int i = 0; i < EquipmentInventory.POCKET_COUNT; i++) {
            this.addSlot(new GearSlot(this.equipment, EquipmentInventory.POCKET_START + i, SlotKind.POCKET,
                    MenuLayout.POCKET_X + i * 18, MenuLayout.POCKET_Y));
        }

        // 18..29: tactical rig storage
        this.addGrid(EquipmentInventory.RIG_START, MenuLayout.RIG_GRID_X, MenuLayout.RIG_GRID_Y,
                MenuLayout.RIG_GRID_COLS, MenuLayout.RIG_GRID_ROWS, SlotKind.RIG_STORAGE);

        // 30..53: backpack storage (8 x 3)
        this.addGrid(EquipmentInventory.BACKPACK_START, MenuLayout.BACKPACK_GRID_X, MenuLayout.BACKPACK_GRID_Y,
                MenuLayout.BACKPACK_GRID_COLS, MenuLayout.BACKPACK_GRID_ROWS, SlotKind.BACKPACK_STORAGE);

        // 54..62: secure container storage
        this.addGrid(EquipmentInventory.CONTAINER_START, MenuLayout.CONTAINER_GRID_X, MenuLayout.CONTAINER_GRID_Y,
                MenuLayout.CONTAINER_GRID_COLS, MenuLayout.CONTAINER_GRID_ROWS, SlotKind.CONTAINER_STORAGE);

        // 63..89: player main inventory
        for (int row = 0; row < MenuLayout.INV_ROWS; row++) {
            for (int col = 0; col < MenuLayout.INV_COLS; col++) {
                this.addSlot(new Slot(this.playerInventory, 9 + col + row * 9,
                        MenuLayout.INV_X + col * 18, MenuLayout.INV_Y + row * 18));
            }
        }

        // 90..98: hotbar
        for (int col = 0; col < MenuLayout.HOTBAR_COLS; col++) {
            this.addSlot(new Slot(this.playerInventory, col,
                    MenuLayout.HOTBAR_X + col * 18, MenuLayout.HOTBAR_Y));
        }
    }

    private int addGear(int menuIndex, int handlerIndex, SlotKind kind, int x, int y) {
        this.addSlot(new GearSlot(this.equipment, handlerIndex, kind, x, y));
        return menuIndex + 1;
    }

    private void addGrid(int handlerStart, int x, int y, int cols, int rows, SlotKind kind) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int handlerIndex = handlerStart + col + row * cols;
                this.addSlot(new GearSlot(this.equipment, handlerIndex, kind, x + col * 18, y + row * 18));
            }
        }
    }

    @Nullable
    public static SlotKind kindFor(int menuIndex) {
        if (menuIndex == MenuLayout.ARMOR_SLOT_INDEX) {
            return SlotKind.HELMET;
        }
        if (menuIndex == MenuLayout.ARMOR_SLOT_INDEX + 1) {
            return SlotKind.ARMOR;
        }
        if (menuIndex >= MenuLayout.EQUIP_SLOT_INDEX && menuIndex < MenuLayout.POCKET_SLOT_INDEX) {
            return EquipmentInventory.kind(EquipmentInventory.EQUIP_START + (menuIndex - MenuLayout.EQUIP_SLOT_INDEX));
        }
        if (menuIndex >= MenuLayout.POCKET_SLOT_INDEX && menuIndex < MenuLayout.RIG_SLOT_INDEX) {
            return SlotKind.POCKET;
        }
        if (menuIndex >= MenuLayout.RIG_SLOT_INDEX && menuIndex < MenuLayout.BACKPACK_SLOT_INDEX) {
            return SlotKind.RIG_STORAGE;
        }
        if (menuIndex >= MenuLayout.BACKPACK_SLOT_INDEX && menuIndex < MenuLayout.CONTAINER_SLOT_INDEX) {
            return SlotKind.BACKPACK_STORAGE;
        }
        if (menuIndex >= MenuLayout.CONTAINER_SLOT_INDEX && menuIndex < MenuLayout.INV_SLOT_INDEX) {
            return SlotKind.CONTAINER_STORAGE;
        }
        if (menuIndex >= MenuLayout.INV_SLOT_INDEX && menuIndex < MenuLayout.HOTBAR_SLOT_INDEX) {
            return SlotKind.PLAYER_INV;
        }
        if (menuIndex >= MenuLayout.HOTBAR_SLOT_INDEX && menuIndex < MenuLayout.TOTAL_SLOTS) {
            return SlotKind.HOTBAR;
        }
        return null;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index >= MenuLayout.HOTBAR_SLOT_INDEX) {
            // Hotbar -> gear, then main inventory.
            if (!this.moveToGear(stack)
                    && !this.moveItemStackTo(stack, MenuLayout.INV_SLOT_INDEX, MenuLayout.HOTBAR_SLOT_INDEX, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= MenuLayout.INV_SLOT_INDEX) {
            // Main inventory -> gear, then hotbar.
            if (!this.moveToGear(stack)
                    && !this.moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Gear -> main inventory, then hotbar.
            if (!this.moveItemStackTo(stack, MenuLayout.INV_SLOT_INDEX, MenuLayout.HOTBAR_SLOT_INDEX, false)
                    && !this.moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return original;
    }

    private boolean moveToGear(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return this.moveItemStackTo(stack, MenuLayout.ARMOR_SLOT_INDEX, MenuLayout.ARMOR_SLOT_INDEX + 2, false)
                || this.moveItemStackTo(stack, MenuLayout.EQUIP_SLOT_INDEX, MenuLayout.POCKET_SLOT_INDEX, false)
                || this.moveItemStackTo(stack, MenuLayout.POCKET_SLOT_INDEX, MenuLayout.RIG_SLOT_INDEX, false)
                || this.moveItemStackTo(stack, MenuLayout.RIG_SLOT_INDEX, MenuLayout.BACKPACK_SLOT_INDEX, false)
                || this.moveItemStackTo(stack, MenuLayout.BACKPACK_SLOT_INDEX, MenuLayout.CONTAINER_SLOT_INDEX, false)
                || this.moveItemStackTo(stack, MenuLayout.CONTAINER_SLOT_INDEX, MenuLayout.INV_SLOT_INDEX, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved();
    }

    public EquipmentInventory equipment() {
        return this.equipment;
    }

    public Inventory playerInventory() {
        return this.playerInventory;
    }
}
