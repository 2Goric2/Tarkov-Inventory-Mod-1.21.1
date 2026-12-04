package com.tarkovinventory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class GearTags {
    public static final TagKey<Item> HELMETS = tag("helmets");
    public static final TagKey<Item> ARMOR = tag("armor");
    public static final TagKey<Item> BODY_ARMOR = tag("body_armor");
    public static final TagKey<Item> WEAPONS = tag("weapons");
    public static final TagKey<Item> MELEE = tag("melee");

    private GearTags() {
    }

    private static TagKey<Item> tag(String name) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, name));
    }
}
