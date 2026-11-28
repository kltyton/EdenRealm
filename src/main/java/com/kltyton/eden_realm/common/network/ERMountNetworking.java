package com.kltyton.eden_realm.common.network;

import com.kltyton.eden_realm.common.network.payload.MountControlPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ERMountNetworking {
    private ERMountNetworking() { }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(MountControlPayload.TYPE, MountControlPayload.CODEC, MountControlPayload::handle);
    }
}
