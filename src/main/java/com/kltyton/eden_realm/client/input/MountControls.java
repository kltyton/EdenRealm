package com.kltyton.eden_realm.client.input;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightControls;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.network.payload.MountControlPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = ERConstants.MOD_ID, value = Dist.CLIENT)
public final class MountControls {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(ERConstants.id("mounts"));
    private static final KeyMapping TAKEOFF = new KeyMapping("key.eden_realm.mount_takeoff", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY);
    private static final KeyMapping DESCEND = new KeyMapping("key.eden_realm.mount_descend", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, CATEGORY);
    private static FlyingMount previousMount;
    private static int previousControls = -1;

    private MountControls() { }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(TAKEOFF);
        event.register(DESCEND);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        boolean takeoff = false;
        while (TAKEOFF.consumeClick()) takeoff = true;
        if (client.player == null || !(client.player.getVehicle() instanceof FlyingMount mount)
                || mount.mountEntity().getControllingPassenger() != client.player) {
            previousMount = null;
            previousControls = -1;
            return;
        }
        Mob horse = mount.mountEntity();
        int controls = 0;
        if (client.gui.screen() == null) {
            if (client.options.keyJump.isDown()) controls |= FlightControls.ASCEND;
            if (DESCEND.isDown()) controls |= FlightControls.DESCEND;
            if (client.options.keySprint.isDown()) controls |= FlightControls.ACCELERATE;
            if (client.options.keyUse.isDown() && !client.player.isUsingItem()) controls |= FlightControls.LEVEL_PITCH;
            if (Math.abs(client.player.zza) > 0.01F || Math.abs(client.player.xxa) > 0.01F) controls |= FlightControls.MOVING;
            if (client.player.zza > 0.01F) controls |= FlightControls.FORWARD;
        } else takeoff = false;
        if (mount != previousMount || controls != previousControls || takeoff) {
            mount.acceptControls(client.player, controls, false);
            ClientPacketDistributor.sendToServer(new MountControlPayload(horse.getId(), controls, takeoff));
            previousMount = mount;
            previousControls = controls;
        }
    }
}
