package com.tarkovinventory;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Vanilla-friendly item dimensions on the storage grid. */
public record ItemFootprint(int width, int height) {
    public static final ItemFootprint SINGLE = new ItemFootprint(1, 1);

    public static ItemFootprint of(ItemStack stack) {
        if (stack.isEmpty()) return SINGLE;
        int width = 1;
        int height = 1;
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();

        if (path.equals("ak74")) {
            width = 4;
            height = 2;
        } else if (path.equals("backpack")) {
            width = 3;
            height = 4;
        } else if (path.equals("tactical_vest")) {
            width = 3;
            height = 3;
        } else if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.BOW)
                || stack.is(Items.CROSSBOW) || stack.is(Items.TRIDENT) || stack.is(Items.MACE)) {
            width = stack.is(Items.BOW) || stack.is(Items.CROSSBOW) ? 3 : 2;
            height = 2;
        } else if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS)
                || stack.is(ItemTags.HOES) || stack.is(Items.FISHING_ROD)) {
            width = 2;
            height = 2;
        } else if (stack.getItem() instanceof ArmorItem armor) {
            width = 2;
            height = switch (armor.getEquipmentSlot()) {
                case FEET -> 1;
                default -> 2;
            };
        } else if (stack.is(Items.ELYTRA) || stack.is(Items.SHIELD)) {
            width = 2;
            height = 2;
        } else if (path.contains("grizzly") || path.contains("surv12") || path.contains("car_medkit")) {
            width = 2;
            height = 2;
        } else if (path.contains("salewa") || path.contains("ifak") || path.contains("afak")
                || path.contains("cms") || path.contains("medkit")) {
            width = 1;
            height = 2;
        } else if (stack.getItem() instanceof BlockItem && stack.getMaxStackSize() == 1) {
            width = 2;
            height = 2;
        }

        return stack.getOrDefault(ModComponents.ROTATED, false)
                ? new ItemFootprint(height, width)
                : new ItemFootprint(width, height);
    }

    public static boolean isRotated(ItemStack stack) {
        return stack.getOrDefault(ModComponents.ROTATED, false);
    }

    public static void toggle(ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemFootprint normal = withoutRotation(stack);
        if (normal.width == normal.height) return;
        stack.set(ModComponents.ROTATED, !isRotated(stack));
    }

    public static ItemFootprint withoutRotation(ItemStack stack) {
        if (stack.isEmpty()) return SINGLE;
        ItemFootprint current = of(stack);
        return isRotated(stack) ? new ItemFootprint(current.height, current.width) : current;
    }
}
