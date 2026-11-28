package com.kltyton.eden_realm.client.renderer.entity.mount;

import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import org.jspecify.annotations.Nullable;

/** Resolves a shared seat pose independently of whether the camera follows it. */
public interface AnimatedSeatSource {
    @Nullable MountSeatPose seatPose(FlyingMount mount, int seat, float partialTick);
}
