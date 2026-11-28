package com.kltyton.eden_realm.client.renderer.entity.passive.pegasus;

import com.geckolib.constant.DataTickets;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.CustomBoneTextureGeoLayer;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.client.animation.pegasus.PegasusAttention;
import com.kltyton.eden_realm.client.particle.pegasus.PegasusHoofVfx;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.client.renderer.entity.mount.AnimatedMountRenderer;
import com.kltyton.eden_realm.client.renderer.entity.layer.PupilApertureLayer;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import java.util.Set;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class IceCrystalPegasusRenderer<R extends PegasusRenderState & GeoRenderState>
        extends AnimatedMountRenderer<IceCrystalPegasus, R> {
    private static final ControllerState[] NO_CONTROLLERS = new ControllerState[0];
    private static final String BLINK_CLIP = "animation.ice_crystal_pegasus.blink";
    private static final String FACE_IDLE_CLIP = "animation.ice_crystal_pegasus.face_idle";
    private static final Set<String> FACE_BONES = Set.of(
            "look_eye_left", "look_eye_right", "pupil_left", "pupil_right",
            "brow_left", "brow_right", "eyelid_left", "eyelid_right");
    private final PegasusAttention attention = new PegasusAttention();

    public IceCrystalPegasusRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ERConstants.id("passive/ice_crystal_pegasus")), "body");
        shadowRadius = 0.65F;
        var eyeAperture = PupilApertureLayer.Aperture.modelPixels(32.90777F, 34.78777F, -14.15682F, -11.81682F);
        withRenderLayer(new PupilApertureLayer<>(this, "head",
                Map.of("pupil_left", eyeAperture, "pupil_right", eyeAperture)));
        withRenderLayer(new CustomBoneTextureGeoLayer<IceCrystalPegasus, Void, R>(this, "double_saddle",
                ERConstants.id("textures/entity/passive/double_saddle.png")) {
            @Override
            public boolean shouldRenderBone(R state) { return state.doubleSaddle && !state.isBaby; }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public R createRenderState(IceCrystalPegasus entity, @Nullable Void relatedObject) {
        return (R) new PegasusRenderState();
    }

    @Override
    public void addRenderData(IceCrystalPegasus entity, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.doubleSaddle = entity.isSaddled();
        state.attention = attention.extract(entity, state, partialTick);
        state.particleEntity = RenderFrameClock.publishesDisplaySamples(partialTick,
                entity.level().tickRateManager().isEntityFrozen(entity)) ? entity : null;
    }

    @Override
    public void preRenderPass(RenderPassInfo<R> pass, SubmitNodeCollector renderTasks) {
        super.preRenderPass(pass, renderTasks);
        var state = pass.renderState();
        if (state.particleEntity != null) {
            var position = new Vec3(state.x, state.y, state.z).add(getRenderOffset(state));
            PegasusHoofVfx.prepare(state.particleEntity, pass, position);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(IceCrystalPegasus entity) {
        double scale = entity.getScale() * entity.getAgeScale();
        return entity.getBoundingBox().inflate(3 * scale, scale, 2 * scale);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<R> pass, float widthScale, float heightScale) {
        super.scaleModelForRender(pass, widthScale * pass.renderState().ageScale, heightScale * pass.renderState().ageScale);
    }

    @Override
    protected boolean isPoseTransitionAnimation(Animation animation) {
        String name = animation.name();
        return !BLINK_CLIP.equals(name) && !FACE_IDLE_CLIP.equals(name);
    }

    @Override
    protected boolean isPoseTransitionBone(String boneName) {
        return !FACE_BONES.contains(boneName);
    }

    @Override
    protected void adjustMountBones(RenderPassInfo<R> pass, BoneSnapshots bones) {
        if (!pass.renderState().doubleSaddle || pass.renderState().isBaby)
            bones.ifPresent("double_saddle", bone -> bone.skipRender(true));
        if (pass.renderState().isBaby)
            bones.ifPresent("head", bone -> bone.setScale(bone.getScaleX() * 1.4F, bone.getScaleY() * 1.4F, bone.getScaleZ() * 1.4F));
        hideCollapsedEyelid(bones, "eyelid_left");
        hideCollapsedEyelid(bones, "eyelid_right");
        if (pass.renderState().attention != null) {
            boolean gesture = false;
            for (ControllerState controller : pass.renderState().getOrDefaultGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES, NO_CONTROLLERS)) {
                String name = controller.animationPoint().animation().name();
                gesture |= name.endsWith(".eat") || name.endsWith(".tame_failed") || name.contains(".jump_")
                        || name.endsWith(".swim") || name.endsWith(".dive");
            }
            attention.apply(pass.renderState().attention, bones, gesture);
        }
    }

    private static void hideCollapsedEyelid(BoneSnapshots bones, String name) {
        bones.ifPresent(name, bone -> {
            if (bone.getScaleY() == 0) bone.skipRender(true);
        });
    }
}
