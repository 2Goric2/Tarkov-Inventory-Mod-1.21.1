package com.tarkovinventory.client.render;

import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.item.Ak74Item;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class Ak74Renderer extends GeoItemRenderer<Ak74Item> {
    private static Ak74Renderer instance;

    private Ak74Renderer() {
        super(new DefaultedItemGeoModel<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "ak74")));
        this.withScale(0.75F);
    }

    public static Ak74Renderer instance() {
        if (instance == null) instance = new Ak74Renderer();
        return instance;
    }
}
