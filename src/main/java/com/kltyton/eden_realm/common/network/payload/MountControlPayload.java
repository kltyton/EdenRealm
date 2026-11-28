package com.kltyton.eden_realm.common.network.payload;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MountControlPayload(int entityId, int controls, boolean takeoff) implements CustomPacketPayload {
    public static final Type<MountControlPayload> TYPE = new Type<>(ERConstants.id("mount_controls"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MountControlPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MountControlPayload::entityId,
            ByteBufCodecs.VAR_INT, MountControlPayload::controls,
            ByteBufCodecs.BOOL, MountControlPayload::takeoff, MountControlPayload::new);

    @Override
    public Type<MountControlPayload> type() { return TYPE; }

    public static void handle(MountControlPayload payload, IPayloadContext context) {
        var player = context.player();
        if (player.getVehicle() instanceof FlyingMount mount && mount.mountEntity().getId() == payload.entityId()) {
            mount.acceptControls(player, payload.controls(), payload.takeoff());
        }
    }
}
