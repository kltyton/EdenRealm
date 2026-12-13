package com.kltyton.eden_realm.client.renderer.entity.passive.capybara;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.passive.capybara.Capybara;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class CapybaraRenderer extends GeoEntityRenderer<Capybara, LivingEntityRenderState> {
    public CapybaraRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ERConstants.id("passive/capybara")));
        shadowRadius = 0.55F;
    }
}
