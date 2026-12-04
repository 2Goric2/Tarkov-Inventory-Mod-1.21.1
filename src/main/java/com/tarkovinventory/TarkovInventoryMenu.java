package com.tarkovinventory;

import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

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
        this.addSlot(new ArmorGearSlot(this.playerInventory, 39, EquipmentSlot.HEAD,
                MenuLayout.HEADWEAR_FRAME.slotX(), MenuLayout.HEADWEAR_FRAME.slotY()));
        this.addSlot(new ArmorGearSlot(this.playerInventory, 38, EquipmentSlot.CHEST,
                MenuLayout.BODY_ARMOR_FRAME.slotX(), MenuLayout.BODY_ARMOR_FRAME.slotY()));

        this.addGear(0, SlotKind.DOGTAG, MenuLayout.DOGTAG_FRAME);
        this.addGear(1, SlotKind.WEAPON_PRIMARY, MenuLayout.WEAPON1_FRAME);
        this.addGear(2, SlotKind.WEAPON_SECONDARY, MenuLayout.WEAPON2_FRAME);
        this.addGear(3, SlotKind.BACKPACK, MenuLayout.BACKPACK_FRAME);
        this.addGear(4, SlotKind.RIG, MenuLayout.RIG_FRAME);
        this.addGear(5, SlotKind.EARSET, MenuLayout.EARPIECE_FRAME);
        this.addGear(6, SlotKind.FACE_COVER, MenuLayout.FACE_FRAME);
        this.addGear(7, SlotKind.EYEWEAR, MenuLayout.EYES_FRAME);
        this.addGear(8, SlotKind.HOLSTER, MenuLayout.HOLSTER_FRAME);
        this.addGear(9, SlotKind.MELEE, MenuLayout.MELEE_FRAME);
        this.addGear(10, SlotKind.ARMBAND, MenuLayout.ARMBAND_FRAME);
        this.addGear(11, SlotKind.CONTAINER, MenuLayout.CONTAINER_FRAME);

        for (int i = 0; i < EquipmentInventory.POCKET_COUNT; i++) {
            MenuLayout.Frame frame = MenuLayout.pocketFrame(i);
            this.addSlot(new GearSlot(this.equipment, EquipmentInventory.POCKET_START + i,
                    SlotKind.POCKET, frame.slotX(), frame.slotY()));
        }
        for (int storage = 0; storage < MenuLayout.STORAGE_COLS * MenuLayout.STORAGE_ROWS; storage++) {
            MenuLayout.Frame frame = MenuLayout.storageFrame(storage);
            this.addSlot(new GridSlot(this, this.playerInventory, 9 + storage,
                    frame.slotX(), frame.slotY()));
        }
        for (int col = 0; col < MenuLayout.HOTBAR_COLS; col++) {
            MenuLayout.Frame frame = MenuLayout.hotbarFrame(col);
            this.addSlot(new Slot(this.playerInventory, col, frame.slotX(), frame.slotY()));
        }
    }

    private void addGear(int handlerIndex, SlotKind kind, MenuLayout.Frame frame) {
        this.addSlot(new GearSlot(this.equipment, handlerIndex, kind, frame.slotX(), frame.slotY()));
    }

    public boolean isStorageUnlocked() {
        for (Slot slot : this.slots) {
            SlotKind kind = kindFor(slot.index);
            if ((kind == SlotKind.BACKPACK || kind == SlotKind.RIG) && slot.hasItem()) return true;
        }
        return false;
    }

    public static boolean isGridIndex(int index) {
        return index >= MenuLayout.INV_SLOT_INDEX && index < MenuLayout.HOTBAR_SLOT_INDEX;
    }

    public int originAt(int index) {
        if (!isGridIndex(index)) return index;
        Slot direct = this.slots.get(index);
        if (direct.hasItem()) return index;
        int col = (index - MenuLayout.INV_SLOT_INDEX) % MenuLayout.STORAGE_COLS;
        int row = (index - MenuLayout.INV_SLOT_INDEX) / MenuLayout.STORAGE_COLS;
        for (int i = MenuLayout.INV_SLOT_INDEX; i < MenuLayout.HOTBAR_SLOT_INDEX; i++) {
            Slot origin = this.slots.get(i);
            if (!origin.hasItem()) continue;
            int originIndex = i - MenuLayout.INV_SLOT_INDEX;
            int originCol = originIndex % MenuLayout.STORAGE_COLS;
            int originRow = originIndex / MenuLayout.STORAGE_COLS;
            ItemFootprint size = ItemFootprint.of(origin.getItem());
            if (col >= originCol && col < originCol + size.width()
                    && row >= originRow && row < originRow + size.height()) return i;
        }
        return index;
    }

    public boolean isCovered(int index) {
        return isGridIndex(index) && originAt(index) != index;
    }

    public boolean canPlaceAt(int index, ItemStack stack, int ignoreOrigin) {
        if (!isGridIndex(index) || !isStorageUnlocked() || stack.isEmpty()) return false;
        int cell = index - MenuLayout.INV_SLOT_INDEX;
        int col = cell % MenuLayout.STORAGE_COLS;
        int row = cell / MenuLayout.STORAGE_COLS;
        ItemFootprint size = ItemFootprint.of(stack);
        if (col + size.width() > MenuLayout.STORAGE_COLS || row + size.height() > MenuLayout.STORAGE_ROWS) {
            return false;
        }
        for (int i = MenuLayout.INV_SLOT_INDEX; i < MenuLayout.HOTBAR_SLOT_INDEX; i++) {
            if (i == ignoreOrigin) continue;
            Slot other = this.slots.get(i);
            if (!other.hasItem()) continue;
            int otherCell = i - MenuLayout.INV_SLOT_INDEX;
            int otherCol = otherCell % MenuLayout.STORAGE_COLS;
            int otherRow = otherCell / MenuLayout.STORAGE_COLS;
            ItemFootprint otherSize = ItemFootprint.of(other.getItem());
            if (col < otherCol + otherSize.width() && col + size.width() > otherCol
                    && row < otherRow + otherSize.height() && row + size.height() > otherRow) return false;
        }
        return true;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < this.slots.size() && isGridIndex(slotId) && isStorageUnlocked()) {
            int origin = originAt(slotId);
            if (clickType == ClickType.QUICK_MOVE) {
                quickMoveStack(player, origin);
                return;
            }
            if (clickType == ClickType.PICKUP) {
                gridPickup(origin, button, player);
                return;
            }
            if (clickType == ClickType.SWAP) {
                gridSwap(origin, button, player);
                return;
            }
            if (clickType == ClickType.QUICK_CRAFT) {
                this.resetQuickCraft();
                return;
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    private void gridPickup(int index, int button, Player player) {
        Slot slot = this.slots.get(index);
        ItemStack existing = slot.getItem();
        ItemStack carried = this.getCarried();
        if (button == 1) {
            if (carried.isEmpty() && !existing.isEmpty()) {
                int amount = (existing.getCount() + 1) / 2;
                this.setCarried(existing.split(amount));
                slot.setChanged();
            } else if (!carried.isEmpty() && canPlaceAt(index, carried, -1)) {
                ItemStack one = carried.copyWithCount(1);
                slot.set(one);
                carried.shrink(1);
                slot.setChanged();
            }
        } else if (carried.isEmpty()) {
            if (!existing.isEmpty()) {
                this.setCarried(existing.copy());
                slot.set(ItemStack.EMPTY);
            }
        } else if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, carried)) {
            int moved = Math.min(carried.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (moved > 0) {
                existing.grow(moved);
                carried.shrink(moved);
                slot.setChanged();
            }
        } else if (!existing.isEmpty()) {
            ItemStack old = existing.copy();
            if (canPlaceAt(index, carried, index)) {
                slot.set(carried.copy());
                this.setCarried(old);
            }
        } else if (canPlaceAt(index, carried, -1)) {
            slot.set(carried.copy());
            this.setCarried(ItemStack.EMPTY);
        }
        this.broadcastChanges();
    }

    private void gridSwap(int index, int hotbarIndex, Player player) {
        if (hotbarIndex < 0 || hotbarIndex >= 9) return;
        Slot slot = this.slots.get(index);
        ItemStack existing = slot.getItem();
        ItemStack hotbar = this.playerInventory.getItem(hotbarIndex);
        if (existing.isEmpty() && hotbar.isEmpty()) return;
        if (hotbar.isEmpty() || canPlaceAt(index, hotbar, index)) {
            slot.set(hotbar.copy());
            this.playerInventory.setItem(hotbarIndex, existing.copy());
            slot.setChanged();
            this.playerInventory.setChanged();
            this.broadcastChanges();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        if (isGridIndex(index)) index = originAt(index);
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index >= MenuLayout.HOTBAR_SLOT_INDEX) {
            if (!moveToGear(stack) && !moveToPockets(stack) && !moveToGrid(stack)) return ItemStack.EMPTY;
        } else if (index >= MenuLayout.INV_SLOT_INDEX) {
            if (!moveToGear(stack) && !moveToPockets(stack)
                    && !moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= MenuLayout.POCKET_SLOT_INDEX) {
            if (!moveToGear(stack) && !moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)
                    && !moveToGrid(stack)) return ItemStack.EMPTY;
        } else {
            if (!moveToPockets(stack) && !moveItemStackTo(stack, MenuLayout.HOTBAR_SLOT_INDEX, MenuLayout.TOTAL_SLOTS, false)
                    && !moveToGrid(stack)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveToGrid(ItemStack stack) {
        if (stack.isEmpty() || !isStorageUnlocked()) return false;
        for (int i = MenuLayout.INV_SLOT_INDEX; i < MenuLayout.HOTBAR_SLOT_INDEX && !stack.isEmpty(); i++) {
            Slot target = this.slots.get(i);
            ItemStack existing = target.getItem();
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
                target.setChanged();
            }
        }
        if (stack.isEmpty()) return true;
        for (int i = MenuLayout.INV_SLOT_INDEX; i < MenuLayout.HOTBAR_SLOT_INDEX; i++) {
            if (canPlaceAt(i, stack, -1)) {
                this.slots.get(i).set(stack.split(stack.getCount()));
                return true;
            }
        }
        return stack.isEmpty();
    }

    private boolean moveToGear(ItemStack stack) {
        return !stack.isEmpty() && (moveItemStackTo(stack, 0, 2, false)
                || moveItemStackTo(stack, MenuLayout.EQUIP_SLOT_INDEX, MenuLayout.POCKET_SLOT_INDEX, false));
    }

    private boolean moveToPockets(ItemStack stack) {
        return !stack.isEmpty() && moveItemStackTo(stack, MenuLayout.POCKET_SLOT_INDEX, MenuLayout.INV_SLOT_INDEX, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved();
    }

    public EquipmentInventory equipment() { return this.equipment; }
    public Inventory playerInventory() { return this.playerInventory; }

    @Nullable
    public static SlotKind kindFor(int menuIndex) {
        if (menuIndex == 0) return SlotKind.HELMET;
        if (menuIndex == 1) return SlotKind.ARMOR;
        if (menuIndex >= MenuLayout.EQUIP_SLOT_INDEX && menuIndex < MenuLayout.POCKET_SLOT_INDEX) {
            return EquipmentInventory.kind(EquipmentInventory.EQUIP_START + menuIndex - MenuLayout.EQUIP_SLOT_INDEX);
        }
        if (menuIndex >= MenuLayout.POCKET_SLOT_INDEX && menuIndex < MenuLayout.INV_SLOT_INDEX) return SlotKind.POCKET;
        if (isGridIndex(menuIndex)) return SlotKind.PLAYER_INV;
        if (menuIndex >= MenuLayout.HOTBAR_SLOT_INDEX && menuIndex < MenuLayout.TOTAL_SLOTS) return SlotKind.HOTBAR;
        return null;
    }
}
