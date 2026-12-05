package com.tarkovinventory.client.render;

import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.item.Ar2ArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public final class Ar2ArmorRenderer extends GeoArmorRenderer<Ar2ArmorItem> {
    private static Ar2ArmorRenderer instance;

    private Ar2ArmorRenderer() {
        super(new DefaultedGeoModel<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "ar2")) {
            @Override protected String subtype() { return "armor"; }
        });
    }

    public static Ar2ArmorRenderer instance() {
        if (instance == null) instance = new Ar2ArmorRenderer();
        return instance;
    }
}
