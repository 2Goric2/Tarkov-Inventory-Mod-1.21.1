package com.tarkovinventory;

/**
 * Fixed layout of the Tarkov gear screen, in "design pixels".
 *
 * <p>The screen uses a 520 x 340 canvas (410 tall when the backpack / rig
 * storage grid is unlocked). The screen scales this canvas to fit the window,
 * and the menu places its slots at the same coordinates so client and server
 * agree on slot order. Positions are client-only, but keeping them in one
 * shared class avoids drift between the menu and the renderer.</p>
 *
 * <p>The four columns mirror the Tarkov inventory: head/body gear in the
 * centre, weapons and small gear on the left, face/eye/holster/sheath in the
 * third column, and rig/pockets/backpack/pouch on the right.</p>
 */
public final class MenuLayout {
    public static final int DESIGN_WIDTH = 520;
    public static final int DESIGN_HEIGHT = 340;
    public static final int DESIGN_HEIGHT_STORAGE = 410;

    public static final int TOP_BAR_HEIGHT = 20;

    public static final int CLOSE_X = 470;
    public static final int CLOSE_Y = 4;
    public static final int CLOSE_W = 38;
    public static final int CLOSE_H = 12;

    // --- Left column: earpiece, armband, dogtag, weapons ------------------------
    public static final Frame EARPIECE_FRAME = new Frame(14, 38, 44, 44);
    public static final Frame ARMBAND_FRAME = new Frame(14, 100, 44, 28);
    public static final Frame DOGTAG_FRAME = new Frame(14, 146, 44, 28);
    public static final Frame WEAPON1_FRAME = new Frame(14, 192, 110, 40);
    public static final Frame WEAPON2_FRAME = new Frame(14, 250, 110, 40);

    // --- Centre column: headwear and body armour --------------------------------
    // Placed in the free strip to the right of the character, so the player
    // model never covers the slots.
    public static final Frame HEADWEAR_FRAME = new Frame(228, 38, 48, 48);
    public static final Frame BODY_ARMOR_FRAME = new Frame(228, 104, 64, 90);

    // --- Third column: face cover, eyewear, holster, sheath ---------------------
    public static final Frame FACE_FRAME = new Frame(296, 38, 44, 44);
    public static final Frame EYES_FRAME = new Frame(296, 100, 44, 28);
    public static final Frame HOLSTER_FRAME = new Frame(292, 192, 56, 32);
    public static final Frame MELEE_FRAME = new Frame(292, 242, 56, 32);

    // --- Right column: rig, pockets, backpack, pouch ----------------------------
    // Moved left so only a thin strip of background remains between it and the
    // face/eyewear column; the panel itself is wider than before.
    public static final Frame RIG_FRAME = new Frame(366, 38, 56, 56);
    public static final Frame BACKPACK_FRAME = new Frame(366, 152, 56, 56);
    public static final Frame CONTAINER_FRAME = new Frame(366, 226, 56, 44);

    // --- Pockets (four cells under the tactical rig) ----------------------------
    public static final int POCKET_FRAME_X = 366;
    public static final int POCKET_FRAME_Y = 112;
    public static final int POCKET_CELL = 20;
    public static final int POCKET_STEP = 22;
    public static final int POCKET_COLS = 4;

    // --- Quick access bar (bottom centre) --------------------------------------
    public static final int HOTBAR_FRAME_X = 171;
    public static final int HOTBAR_FRAME_Y = 304;
    public static final int HOTBAR_CELL = 18;
    public static final int HOTBAR_STEP = 20;
    public static final int HOTBAR_COLS = 9;
    public static final int HOTBAR_HEADER_Y = 292;

    // --- Storage grid (only drawn when a rig or backpack is equipped) -----------
    public static final int STORAGE_FRAME_X = 171;
    public static final int STORAGE_FRAME_Y = 344;
    public static final int STORAGE_CELL = 18;
    public static final int STORAGE_STEP = 20;
    public static final int STORAGE_COLS = 9;
    public static final int STORAGE_ROWS = 3;
    public static final int STORAGE_HEADER_Y = 332;

    // --- Character preview ------------------------------------------------------
    // Slightly smaller and left of centre so it stays inside the empty strip
    // between the left equipment column and the helmet/armour column.
    public static final int MODEL_CENTER_X = 180;
    public static final int MODEL_CENTER_Y = 180;
    public static final int MODEL_SCALE = 72;

    // --- Menu slot ranges -------------------------------------------------------
    public static final int ARMOR_SLOT_INDEX = 0;
    public static final int EQUIP_SLOT_INDEX = 2;
    public static final int POCKET_SLOT_INDEX = EQUIP_SLOT_INDEX + EquipmentInventory.EQUIP_COUNT;
    public static final int INV_SLOT_INDEX = POCKET_SLOT_INDEX + EquipmentInventory.POCKET_COUNT;
    public static final int HOTBAR_SLOT_INDEX = INV_SLOT_INDEX + STORAGE_COLS * STORAGE_ROWS;
    public static final int TOTAL_SLOTS = HOTBAR_SLOT_INDEX + HOTBAR_COLS;

    private MenuLayout() {
    }

    /** A visual cell. The 16 x 16 item slot is centred inside it. */
    public record Frame(int x, int y, int w, int h) {
        public int slotX() {
            return this.x + (this.w - 16) / 2;
        }

        public int slotY() {
            return this.y + (this.h - 16) / 2;
        }

        public int right() {
            return this.x + this.w;
        }

        public int bottom() {
            return this.y + this.h;
        }
    }

    /** Frame used by a fixed equipment kind. */
    public static Frame gearFrame(SlotKind kind) {
        return switch (kind) {
            case HELMET -> HEADWEAR_FRAME;
            case ARMOR -> BODY_ARMOR_FRAME;
            case WEAPON_PRIMARY -> WEAPON1_FRAME;
            case WEAPON_SECONDARY -> WEAPON2_FRAME;
            case BACKPACK -> BACKPACK_FRAME;
            case RIG -> RIG_FRAME;
            case EARSET -> EARPIECE_FRAME;
            case FACE_COVER -> FACE_FRAME;
            case EYEWEAR -> EYES_FRAME;
            case HOLSTER -> HOLSTER_FRAME;
            case MELEE -> MELEE_FRAME;
            case ARMBAND -> ARMBAND_FRAME;
            case CONTAINER -> CONTAINER_FRAME;
            case DOGTAG -> DOGTAG_FRAME;
            default -> new Frame(0, 0, 18, 18);
        };
    }

    public static Frame pocketFrame(int index) {
        return new Frame(POCKET_FRAME_X + index * POCKET_STEP, POCKET_FRAME_Y,
                POCKET_CELL, POCKET_CELL);
    }

    public static Frame hotbarFrame(int index) {
        return new Frame(HOTBAR_FRAME_X + index * HOTBAR_STEP, HOTBAR_FRAME_Y,
                HOTBAR_CELL, HOTBAR_CELL);
    }

    public static Frame storageFrame(int index) {
        return new Frame(STORAGE_FRAME_X + (index % STORAGE_COLS) * STORAGE_STEP,
                STORAGE_FRAME_Y + (index / STORAGE_COLS) * STORAGE_STEP,
                STORAGE_CELL, STORAGE_CELL);
    }
}
