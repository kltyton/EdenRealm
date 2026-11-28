package com.kltyton.eden_realm.mixin.client;

import com.kltyton.eden_realm.client.renderer.entity.mount.MountRiderPose;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.jspecify.annotations.Nullable;

/** Moves the camera origin to the animated seat before native third-person collision clipping. */
@Mixin(Camera.class)
abstract class MountCameraMixin {
    @Shadow private @Nullable Entity entity;

    @ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
    private void edenRealm$animatedSeat(Args args, float partialTick) {
        if (entity == null) return;
        Vec3 original = new Vec3(args.get(0), args.get(1), args.get(2));
        double eyeHeight = original.y - Mth.lerp(partialTick, entity.yo, entity.getY());
        Vec3 position = MountRiderPose.cameraPosition(entity, partialTick, eyeHeight, original);
        args.set(0, position.x);
        args.set(1, position.y);
        args.set(2, position.z);
    }
}
