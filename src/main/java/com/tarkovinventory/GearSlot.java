package com.tarkovinventory;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** A gear/storage slot backed by {@link EquipmentInventory}. */
public class GearSlot extends SlotItemHandler {
    private final SlotKind kind;

    public GearSlot(IItemHandler handler, int index, SlotKind kind, int x, int y) {
        super(handler, index, x, y);
        this.kind = kind;
    }

    public SlotKind kind() {
        return this.kind;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && this.kind.accepts(stack) && super.mayPlace(stack);
    }

    @Override
    public int getMaxStackSize() {
        return this.kind.stackLimit();
    }
}
