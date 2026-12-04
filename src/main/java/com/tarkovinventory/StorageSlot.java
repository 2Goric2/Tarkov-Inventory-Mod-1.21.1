package com.tarkovinventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A player main-inventory cell that is only accessible while a backpack or
 * tactical rig is equipped. Without carrying gear the player can only use the
 * four pockets and the quick-access bar, matching the Tarkov inventory.
 */
public class StorageSlot extends Slot {
    private final TarkovInventoryMenu menu;

    public StorageSlot(TarkovInventoryMenu menu, Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
        this.menu = menu;
    }

    @Override
    public boolean isActive() {
        return this.menu.isStorageUnlocked();
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.isActive() && super.mayPlace(stack);
    }

    @Override
    public int getMaxStackSize() {
        return this.isActive() ? super.getMaxStackSize() : 0;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return this.isActive() ? super.getMaxStackSize(stack) : 0;
    }
}
