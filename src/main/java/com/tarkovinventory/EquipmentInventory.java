package com.tarkovinventory;

import java.util.Arrays;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * All gear/storage cells of a player. Slot indices are stable and are used by the menu.
 */
public class EquipmentInventory extends ItemStackHandler {
    public static final int EQUIP_START = 0;
    public static final int EQUIP_COUNT = 12;

    public static final int POCKET_START = EQUIP_START + EQUIP_COUNT;
    public static final int POCKET_COUNT = 4;

    public static final int RIG_START = POCKET_START + POCKET_COUNT;
    public static final int RIG_COUNT = MenuLayout.RIG_GRID_COLS * MenuLayout.RIG_GRID_ROWS;

    public static final int BACKPACK_START = RIG_START + RIG_COUNT;
    public static final int BACKPACK_COUNT = MenuLayout.BACKPACK_GRID_COLS * MenuLayout.BACKPACK_GRID_ROWS;

    public static final int CONTAINER_START = BACKPACK_START + BACKPACK_COUNT;
    public static final int CONTAINER_COUNT = MenuLayout.CONTAINER_GRID_COLS * MenuLayout.CONTAINER_GRID_ROWS;

    public static final int TOTAL = CONTAINER_START + CONTAINER_COUNT;

    private static final SlotKind[] KINDS = new SlotKind[TOTAL];

    static {
        SlotKind[] equipment = {
                SlotKind.BODY_ARMOR,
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
        Arrays.fill(KINDS, RIG_START, RIG_START + RIG_COUNT, SlotKind.RIG_STORAGE);
        Arrays.fill(KINDS, BACKPACK_START, BACKPACK_START + BACKPACK_COUNT, SlotKind.BACKPACK_STORAGE);
        Arrays.fill(KINDS, CONTAINER_START, CONTAINER_START + CONTAINER_COUNT, SlotKind.CONTAINER_STORAGE);
    }

    public EquipmentInventory() {
        super(TOTAL);
    }

    public static SlotKind kind(int slot) {
        return KINDS[slot];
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
