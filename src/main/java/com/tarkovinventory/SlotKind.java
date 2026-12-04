package com.tarkovinventory;

import javax.annotation.Nullable;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Describes what a single gear cell represents: its label, an optional item filter
 * and how many items may be stacked inside it.
 */
public enum SlotKind {
    HELMET("helmet", GearTags.HELMETS, 1),
    ARMOR("armor", GearTags.ARMOR, 1),
    WEAPON_PRIMARY("weapon_primary", GearTags.WEAPONS, 1),
    WEAPON_SECONDARY("weapon_secondary", GearTags.WEAPONS, 1),
    BACKPACK("backpack", null, 1),
    RIG("rig", null, 1),
    EARSET("earset", null, 1),
    FACE_COVER("face_cover", null, 1),
    EYEWEAR("eyewear", null, 1),
    HOLSTER("holster", null, 1),
    MELEE("melee", GearTags.MELEE, 1),
    ARMBAND("armband", null, 1),
    CONTAINER("container", null, 1),
    DOGTAG("dogtag", GearTags.DOGTAGS, 1),

    POCKET("pocket", null, 64),

    RIG_STORAGE("rig_storage", null, 64),
    BACKPACK_STORAGE("backpack_storage", null, 64),
    CONTAINER_STORAGE("container_storage", null, 64),

    PLAYER_INV("player_inv", null, 64),
    HOTBAR("hotbar", null, 64);

    private final String id;
    @Nullable
    private final TagKey<Item> filter;
    private final int stackLimit;

    SlotKind(String id, @Nullable TagKey<Item> filter, int stackLimit) {
        this.id = id;
        this.filter = filter;
        this.stackLimit = stackLimit;
    }

    public String id() {
        return this.id;
    }

    public String labelKey() {
        return "gui.tarkovinventory.slot." + this.id;
    }

    public int stackLimit() {
        return this.stackLimit;
    }

    public boolean accepts(ItemStack stack) {
        return stack.isEmpty() || this.filter == null || stack.is(this.filter);
    }
}
