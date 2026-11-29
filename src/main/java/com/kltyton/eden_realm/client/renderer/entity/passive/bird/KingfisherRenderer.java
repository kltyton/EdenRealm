package com.kltyton.eden_realm.client.renderer.entity.passive.bird;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.passive.bird.Kingfisher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class KingfisherRenderer extends GeoEntityRenderer<Kingfisher, LivingEntityRenderState> {
    public KingfisherRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ERConstants.id("passive/kingfisher")));
        shadowRadius = 0.3F;
    }
}
