package com.kltyton.eden_realm.common.entity.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

/** Keeps one-tick historical render samples from reversing a live animation timeline. */
public final class StableAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    public StableAnimationController(String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(name, transitionTicks, handler);
    }

    @Override
    protected boolean checkControllerState(T entity, GeoRenderState state, AnimatableManager<T> manager, GeoModel<T> model) {
        double previousAge = lastAnimatableAge;
        double currentAge = state.getAnimatableAge();
        if (currentAge >= previousAge || currentAge < previousAge - 1)
            return super.checkControllerState(entity, state, manager, model);
        lastAnimatableAge = currentAge;
        try {
            return super.checkControllerState(entity, state, manager, model);
        } finally {
            lastAnimatableAge = previousAge;
        }
    }
}
