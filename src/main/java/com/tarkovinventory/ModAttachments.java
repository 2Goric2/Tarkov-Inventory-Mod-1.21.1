package com.tarkovinventory;

import com.tarkovinventory.health.BodyHealth;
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

    /**
     * Six-zone body health. It is persisted, but intentionally not copied on
     * death: every respawn starts with a fresh 100 HP per zone. NeoForge 1.21.1
     * has no built-in attachment sync, so {@link ModNetwork#syncBodyHealth}
     * sends a snapshot to the owning client.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BodyHealth>> BODY_HEALTH =
            ATTACHMENTS.register("body_health",
                    () -> AttachmentType.serializable(BodyHealth::new)
                            .build());

    private ModAttachments() {
    }

    public static EquipmentInventory get(Player player) {
        return player.getData(EQUIPMENT);
    }

    public static BodyHealth getBodyHealth(Player player) {
        return player.getData(BODY_HEALTH);
    }
}
