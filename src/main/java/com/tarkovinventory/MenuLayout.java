package com.tarkovinventory;

/**
 * Fixed layout of the Tarkov gear screen, in "design pixels" (500 x 300).
 * The screen scales this canvas to fit the window, the menu places its slots here
 * so that server and client agree on slot order (positions are client-only, but they
 * are also harmless on the server).
 */
public final class MenuLayout {
    public static final int DESIGN_WIDTH = 500;
    public static final int DESIGN_HEIGHT = 300;

    public static final int HEADER_X = 8;
    public static final int HEADER_Y = 8;
    public static final int HEADER_W = 484;
    public static final int HEADER_H = 18;

    public static final int LEFT_X = 8;
    public static final int LEFT_Y = 30;
    public static final int LEFT_W = 190;
    public static final int LEFT_H = 242;

    public static final int RIGHT_X = 204;
    public static final int RIGHT_Y = 30;
    public static final int RIGHT_W = 288;
    public static final int RIGHT_H = 242;

    public static final int HEALTH_X = 8;
    public static final int HEALTH_Y = 276;
    public static final int HEALTH_W = 484;
    public static final int HEALTH_H = 18;

    // --- Left panel: gear slots -------------------------------------------------
    public static final int EARSET_X = 14, EARSET_Y = 52;
    public static final int FACE_X = 14, FACE_Y = 108;
    public static final int EYES_X = 14, EYES_Y = 136;

    public static final int ARMOR_X = 162, ARMOR_Y = 52;
    public static final int HELMET_X = 162, HELMET_Y = 80;
    public static final int BODY_ARMOR_X = 162, BODY_ARMOR_Y = 108;
    public static final int ARMBAND_X = 162, ARMBAND_Y = 136;

    public static final int WEAPON1_X = 14, WEAPON1_Y = 170;
    public static final int WEAPON2_X = 14, WEAPON2_Y = 198;
    public static final int HOLSTER_X = 162, HOLSTER_Y = 170;
    public static final int MELEE_X = 162, MELEE_Y = 198;

    public static final int BACKPACK_X = 18, BACKPACK_Y = 240;
    public static final int RIG_X = 76, RIG_Y = 240;
    public static final int CONTAINER_X = 134, CONTAINER_Y = 240;

    // --- Right panel: storage grids ---------------------------------------------
    public static final int RIG_GRID_X = 210, RIG_GRID_Y = 48;
    public static final int RIG_GRID_COLS = 6, RIG_GRID_ROWS = 2;

    public static final int POCKET_X = 338, POCKET_Y = 48;
    public static final int POCKET_COLS = 4;

    public static final int CONTAINER_GRID_X = 424, CONTAINER_GRID_Y = 48;
    public static final int CONTAINER_GRID_COLS = 3, CONTAINER_GRID_ROWS = 3;

    public static final int BACKPACK_GRID_X = 210, BACKPACK_GRID_Y = 104;
    public static final int BACKPACK_GRID_COLS = 8, BACKPACK_GRID_ROWS = 3;

    public static final int INV_X = 210, INV_Y = 178;
    public static final int INV_COLS = 9, INV_ROWS = 3;

    public static final int HOTBAR_X = 210, HOTBAR_Y = 244;
    public static final int HOTBAR_COLS = 9;

    // --- Model ------------------------------------------------------------------
    public static final int MODEL_CENTER_X = 102;
    public static final int MODEL_CENTER_Y = 152;
    public static final int MODEL_SCALE = 52;

    // --- Menu slot ranges -------------------------------------------------------
    public static final int ARMOR_SLOT_INDEX = 0;
    public static final int EQUIP_SLOT_INDEX = 2;
    public static final int POCKET_SLOT_INDEX = EQUIP_SLOT_INDEX + EquipmentInventory.EQUIP_COUNT;
    public static final int RIG_SLOT_INDEX = POCKET_SLOT_INDEX + EquipmentInventory.POCKET_COUNT;
    public static final int BACKPACK_SLOT_INDEX = RIG_SLOT_INDEX + EquipmentInventory.RIG_COUNT;
    public static final int CONTAINER_SLOT_INDEX = BACKPACK_SLOT_INDEX + EquipmentInventory.BACKPACK_COUNT;
    public static final int INV_SLOT_INDEX = CONTAINER_SLOT_INDEX + EquipmentInventory.CONTAINER_COUNT;
    public static final int HOTBAR_SLOT_INDEX = INV_SLOT_INDEX + INV_COLS * INV_ROWS;
    public static final int TOTAL_SLOTS = HOTBAR_SLOT_INDEX + HOTBAR_COLS;

    private MenuLayout() {
    }
}
