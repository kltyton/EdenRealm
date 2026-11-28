package com.kltyton.eden_realm.mixin.client;

import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bounds shared display-pose ownership to the camera, extraction and rendering of one frame. */
@Mixin(GameRenderer.class)
abstract class RenderFrameMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void edenRealm$beginPoseFrame(DeltaTracker deltaTracker, CallbackInfo ci) {
        RenderFrameClock.beginFrame(deltaTracker.getGameTimeDeltaPartialTick(true));
    }

    @WrapMethod(method = "update")
    private void edenRealm$updatePoseFrame(DeltaTracker tracker, Operation<Void> original) {
        try { original.call(tracker); }
        catch (RuntimeException | Error failure) {
            RenderFrameClock.endFrame();
            throw failure;
        }
    }

    @WrapMethod(method = "extract")
    private void edenRealm$extractPoseFrame(DeltaTracker tracker, boolean advance, Operation<Void> original) {
        try { original.call(tracker, advance); }
        catch (RuntimeException | Error failure) {
            RenderFrameClock.endFrame();
            throw failure;
        }
    }

    @WrapMethod(method = "render")
    private void edenRealm$endPoseFrame(DeltaTracker tracker, boolean advance, Operation<Void> original) {
        try { original.call(tracker, advance); }
        finally {
            RenderFrameClock.endFrame();
        }
    }
}
