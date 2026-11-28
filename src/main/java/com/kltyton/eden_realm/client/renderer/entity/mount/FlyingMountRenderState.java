package com.kltyton.eden_realm.client.renderer.entity.mount;

import com.kltyton.eden_realm.client.animation.pose.EntityPoseFrame;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

public class FlyingMountRenderState extends LivingEntityRenderState {
    public boolean flying;
    public float flightPitch;
    public float bank;
    public @Nullable EntityPoseFrame poseFrame;
}
