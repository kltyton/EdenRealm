package com.kltyton.eden_realm.client.renderer.entity.passive.unicorn;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Renders the equipped unicorn saddle's dedicated 3D geometry and texture anchored to the animated saddle bone. */
public final class UnicornSaddleLayer<R extends UnicornRenderState & GeoRenderState>
        extends GeoRenderLayer<UnicornEntity, Void, R> {
    private static final String ANCHOR_BONE = "double_saddle";

    public UnicornSaddleLayer(GeoRenderer<UnicornEntity, Void, R> renderer) {
        super(renderer);
    }

    @Override
    public void preRender(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        if (!pass.willRender()) return;
        pass.addBoneUpdater((info, bones) -> bones.ifPresent(ANCHOR_BONE, bone -> bone.skipRender(true)));
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        if (!pass.willRender()) return;
        R state = pass.renderState();
        if (state.isBaby || !state.doubleSaddle || state.saddleModel == null || state.saddleTexture == null) return;
        pass.model().getBone(ANCHOR_BONE).ifPresent(anchor -> consumer.accept(anchor, this::renderSaddle));
    }

    private void renderSaddle(RenderPassInfo<R> pass, GeoBone anchorBone, SubmitNodeCollector output) {
        R state = pass.renderState();
        if (state.saddleModel == null || state.saddleTexture == null) return;
        BakedGeoModel saddleGeo = GeckoLibResources.getBakedModels().getModel(state.saddleModel);
        if (saddleGeo == null) return;
        GeoBone rawBone = saddleGeo.getBone(ANCHOR_BONE).orElse(null);
        if (!(rawBone instanceof CuboidGeoBone saddleBone)) return;
        RenderType renderType = renderer.getRenderType(state, state.saddleTexture);
        if (renderType == null) return;

        int light = pass.packedLight();
        int overlay = pass.packedOverlay();
        int color = pass.renderColor();
        output.submitCustomGeometry(pass.poseStack(), renderType, (pose, buffer) -> {
            PoseStack posed = new PoseStack();
            posed.last().set(pose);
            anchorBone.translateAwayFromPivotPoint(posed);
            for (GeoCube cube : saddleBone.cubes) {
                posed.pushPose();
                cube.render(posed, buffer, light, overlay, color);
                posed.popPose();
            }
        });
    }
}
