package com.kltyton.eden_realm.client.renderer.entity.mount;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.kltyton.eden_realm.client.animation.pose.BonePoseTransition;
import com.kltyton.eden_realm.client.animation.pose.BonePoseTransition.Channel;
import com.kltyton.eden_realm.client.animation.pose.EntityPoseFrame;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock.Purpose;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.mojang.blaze3d.vertex.PoseStack;

import java.util.Map;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.WeakHashMap;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Shares posed bones and the seat carrier across camera, passenger and entity passes.
 */
public abstract class AnimatedMountRenderer<T extends Mob & GeoEntity & FlyingMount,
        R extends FlyingMountRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> implements AnimatedSeatSource {
    private static final ControllerState[] NO_CONTROLLERS = new ControllerState[0];

    private static final class Frame {
        final EntityPoseFrame pose = new EntityPoseFrame();
        long seatFrame = -1;
        float seatPartialTick;
        int seatTick;
        boolean preparing;
        final Map<Integer, MountSeatPose> seats = new HashMap<>();
        @Nullable BakedGeoModel seatModel;
        @Nullable Identifier seatResource;
        @Nullable Matrix4f carrier;
        final Quaternionf carrierRotation = new Quaternionf();

    }

    private final Map<T, EnumMap<Purpose, Frame>> frames = new WeakHashMap<>();
    private final String seatBone;

    protected AnimatedMountRenderer(EntityRendererProvider.Context context, GeoModel<T> model, String seatBone) {
        super(context, model);
        this.seatBone = seatBone;
    }

    private Frame frameFor(T entity, float partialTick) {
        Purpose purpose = RenderFrameClock.purposeFor(partialTick, entity.level().tickRateManager().isEntityFrozen(entity));
        return frames.computeIfAbsent(entity, _ -> new EnumMap<>(Purpose.class)).computeIfAbsent(purpose, _ -> new Frame());
    }

    @Override
    public void addRenderData(T entity, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.flying = entity.isFlying();
        state.flightPitch = state.flying ? entity.visualPitch(partialTick) : 0;
        state.bank = state.flying ? entity.bank(partialTick) : 0;
        Frame frame = frameFor(entity, partialTick);
        state.poseFrame = frame.pose;
    }

    @Override
    public void applyAnimationControllers(RenderPassInfo<R> pass, BoneSnapshots bones) {
        EntityPoseFrame frame = pass.renderState().poseFrame;
        boolean cached = frame != null && frame.matches(pass.model(), pass.renderState().getAnimatableAge());
        if (cached) frame.apply(bones);
        else super.applyAnimationControllers(pass, bones);
    }

    @Override
    public final void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
        EntityPoseFrame frame = pass.renderState().poseFrame;
        double age = pass.renderState().getAnimatableAge();
        if (frame != null && frame.matches(pass.model(), age)) return;
        bones.ifPresent("root", bone -> {
            bone.setRotX(bone.getRotX() - pass.renderState().flightPitch * Mth.DEG_TO_RAD);
            bone.setRotZ(bone.getRotZ() + pass.renderState().bank * Mth.DEG_TO_RAD);
        });
        if (frame != null) {
            BonePoseTransition transition = frame.transition(pass.model());
            StringBuilder animation = new StringBuilder();
            for (ControllerState controller : pass.renderState().getOrDefaultGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES, NO_CONTROLLERS)) {
                Animation clip = controller.animationPoint().animation();
                if (isPoseTransitionAnimation(clip)) animation.append(clip.name()).append('|');
            }
            String key = animation.toString();
            transition.beginFrame(age, key, pass.renderState().flying);
            pass.model().boneLookup().get().keySet().forEach(name -> {
                if (!isPoseTransitionBone(name)) return;
                bones.ifPresent(name, bone -> {
                    bone.setRotation(transition.blend(name, Channel.ROTATION_X, bone.getRotX()),
                            transition.blend(name, Channel.ROTATION_Y, bone.getRotY()), transition.blend(name, Channel.ROTATION_Z, bone.getRotZ()));
                    bone.setTranslation(transition.blend(name, Channel.TRANSLATION_X, bone.getTranslateX()),
                            transition.blend(name, Channel.TRANSLATION_Y, bone.getTranslateY()), transition.blend(name, Channel.TRANSLATION_Z, bone.getTranslateZ()));
                    bone.setScale(transition.blend(name, Channel.SCALE_X, bone.getScaleX()),
                            transition.blend(name, Channel.SCALE_Y, bone.getScaleY()), transition.blend(name, Channel.SCALE_Z, bone.getScaleZ()));
                });
            });
        }
        adjustMountBones(pass, bones);
        if (frame != null) frame.capture(pass.model(), age, bones);
    }

    /**
     * Keep independent facial clips out of the shared locomotion transition key.
     */
    protected boolean isPoseTransitionAnimation(Animation animation) {
        return true;
    }

    /**
     * Keep independently timed facial bones out of the shared pose blend.
     */
    protected boolean isPoseTransitionBone(String boneName) {
        return true;
    }

    protected abstract void adjustMountBones(RenderPassInfo<R> pass, BoneSnapshots bones);

    @Override
    @SuppressWarnings("unchecked")
    public final @Nullable MountSeatPose seatPose(FlyingMount mount, int seat, float partialTick) {
        // EntityRenderDispatcher supplies this renderer for the same concrete entity type.
        T entity = (T) mount.mountEntity();
        Frame frame = frameFor(entity, partialTick);
        // Compile-state callbacks may request the same seat while its animation is being extracted.
        if (frame.preparing) return null;
        BakedGeoModel model = frame.seatResource == null ? null : getGeoModel().getBakedModel(frame.seatResource);
        boolean miss = frame.carrier == null || frame.seatFrame != RenderFrameClock.current()
                || frame.seatTick != entity.tickCount || frame.seatPartialTick != partialTick || frame.seatModel != model;
        if (miss) {
            frame.preparing = true;
            try {
                R state = createAttachmentState(entity, partialTick);
                frame.seatResource = getGeoModel().getModelResource(state);
                PoseStack pose = new PoseStack();
                RenderPassInfo<R> pass = RenderPassInfo.create(this, state, pose, new CameraRenderState(), false);
                scaleModelForRender(pass, 1, 1);
                adjustRenderPose(pass);
                pass.captureModelRenderPose();
                pose.last().pose().getUnnormalizedRotation(frame.carrierRotation).normalize();
                var body = pass.model().getBone(seatBone).orElseThrow();
                Matrix4f carrier = new Matrix4f();
                pass.renderPosed(() -> {
                    PoseStack orientation = new PoseStack();
                    rotateToBone(body, orientation);
                    frame.carrierRotation.mul(orientation.last().pose().getUnnormalizedRotation(new Quaternionf())).normalize();
                    RenderUtil.transformToBone(pose, body);
                    pose.translate(-body.pivotX() / 16, -body.pivotY() / 16, -body.pivotZ() / 16);
                    carrier.set(pose.last().pose());
                });
                frame.carrier = carrier;
                frame.seats.clear();
                frame.seatFrame = RenderFrameClock.current();
                frame.seatTick = entity.tickCount;
                frame.seatPartialTick = partialTick;
                frame.seatModel = pass.model();
            } finally {
                frame.preparing = false;
            }
        }
        return frame.seats.computeIfAbsent(seat, index -> {
            Vec3 anchor = mount.seatAnchor(index);
            Matrix4f transform = new Matrix4f(frame.carrier)
                    .translate((float) anchor.x / 16, (float) anchor.y / 16, (float) anchor.z / 16);
            Vec3 position = new Vec3(Mth.lerp(partialTick, entity.xOld, entity.getX()),
                    Mth.lerp(partialTick, entity.yOld, entity.getY()), Mth.lerp(partialTick, entity.zOld, entity.getZ()));
            return new MountSeatPose(transform, frame.carrierRotation, position);
        });
    }

    /** Accumulate rotations in GeckoLib order without importing ancestor scale or shear. */
    private static void rotateToBone(GeoBone bone, PoseStack orientation) {
        if (bone.parent() != null) rotateToBone(bone.parent(), orientation);
        RenderUtil.translateAndRotateMatrixForBone(orientation, bone);
    }

    /**
     * Only animation inputs: camera sampling must not extract shadows, names, leashes or lighting.
     */
    private R createAttachmentState(T entity, float partialTick) {
        R state = createRenderState(entity, (Void) null);
        state.entityType = entity.getType();
        state.x = Mth.lerp(partialTick, entity.xOld, entity.getX());
        state.y = Mth.lerp(partialTick, entity.yOld, entity.getY());
        state.z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        state.partialTick = partialTick;
        state.ageInTicks = entity.tickCount + partialTick;
        state.isInvisible = entity.isInvisible();
        state.boundingBoxWidth = entity.getBbWidth();
        state.boundingBoxHeight = entity.getBbHeight();
        state.eyeHeight = entity.getEyeHeight();
        extractLivingEntityRenderState(entity, state, partialTick, itemModelResolver);
        // Keep GeckoLib's model/layer data and compile-state callbacks in its native animation pipeline.
        fillRenderState(entity, null, state, partialTick);
        return state;
    }
}
