package com.tarkovinventory;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Tarkov Inventory - a Tarkov-style gear screen for NeoForge 1.21.1.
 *
 * <p>Gear is stored in a per-player data attachment, so it survives world reloads and death
 * (the attachment is registered with {@code copyOnDeath()}). Body health is a
 * separate six-zone attachment that resets on death and in creative/spectator.</p>
 */
@Mod(TarkovInventoryMod.MODID)
public class TarkovInventoryMod {
    public static final String MODID = "tarkovinventory";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TarkovInventoryMod(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENTS.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        modBus.addListener(ModNetwork::registerPayloads);
    }
}
