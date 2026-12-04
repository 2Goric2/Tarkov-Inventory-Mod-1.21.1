package com.tarkovinventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A cell in the multi-cell player storage grid. */
public class GridSlot extends Slot {
    private final TarkovInventoryMenu menu;

    public GridSlot(TarkovInventoryMenu menu, Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
        this.menu = menu;
    }

    @Override
    public boolean isActive() {
        return this.menu.isStorageUnlocked() && !this.menu.isCovered(this.index);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return isActive() && this.menu.canPlaceAt(this.index, stack, -1);
    }
}
