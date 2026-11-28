package com.kltyton.eden_realm.client.renderer.entity.passive.pegasus;

import com.kltyton.eden_realm.client.renderer.entity.mount.FlyingMountRenderState;
import com.kltyton.eden_realm.client.animation.pegasus.PegasusAttention.Frame;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import org.jspecify.annotations.Nullable;

public class PegasusRenderState extends FlyingMountRenderState {
    public boolean doubleSaddle;
    public @Nullable Frame attention;
    public @Nullable IceCrystalPegasus particleEntity;
}
