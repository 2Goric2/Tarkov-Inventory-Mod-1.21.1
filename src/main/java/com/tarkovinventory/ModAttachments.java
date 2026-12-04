package com.tarkovinventory;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TarkovInventoryMod.MODID);

    /**
     * Persisted gear inventory of a player. {@code ItemStackHandler} implements
     * {@code INBTSerializable<CompoundTag>}, which is exactly what
     * {@link AttachmentType#serializable(java.util.function.Supplier)} expects.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EquipmentInventory>> EQUIPMENT =
            ATTACHMENTS.register("equipment",
                    () -> AttachmentType.serializable(EquipmentInventory::new)
                            .copyOnDeath()
                            .build());

    private ModAttachments() {
    }

    public static EquipmentInventory get(Player player) {
        return player.getData(EQUIPMENT);
    }
}
