package com.tarkovinventory;

import java.util.Arrays;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * All gear/storage cells of a player. Slot indices are stable and are used by the menu.
 *
 * <p>Only the twelve equipment cells and the four pockets are stored for now.
 * Rig, backpack and secure-container storage grids will be added when those
 * items are actually equipped, so their cells are intentionally absent.</p>
 */
public class EquipmentInventory extends ItemStackHandler {
    public static final int EQUIP_START = 0;
    public static final int EQUIP_COUNT = 12;

    public static final int POCKET_START = EQUIP_START + EQUIP_COUNT;
    public static final int POCKET_COUNT = 4;

    public static final int TOTAL = POCKET_START + POCKET_COUNT;

    private static final SlotKind[] KINDS = new SlotKind[TOTAL];

    static {
        // Index 0 used to be a duplicate body-armour cell. It is now the dogtag
        // cell, which keeps every other stored gear index stable for old saves.
        SlotKind[] equipment = {
                SlotKind.DOGTAG,
                SlotKind.WEAPON_PRIMARY,
                SlotKind.WEAPON_SECONDARY,
                SlotKind.BACKPACK,
                SlotKind.RIG,
                SlotKind.EARSET,
                SlotKind.FACE_COVER,
                SlotKind.EYEWEAR,
                SlotKind.HOLSTER,
                SlotKind.MELEE,
                SlotKind.ARMBAND,
                SlotKind.CONTAINER
        };
        System.arraycopy(equipment, 0, KINDS, EQUIP_START, EQUIP_COUNT);
        Arrays.fill(KINDS, POCKET_START, POCKET_START + POCKET_COUNT, SlotKind.POCKET);
    }

    public EquipmentInventory() {
        super(TOTAL);
    }

    public static SlotKind kind(int slot) {
        return KINDS[slot];
    }

    /** Returns the attachment index of a kind, or -1 when it is not an equipment kind. */
    public static int indexOf(SlotKind kind) {
        for (int i = 0; i < KINDS.length; i++) {
            if (KINDS[i] == kind) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getSlotLimit(int slot) {
        return KINDS[slot].stackLimit();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return KINDS[slot].accepts(stack);
    }
}
