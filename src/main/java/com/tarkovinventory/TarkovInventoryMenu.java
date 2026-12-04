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
        // 0: headwear, 1: body armour (real vanilla armour slots, so they are worn)
        this.addSlot(new ArmorGearSlot(this.playerInventory, 39, EquipmentSlot.HEAD,
                MenuLayout.HEADWEAR_FRAME.slotX(), MenuLayout.HEADWEAR_FRAME.slotY()));
        this.addSlot(new ArmorGearSlot(this.playerInventory, 38, EquipmentSlot.CHEST,
                MenuLayout.BODY_ARMOR_FRAME.slotX(), MenuLayout.BODY_ARMOR_FRAME.slotY()));

        // 2..13: gear slots backed by the attachment
        this.addGear(EquipmentInventory.EQUIP_START + 0, SlotKind.DOGTAG,
                MenuLayout.DOGTAG_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 1, SlotKind.WEAPON_PRIMARY,
                MenuLayout.WEAPON1_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 2, SlotKind.WEAPON_SECONDARY,
                MenuLayout.WEAPON2_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 3, SlotKind.BACKPACK,
                MenuLayout.BACKPACK_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 4, SlotKind.RIG,
                MenuLayout.RIG_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 5, SlotKind.EARSET,
                MenuLayout.EARPIECE_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 6, SlotKind.FACE_COVER,
                MenuLayout.FACE_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 7, SlotKind.EYEWEAR,
                MenuLayout.EYES_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 8, SlotKind.HOLSTER,
                MenuLayout.HOLSTER_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 9, SlotKind.MELEE,
                MenuLayout.MELEE_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 10, SlotKind.ARMBAND,
                MenuLayout.ARMBAND_FRAME);
        this.addGear(EquipmentInventory.EQUIP_START + 11, SlotKind.CONTAINER,
                MenuLayout.CONTAINER_FRAME);

        // 14..17: pockets (always available)
        for (int i = 0; i < EquipmentInventory.POCKET_COUNT; i++) {
            MenuLayout.Frame frame = MenuLayout.pocketFrame(i);
            this.addSlot(new GearSlot(this.equipment, EquipmentInventory.POCKET_START + i,
                    SlotKind.POCKET, frame.slotX(), frame.slotY()));
        }

        // 18..44: main inventory, locked until a backpack or rig is equipped
        for (int row = 0; row < MenuLayout.STORAGE_ROWS; row++) {
            for (int col = 0; col < MenuLayout.STORAGE_COLS; col++) {
                int storage = row * MenuLayout.STORAGE_COLS + col;
                MenuLayout.Frame frame = MenuLayout.storageFrame(storage);
                this.addSlot(new StorageSlot(this, this.playerInventory, 9 + storage,
                        frame.slotX(), frame.slotY()));
            }
        }

        // 45..53: quick access bar (vanilla hotbar)
        for (int col = 0; col < MenuLayout.HOTBAR_COLS; col++) {
            MenuLayout.Frame frame = MenuLayout.hotbarFrame(col);
            this.addSlot(new Slot(this.playerInventory, col, frame.slotX(), frame.slotY()));
        }
    }

    private void addGear(int handlerIndex, SlotKind kind, MenuLayout.Frame frame) {
        this.addSlot(new GearSlot(this.equipment, handlerIndex, kind,
                frame.slotX(), frame.slotY()));
    }

    /**
     * True when a backpack or tactical rig is equipped.
     *
     * <p>The check deliberately reads the menu slots instead of the equipment
     * attachment: attachments are not synced to the client in NeoForge 1.21.1,
     * while slot contents are. That keeps the client-side storage lock in sync
     * with the server.</p>
     */
    public boolean isStorageUnlocked() {
        for (Slot slot : this.slots) {
            SlotKind kind = kindFor(slot.index);
            if ((kind == SlotKind.BACKPACK || kind == SlotKind.RIG) && slot.hasItem()) {
                return true;
            }
        }
        return false;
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
        if (menuIndex >= MenuLayout.POCKET_SLOT_INDEX && menuIndex < MenuLayout.INV_SLOT_INDEX) {
            return SlotKind.POCKET;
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
            // Quick access -> gear, pockets, storage.
            if (!this.moveToGear(stack)
                    && !this.moveToPockets(stack)
                    && !this.moveToStorage(stack)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= MenuLayout.INV_SLOT_INDEX) {
            // Storage -> gear, pockets, quick access.
            if (!this.moveToGear(stack)
                    && !this.moveToPockets(stack)
                    && !this.moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= MenuLayout.POCKET_SLOT_INDEX) {
            // Pockets -> gear, quick access, storage.
            if (!this.moveToGear(stack)
                    && !this.moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)
                    && !this.moveToStorage(stack)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Gear -> pockets, quick access, storage.
            if (!this.moveToPockets(stack)
                    && !this.moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)
                    && !this.moveToStorage(stack)) {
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
                || this.moveItemStackTo(stack, MenuLayout.EQUIP_SLOT_INDEX, MenuLayout.POCKET_SLOT_INDEX, false);
    }

    private boolean moveToPockets(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return this.moveItemStackTo(stack, MenuLayout.POCKET_SLOT_INDEX, MenuLayout.INV_SLOT_INDEX, false);
    }

    private boolean moveToStorage(ItemStack stack) {
        if (stack.isEmpty() || !this.isStorageUnlocked()) {
            return false;
        }
        return this.moveItemStackTo(stack, MenuLayout.INV_SLOT_INDEX, MenuLayout.HOTBAR_SLOT_INDEX, false);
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
