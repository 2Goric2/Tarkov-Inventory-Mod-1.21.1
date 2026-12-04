package com.tarkovinventory;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Helmet / chestplate slot. It directly wraps the player's vanilla armor inventory,
 * so the equipment is actually worn, grants armor points and shows up on the
 * character model in the screen.
 */
public class ArmorGearSlot extends Slot {
    private final Inventory inventory;
    private final EquipmentSlot armorType;

    public ArmorGearSlot(Inventory inventory, int slotIndex, EquipmentSlot armorType, int x, int y) {
        super(inventory, slotIndex, x, y);
        this.inventory = inventory;
        this.armorType = armorType;
    }

    public EquipmentSlot armorType() {
        return this.armorType;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.canEquip(this.armorType, this.owner());
    }

    private LivingEntity owner() {
        return this.inventory.player;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }

    @Override
    public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
        this.owner().onEquipItem(this.armorType, oldStack, newStack);
        super.setByPlayer(newStack, oldStack);
    }
}
