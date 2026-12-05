package com.tarkovinventory.client.render;

import com.tarkovinventory.TarkovInventoryMod;
import com.tarkovinventory.item.TacticalVestItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class TacticalVestRenderer extends GeoItemRenderer<TacticalVestItem> {
    private static TacticalVestRenderer instance;

    private TacticalVestRenderer() {
        super(new DefaultedItemGeoModel<>(ResourceLocation.fromNamespaceAndPath(TarkovInventoryMod.MODID, "tactical_vest")));
        this.withScale(0.85F);
    }

    public static TacticalVestRenderer instance() {
        if (instance == null) instance = new TacticalVestRenderer();
        return instance;
    }
}
