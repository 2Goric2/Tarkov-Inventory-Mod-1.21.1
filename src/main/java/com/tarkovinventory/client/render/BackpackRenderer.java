package com.tarkovinventory.client.render;

import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.item.GeoBackpackItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class BackpackRenderer extends GeoItemRenderer<GeoBackpackItem> {
    private static BackpackRenderer instance;

    private BackpackRenderer() {
        super(new DefaultedItemGeoModel<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "backpack")));
        this.withScale(0.85F);
    }

    public static BackpackRenderer instance() {
        if (instance == null) instance = new BackpackRenderer();
        return instance;
    }
}
