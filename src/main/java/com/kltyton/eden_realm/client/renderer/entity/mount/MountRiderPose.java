package com.kltyton.eden_realm.client.renderer.entity.mount;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** Attaches rider models in every gait; only an actual flight attaches the camera. */
@EventBusSubscriber(modid = ERConstants.MOD_ID, value = Dist.CLIENT)
public final class MountRiderPose {
    private static final ContextKey<Quaternionf> ROTATION = new ContextKey<>(ERConstants.id("mount_rider_rotation"));

    private MountRiderPose() { }

    private static @Nullable MountSeatPose sample(Entity passenger, float partialTick) {
        if (!(passenger.getVehicle() instanceof FlyingMount mount)) return null;
        var horse = mount.mountEntity();
        int seat = horse.getPassengers().indexOf(passenger);
        if (seat < 0) return null;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(horse);
        if (!(renderer instanceof AnimatedSeatSource seatSource)) return null;
        return seatSource.seatPose(mount, seat, partialTick);
    }

    @SubscribeEvent
    public static void register(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Entity passenger = avatar;
                MountSeatPose seat = sample(passenger, state.partialTick);
                if (seat == null) return;
                Vec3 attachment = passenger.getAttachments().get(EntityAttachment.VEHICLE, 0, 180);
                state.passengerOffset = seat.riderPosition(attachment).subtract(state.x, state.y, state.z);
                state.setRenderData(ROTATION, seat.riderRotation(state.bodyRot));
            }
        });
    }

    @SubscribeEvent
    public static void render(RenderPlayerEvent.Pre<?> event) {
        Quaternionf rotation = event.getRenderState().getRenderData(ROTATION);
        if (rotation != null) event.getPoseStack().mulPose(rotation);
    }

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Entity passenger = event.getCamera().entity();
        if (passenger == null || !(passenger.getVehicle() instanceof FlyingMount mount) || !mount.isFlying()) return;
        float partialTick = (float) event.getPartialTick();
        MountSeatPose seat = sample(passenger, partialTick);
        if (seat != null) event.setRoll(event.getRoll() + seat.cameraRoll(event.getYaw(), event.getPitch()));
    }

    public static Vec3 cameraPosition(Entity passenger, float partialTick, double eyeHeight, Vec3 original) {
        if (!(passenger.getVehicle() instanceof FlyingMount mount) || !mount.isFlying()) return original;
        MountSeatPose seat = sample(passenger, partialTick);
        if (seat == null) return original;
        Vec3 attachment = passenger.getAttachments().get(EntityAttachment.VEHICLE, 0, 180);
        return seat.eyePosition(attachment, eyeHeight);
    }

}
