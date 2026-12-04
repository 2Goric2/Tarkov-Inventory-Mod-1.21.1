package com.tarkovinventory;

import com.tarkovinventory.network.OpenInventoryPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    private ModNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                OpenInventoryPayload.TYPE,
                OpenInventoryPayload.STREAM_CODEC,
                OpenInventoryPayload::handle);
    }
}
