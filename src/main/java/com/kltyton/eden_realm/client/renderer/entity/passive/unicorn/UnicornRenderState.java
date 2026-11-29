package com.kltyton.eden_realm.client.renderer.entity.passive.unicorn;

import com.kltyton.eden_realm.client.animation.unicorn.UnicornAttention.Frame;
import com.kltyton.eden_realm.client.renderer.entity.mount.FlyingMountRenderState;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class UnicornRenderState extends FlyingMountRenderState {
    public UnicornVariant variant = UnicornVariant.BLUE_FEATHER;
    public boolean doubleSaddle;
    public @Nullable Identifier saddleModel;
    public @Nullable Identifier saddleTexture;
    public @Nullable Frame attention;
    public @Nullable UnicornEntity particleEntity;
}
