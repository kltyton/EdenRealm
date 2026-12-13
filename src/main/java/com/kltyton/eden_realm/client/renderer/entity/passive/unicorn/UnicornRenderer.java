package com.kltyton.eden_realm.client.renderer.entity.passive.unicorn;

import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.client.animation.unicorn.UnicornAttention;
import com.kltyton.eden_realm.client.particle.unicorn.UnicornVfx;
import com.kltyton.eden_realm.client.renderer.entity.layer.PupilApertureLayer;
import com.kltyton.eden_realm.client.renderer.entity.mount.AnimatedMountRenderer;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant;
import com.kltyton.eden_realm.registry.ERItems;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class UnicornRenderer<R extends UnicornRenderState & GeoRenderState>
        extends AnimatedMountRenderer<UnicornEntity, R> {
    private static final ControllerState[] NO_CONTROLLERS = new ControllerState[0];
    private static final Set<String> FACE_BONES = Set.of(
            "look_eye_left", "look_eye_right", "pupil_left", "pupil_right",
            "brow_left", "brow_right", "eyelid_left", "eyelid_right");
    private final UnicornAttention attention = new UnicornAttention();

    public UnicornRenderer(EntityRendererProvider.Context context) {
        super(context, new UnicornGeoModel(), "body");
        shadowRadius = 0.65F;
        var adultAperture = PupilApertureLayer.Aperture.modelPixels(32.90777F, 34.78777F, -14.15682F, -11.81682F);
        var babyLeftAperture = PupilApertureLayer.Aperture.frontModelPixels(1.422F, 4.078F, 19.702F, 22.407F);
        var babyRightAperture = PupilApertureLayer.Aperture.frontModelPixels(-4.077F, -1.422F, 19.702F, 22.407F);
        Map<String, PupilApertureLayer.Aperture> adultEyes = Map.of("pupil_left", adultAperture, "pupil_right", adultAperture);
        Map<String, PupilApertureLayer.Aperture> babyEyes = Map.of("pupil_left", babyLeftAperture, "pupil_right", babyRightAperture);
        withRenderLayer(new PupilApertureLayer<>(this, "head", state -> state.isBaby ? babyEyes : adultEyes));
        withRenderLayer(new UnicornSaddleLayer<>(this));
    }

    @Override
    @SuppressWarnings("unchecked")
    public R createRenderState(UnicornEntity entity, @Nullable Void relatedObject) {
        return (R) new UnicornRenderState();
    }

    @Override
    public void addRenderData(UnicornEntity entity, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.variant = entity.variant();
        state.doubleSaddle = entity.isSaddled();
        if (state.doubleSaddle && !entity.isBaby()) {
            ItemStack saddleStack = entity.getItemBySlot(EquipmentSlot.SADDLE);
            UnicornVariant saddleVariant = ERItems.unicornSaddleVariant(saddleStack);
            if (saddleVariant != null) {
                state.saddleModel = saddleVariant.saddleModel();
                state.saddleTexture = saddleVariant.saddleTexture();
            } else {
                state.saddleModel = UnicornVariant.DEFAULT_SADDLE_MODEL;
                state.saddleTexture = UnicornVariant.DEFAULT_SADDLE_TEXTURE;
            }
        } else {
            state.saddleModel = null;
            state.saddleTexture = null;
        }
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
            UnicornVfx.prepare(state.particleEntity, pass, position);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(UnicornEntity entity) {
        double scale = entity.getScale() * entity.getAgeScale();
        return entity.getBoundingBox().inflate(3 * scale, scale, 2 * scale);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<R> pass, float widthScale, float heightScale) {
        // Baby models already have authored baby proportions; keep 1.0 render scale when baby model is active.
        float scale = pass.renderState().isBaby ? 1.0F : pass.renderState().ageScale;
        super.scaleModelForRender(pass, widthScale * scale, heightScale * scale);
    }

    @Override
    protected boolean isPoseTransitionAnimation(Animation animation) {
        String name = animation.name();
        return !name.endsWith(".blink") && !name.endsWith(".face_idle");
    }

    @Override
    protected boolean isPoseTransitionBone(String boneName) {
        return !FACE_BONES.contains(boneName);
    }

    @Override
    protected void adjustMountBones(RenderPassInfo<R> pass, BoneSnapshots bones) {
        if (!pass.renderState().doubleSaddle || pass.renderState().isBaby) {
            bones.ifPresent("double_saddle", bone -> bone.skipRender(true));
        }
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

    private static final class UnicornGeoModel extends GeoModel<UnicornEntity> {
        private static final Identifier ADULT_ANIMATION = ERConstants.id("entity/passive/unicorn/unicorn_adult");
        private static final Identifier BABY_ANIMATION = ERConstants.id("entity/passive/unicorn/unicorn_baby");

        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            if (renderState instanceof UnicornRenderState state) {
                return state.isBaby ? state.variant.babyModel() : state.variant.adultModel();
            }
            return UnicornVariant.BLUE_FEATHER.adultModel();
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            if (renderState instanceof UnicornRenderState state) {
                return state.isBaby ? state.variant.babyTexture() : state.variant.adultTexture();
            }
            return UnicornVariant.BLUE_FEATHER.adultTexture();
        }

        @Override
        public Identifier getAnimationResource(UnicornEntity animatable) {
            return animatable.isBaby() ? BABY_ANIMATION : ADULT_ANIMATION;
        }
    }
}
