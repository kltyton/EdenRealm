package com.kltyton.eden_realm.client.renderer.entity.passive.insect;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.client.renderer.entity.mount.AnimatedMountRenderer;
import com.kltyton.eden_realm.client.renderer.entity.mount.FlyingMountRenderState;
import com.kltyton.eden_realm.common.entity.passive.insect.HerculesBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.jspecify.annotations.Nullable;

public final class HerculesBeetleRenderer<R extends FlyingMountRenderState & GeoRenderState>
        extends AnimatedMountRenderer<HerculesBeetle, R> {

    public HerculesBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ERConstants.id("passive/hercules_beetle")), "body_u");
        shadowRadius = 1.2F;
    }

    @Override
    @SuppressWarnings("unchecked")
    public R createRenderState(HerculesBeetle entity, @Nullable Void relatedObject) {
        return (R) new FlyingMountRenderState();
    }

    @Override
    protected void adjustMountBones(RenderPassInfo<R> pass, BoneSnapshots bones) {
    }
}
