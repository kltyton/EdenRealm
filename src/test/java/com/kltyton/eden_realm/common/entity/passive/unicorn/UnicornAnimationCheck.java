package com.kltyton.eden_realm.common.entity.passive.unicorn;

import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.loading.definition.animation.ActorAnimations;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonObject;
import com.kltyton.eden_realm.client.animation.attention.LookMotion;
import com.kltyton.eden_realm.client.animation.pose.BonePoseTransition;
import com.kltyton.eden_realm.client.animation.pose.BonePoseTransition.Channel;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock.Purpose;
import com.kltyton.eden_realm.client.renderer.entity.layer.PupilApertureLayer;
import com.kltyton.eden_realm.client.renderer.entity.layer.PupilApertureLayer.Aperture;
import com.kltyton.eden_realm.client.renderer.entity.mount.MountSeatPose;
import com.kltyton.eden_realm.common.entity.mount.flight.AirborneFlightTrigger;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class UnicornAnimationCheck {
    private static final String ADULT_ANIM_PATH =
            "/assets/eden_realm/geckolib/animations/entity/passive/unicorn/unicorn_adult.animation.json";
    private static final String BABY_ANIM_PATH =
            "/assets/eden_realm/geckolib/animations/entity/passive/unicorn/unicorn_baby.animation.json";
    private static final Set<String> ADULT_LOCATORS = Set.of(
            "hoof_fx_front_left", "hoof_fx_front_right", "hoof_fx_rear_left", "hoof_fx_rear_right");
    private static final Set<String> BABY_LOCATORS = Set.of(
            "hoof_fx_front_left", "hoof_fx_front_right", "hoof_fx_rear_left", "hoof_fx_rear_right");

    private UnicornAnimationCheck() { }

    public static void main(String[] args) throws IOException {
        checkAdultAnimations();
        checkBabyAnimations();
        checkVariantCapabilities();
        checkTransitions();
        checkAttention();
        checkPupilAperture();
        checkGroundGait();
        checkFold();
        checkSeatPose();
        checkAirborneDeployment();
        checkPoseSampling();
        checkSaddleGeometriesAndTextures();
    }

    private static void checkSaddleGeometriesAndTextures() throws IOException {
        checkSaddleAsset(UnicornVariant.DEFAULT_SADDLE_MODEL, UnicornVariant.DEFAULT_SADDLE_TEXTURE, 24);
        int authoredCount = 0;
        for (UnicornVariant variant : UnicornVariant.values()) {
            requireResource("/assets/eden_realm/" + variant.adultTexture().getPath());
            requireResource("/assets/eden_realm/" + variant.babyTexture().getPath());
            int expectedCubes = variant.hasAuthoredSaddleModel() ? 26 : 24;
            checkSaddleAsset(variant.saddleModel(), variant.saddleTexture(), expectedCubes);
            if (variant.hasAuthoredSaddleModel()) authoredCount++;
        }
        System.out.println("Unicorn saddle models passed native GeckoLib baking: 1 base (24 cubes) + "
                + authoredCount + " elemental (26 cubes)");
    }

    private static void checkSaddleAsset(Identifier modelId, Identifier textureId, int expectedCubes) throws IOException {
        requireResource("/assets/eden_realm/" + textureId.getPath());
        String geoPath = "/assets/eden_realm/geckolib/models/" + modelId.getPath() + ".geo.json";
        try (var stream = UnicornAnimationCheck.class.getResourceAsStream(geoPath)) {
            if (stream == null) throw new AssertionError("Missing unicorn saddle geometry: " + geoPath);
            Geometry geometry = Geometry.GSON.fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), Geometry.class);
            var baked = geometry.bake(modelId);
            var bone = baked.getBone("double_saddle")
                    .orElseThrow(() -> new AssertionError("Missing double_saddle bone in " + geoPath));
            if (!(bone instanceof CuboidGeoBone cuboid) || cuboid.cubes.length != expectedCubes) {
                throw new AssertionError("Unexpected cube count in " + geoPath + ": expected " + expectedCubes);
            }
        }
    }

    private static void requireResource(String path) {
        if (UnicornAnimationCheck.class.getResource(path) == null) {
            throw new AssertionError("Missing unicorn texture resource: " + path);
        }
    }

    private static void checkAdultAnimations() throws IOException {
        try (var stream = UnicornAnimationCheck.class.getResourceAsStream(ADULT_ANIM_PATH)) {
            if (stream == null) throw new AssertionError("Missing adult unicorn animation resource: " + ADULT_ANIM_PATH);
            var definitions = ActorAnimations.GSON.fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), ActorAnimations.class);
            if (!definitions.animations().containsKey("animation.unicorn.dive")) {
                throw new AssertionError("Missing unicorn dive animation definition");
            }
            var baked = definitions.bake(
                    Identifier.fromNamespaceAndPath("eden_realm", "entity/passive/unicorn/unicorn_adult"),
                    MathParser.create());
            var missing = new HashSet<>(definitions.animations().keySet());
            missing.removeAll(baked.animations().keySet());
            if (!missing.isEmpty()) throw new AssertionError("GeckoLib could not bake adult unicorn animations: " + missing);
            checkNativeHoverInterpolation(baked.animations().get("animation.unicorn.hover"));
            checkNativeHoverInterpolation(baked.animations().get("animation.unicorn.hover_wings"));
            checkAuthoredFlightAndFace(baked.animations().get("animation.unicorn.glide"),
                    baked.animations().get("animation.unicorn.dive"),
                    baked.animations().get("animation.unicorn.blink"),
                    baked.animations().get("animation.unicorn.face_idle"));
            System.out.println("Adult unicorn animations passed native GeckoLib baking: " + baked.animations().size());
        }
    }

    private static void checkBabyAnimations() throws IOException {
        try (var stream = UnicornAnimationCheck.class.getResourceAsStream(BABY_ANIM_PATH)) {
            if (stream == null) throw new AssertionError("Missing baby unicorn animation resource: " + BABY_ANIM_PATH);
            var definitions = ActorAnimations.GSON.fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), ActorAnimations.class);
            for (String required : new String[]{
                    "animation.unicorn_baby.idle",
                    "animation.unicorn_baby.walk",
                    "animation.unicorn_baby.run",
                    "animation.unicorn_baby.fly",
                    "animation.unicorn_baby.blink",
                    "animation.unicorn_baby.face_idle"
            }) {
                if (!definitions.animations().containsKey(required)) {
                    throw new AssertionError("Missing baby unicorn animation definition: " + required);
                }
            }
            var baked = definitions.bake(
                    Identifier.fromNamespaceAndPath("eden_realm", "entity/passive/unicorn/unicorn_baby"),
                    MathParser.create());
            var missing = new HashSet<>(definitions.animations().keySet());
            missing.removeAll(baked.animations().keySet());
            if (!missing.isEmpty()) throw new AssertionError("GeckoLib could not bake baby unicorn animations: " + missing);
            System.out.println("Baby unicorn animations passed native GeckoLib baking: " + baked.animations().size());
        }
    }

    private static void checkVariantCapabilities() {
        if (UnicornVariant.values().length != 7) {
            throw new AssertionError("Expected 7 unicorn variants, found " + UnicornVariant.values().length);
        }
        for (UnicornVariant variant : UnicornVariant.values()) {
            boolean expectedFrost = variant == UnicornVariant.ICE_CRYSTAL;
            if (variant.hasFrostWalker() != expectedFrost) {
                throw new AssertionError("Unexpected Frost Walker capability for " + variant + ": " + variant.hasFrostWalker());
            }
        }
        System.out.println("Unicorn variant capabilities passed: only ICE_CRYSTAL has Frost Walker, BLUE_FEATHER has none");
    }

    private static void checkPoseSampling() {
        RenderFrameClock.endFrame();
        if (RenderFrameClock.purposeFor(1, false) != Purpose.AUXILIARY)
            throw new AssertionError("A full-tick query outside rendering must not own display history");
        long previousFrame = RenderFrameClock.current();
        try {
            RenderFrameClock.beginFrame(.25F);
            if (RenderFrameClock.current() != previousFrame + 1
                    || RenderFrameClock.purposeFor(.25F, false) != Purpose.DISPLAY
                    || RenderFrameClock.purposeFor(1, false) != Purpose.AUXILIARY
                    || RenderFrameClock.purposeFor(.5F, false) != Purpose.AUXILIARY)
                throw new AssertionError("Only the canonical frame time may own the displayed pose");
            if (RenderFrameClock.purposeFor(1, true) != Purpose.DISPLAY
                    || RenderFrameClock.purposeFor(.25F, true) != Purpose.AUXILIARY)
                throw new AssertionError("Frozen entities display tick-end poses without accepting another sampling time");
            if (RenderFrameClock.purposeFor(.25F, false) != Purpose.DISPLAY)
                throw new AssertionError("Auxiliary sampling must not replace the display frame time");
            RenderFrameClock.endFrame();
            if (RenderFrameClock.purposeFor(.25F, false) != Purpose.AUXILIARY
                    || RenderFrameClock.purposeFor(1, true) != Purpose.AUXILIARY)
                throw new AssertionError("Ending a frame must release display ownership");
            RenderFrameClock.beginFrame(.5F);
            if (RenderFrameClock.current() != previousFrame + 2
                    || RenderFrameClock.purposeFor(.5F, false) != Purpose.DISPLAY
                    || RenderFrameClock.purposeFor(.25F, false) != Purpose.AUXILIARY)
                throw new AssertionError("The next frame must use its own sampling time");
        } finally {
            RenderFrameClock.endFrame();
        }
        System.out.println("Mount pose sampling passed: frame ownership, auxiliary queries and frozen entities");
    }

    private static void checkSeatPose() {
        MountSeatPose level = new MountSeatPose(new Matrix4f().translation(0, 1.4375F, 0), new Quaternionf(), Vec3.ZERO);
        Vec3 attachment = new Vec3(0, 0.6, 0);
        if (Math.abs(level.riderPosition(attachment).y - 0.8375) > 0.00001
                || Math.abs(level.eyePosition(attachment, 1.62).y - 2.4575) > 0.00001)
            throw new AssertionError("Rider and camera must share the same seat and attachment offset");
        for (float pitch : new float[]{-89.9F, 0, 89.9F}) {
            if (Math.abs(level.cameraRoll(0, pitch)) > 0.001)
                throw new AssertionError("Looking up/down on a level seat must not tilt the horizon");
        }
        for (float yaw : new float[]{-179, -90, 0, 90, 179}) {
            Matrix4f banked = new Matrix4f().rotationY(-yaw * (float) Math.PI / 180)
                    .rotateZ((float) Math.PI / 6);
            Quaternionf orientation = new Quaternionf().rotationY(-yaw * (float) Math.PI / 180).rotateZ((float) Math.PI / 6);
            if (Math.abs(new MountSeatPose(banked, orientation, Vec3.ZERO).cameraRoll(yaw, 0) - 30) > 0.001)
                throw new AssertionError("Seat banking must remain continuous across mouse yaw wrapping");
        }
        MountSeatPose vertical = new MountSeatPose(new Matrix4f().rotationX((float) Math.PI / 2),
                new Quaternionf().rotationX((float) Math.PI / 2), Vec3.ZERO);
        if (Math.abs(vertical.cameraRoll(0, 0)) > 0.001)
            throw new AssertionError("Looking along the seat up axis must resolve the horizon from its left axis");
        MountSeatPose stretched = new MountSeatPose(new Matrix4f().scale(1.03F, 1, .97F).rotateX(.4F),
                new Quaternionf().rotationX(.4F), Vec3.ZERO);
        Vec3 eye = stretched.eyePosition(attachment, 1.62);
        if (Math.abs(eye.y - 1.02 * Math.cos(.4)) > .00001 || Math.abs(eye.z - 1.02 * Math.sin(.4)) > .00001)
            throw new AssertionError("Model stretch must not distort the rigid attachment orientation");
        System.out.println("Mount seat pose checks passed: rigid orientation, rider/eye offsets, mouse pitch and yaw wrap");
    }

    private static void checkAirborneDeployment() {
        AirborneFlightTrigger trigger = new AirborneFlightTrigger();
        trigger.update(0, 0, true);
        for (int tick = 1; tick <= 40; tick++) {
            double y = 6 * (1 - Math.pow(2.0 * tick / 40 - 1, 2));
            if (trigger.update(tick, y, tick == 40))
                throw new AssertionError("An ordinary high horse jump must not deploy flight at its apex or descent");
        }
        for (int tick = 41; tick <= 49; tick++) {
            if (trigger.update(tick, -.04 * Math.pow(tick - 40, 2), false))
                throw new AssertionError("A short unsupported step must not deploy flight");
        }
        if (!trigger.update(50, -4, false)) throw new AssertionError("A sustained fall must deploy flight");
        trigger.reset();
        trigger.update(100, 0, true);
        for (int tick = 1; tick <= 40; tick++) {
            double y = 6 * (1 - Math.pow(2.0 * tick / 40 - 1, 2));
            if (trigger.update(100 + tick, y, false)) throw new AssertionError("A jump arc must remain protected");
        }
        if (trigger.update(141, -.5, false) || !trigger.update(142, -1.5, false))
            throw new AssertionError("Jumping beyond a ledge must deploy only below the launch surface");
        if (trigger.update(143, -1.5, true) || trigger.update(200, -40, false))
            throw new AssertionError("Landing and discontinuous samples must reset deployment history");
        System.out.println("Automatic flight checks passed: ordinary jump, sustained fall, ledge jump and reset");
    }

    private static void checkAuthoredFlightAndFace(Animation glide, Animation dive, Animation blink, Animation faceIdle) {
        if (glide.length() != 2 || dive.length() != 2 || !glide.usedVariables().isEmpty() || !dive.usedVariables().isEmpty())
            throw new AssertionError("Glide and dive must use the supplied two-second authored keyframes");
        var facialBones = Set.of("brow_left", "brow_right", "eyelid_left", "eyelid_right");
        for (var animation : new Animation[]{blink, faceIdle}) {
            var actual = new HashSet<String>();
            for (var bone : animation.boneAnimations()) actual.add(bone.boneName());
            if (!actual.equals(facialBones))
                throw new AssertionError("Facial playback must stay separate from locomotion: " + animation.name());
        }
        if (Math.abs(blink.length() - .4167) > .00001)
            throw new AssertionError("The supplied blink duration must be retained");
        for (var bone : blink.boneAnimations()) {
            if (!bone.boneName().startsWith("eyelid_")) continue;
            for (var axis : AnimationPoint.Axis.values()) {
                for (var keyframe : axis.keyframes(bone.scaleKeyFrames())) {
                    if (keyframe.easingType() != EasingType.LINEAR)
                        throw new AssertionError("The authored linear eyelid interpolation must be retained");
                }
            }
        }
        System.out.println("Authored glide, dive and independent facial clips retained");
    }

    private static void checkNativeHoverInterpolation(Animation animation) {
        for (var bone : animation.boneAnimations()) {
            for (var transform : AnimationPoint.Transform.values()) {
                for (var axis : AnimationPoint.Axis.values()) {
                    var keyframes = axis.keyframes(transform.keyframeStack(bone));
                    if (keyframes.length == 0) continue;
                    if (keyframes[0].startTime() != 0)
                        throw new AssertionError("Hover must start at time zero: " + bone.boneName());
                    if (keyframes.length > 1) {
                        for (var keyframe : keyframes) {
                            if (keyframe.easingType() != EasingType.CATMULLROM)
                                throw new AssertionError("Authored hover easing was lost during native baking: " + bone.boneName());
                        }
                    }
                }
            }
        }
        var beginning = AnimationPoint.createFor(animation, null, LoopType.LOOP, 0);
        var wrapped = beginning.createNext(animation.length()).createNext(0);
        for (int i = 0; i < animation.boneAnimations().length; i++) {
            var first = beginning.getCurrentKeyframe(i, AnimationPoint.Transform.ROTATION, AnimationPoint.Axis.Z);
            var next = wrapped.getCurrentKeyframe(i, AnimationPoint.Transform.ROTATION, AnimationPoint.Axis.Z);
            if (first != null && (next == null || next.startTime() != 0))
                throw new AssertionError("Hover loop must restore its first native keyframe");
        }
        System.out.println("Hover native interpolation retained: " + animation.name());
    }

    private static void checkTransitions() {
        BonePoseTransition pose = new BonePoseTransition();
        pose.beginFrame(0, "hover", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 0), 0, "initial pose");
        pose.beginFrame(0.5, "fly", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 1.5F), 0, "switch carries the displayed pose");
        pose.beginFrame(1.5, "fly", true);
        float moving = pose.blend("wing", Channel.ROTATION_Z, 1.5F);
        if (!(moving > 0 && moving < 1.5F)) throw new AssertionError("Flight blend must progress between the two poses");
        pose.beginFrame(1.5, "fly", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 2), moving, "same-frame camera/rider samples are identical");
        pose.beginFrame(2, "hover", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 0), moving, "reversing during a blend must not snap");
        pose.beginFrame(3, "fly", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 1.5F), moving, "rapid W toggles retain the current pose");
        pose.beginFrame(3 + BonePoseTransition.DURATION_TICKS, "fly", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 1.5F), 1.5F, "transition reaches the running target clip");
        pose.beginFrame(4 + BonePoseTransition.DURATION_TICKS, "fly", true);
        near(pose.blend("wing", Channel.ROTATION_Z, 1.4F), 1.4F, "completed blends keep the target animation moving");

        BonePoseTransition angles = new BonePoseTransition();
        angles.beginFrame(0, "hover", true);
        angles.blend("wing", Channel.ROTATION_Y, (float) Math.PI - 0.01F);
        angles.beginFrame(1, "fly", true);
        float initial = angles.blend("wing", Channel.ROTATION_Y, (float) -Math.PI + 0.01F);
        angles.beginFrame(4, "fly", true);
        float wrapped = angles.blend("wing", Channel.ROTATION_Y, (float) -Math.PI + 0.01F);
        if (Math.abs(wrapped - initial) > 0.03F) throw new AssertionError("Wing angles must take the short path across 180 degrees");
        angles.beginFrame(30, "hover", true);
        near(angles.blend("wing", Channel.ROTATION_Y, 0.2F), 0.2F, "offscreen gaps discard stale motion");

        BonePoseTransition other = new BonePoseTransition();
        other.beginFrame(4, "hover", true);
        near(other.blend("wing", Channel.ROTATION_Z, -0.3F), -0.3F, "different mounts keep independent poses");
        other.beginFrame(5, "fly", true);
        other.blend("wing", Channel.ROTATION_Z, 1.2F);
        other.beginFrame(5.5, "fly", true);
        float sampled = other.blend("wing", Channel.ROTATION_Z, 1.2F);
        other.beginFrame(5.25, "hover", true);
        near(other.blend("wing", Channel.ROTATION_Z, -1.2F), sampled, "out-of-order partial-tick samples retain the displayed pose");
        other.beginFrame(5.75, "fly", true);
        float resumed = other.blend("wing", Channel.ROTATION_Z, 1.2F);
        if (!(resumed > sampled && resumed < 1.2F)) throw new AssertionError("A backward render sample must not reset the running transition");
        System.out.println("Unicorn pose transitions passed: interruption, repeated sampling, live targets, angle wrapping and lifecycle");
    }

    private static void near(float actual, float expected, String contract) {
        if (Math.abs(actual - expected) > 0.00001F) throw new AssertionError(contract + ": " + actual + " != " + expected);
    }

    private static void checkAttention() {
        LookMotion.Limits limits = new LookMotion.Limits(18, 9, .8F, 65, 30);
        LookMotion.SideEyeProjection sideEye = new LookMotion.SideEyeProjection(.6F, .35F, 25, 20);
        LookMotion attention = new LookMotion(limits);
        attention.update(new LookMotion.Input(0, 90, -60, true, true, true));
        for (int i = 1; i <= 1440; i++) {
            double time = i / 240.0;
            var pose = attention.update(new LookMotion.Input(time, 90, -60, true, true, true));
            if (pose.yaw() < 0 || pose.yaw() > 18 || pose.pitch() < -9 || pose.pitch() > 0)
                throw new AssertionError("Head tracking exceeded its small-angle bounds");
            if (pose.yaw() > 0 && !(pose.neckYaw() > pose.headYaw() && pose.headYaw() > 0))
                throw new AssertionError("Look motion must turn both the neck and head, with the neck leading");
            near(pose.neckYaw() + pose.headYaw(), pose.yaw(), "neck and head preserve the total look angle");
            near(pose.neckPitch() + pose.headPitch(), pose.pitch(), "neck and head preserve the total look pitch");
            if (Math.abs(pose.eyePitch()) > 30.001 || Math.abs(pose.eyeYaw()) > 65.001)
                throw new AssertionError("Eye tracking moved beyond the authored eye aperture");
            if (attention.update(new LookMotion.Input(time, -90, 60, false, true, true)) != pose)
                throw new AssertionError("Repeated camera/render samples advanced attention");
        }
        var gazing = attention.update(new LookMotion.Input(6, 90, -60, true, true, true));
        near(gazing.eyeYaw(), 62, .01F, "eye yaw subtracts the complete neck and head turn");
        near(gazing.eyePitch(), -29, .01F, "eye pitch subtracts the complete neck and head tilt");
        var prior = attention.update(new LookMotion.Input(6, 90, -60, true, true, true));
        if (attention.update(new LookMotion.Input(5.98, -90, 60, true, true, true)) != prior)
            throw new AssertionError("A backward partial-tick sample must not zero the head and neck");
        for (int i = 1; i <= 240; i++) attention.update(new LookMotion.Input(6 + i / 240.0, 90, -60, false, true, true));
        var neutral = attention.update(new LookMotion.Input(7, 0, 0, false, true, true));
        near(neutral.yaw(), 0, 0.01F, "authored gestures regain the head pose");
        near(neutral.pitch(), 0, 0.01F, "head pitch returns smoothly");
        var rewound = attention.update(new LookMotion.Input(0, 90, -60, true, true, true));
        near(rewound.yaw(), 0, "time rewind clears stale attention");
        var dead = attention.update(new LookMotion.Input(0.1, 90, -60, true, false, false));
        near(dead.yaw(), 0, "inactive entities release attention");

        LookMotion locked = new LookMotion(limits);
        locked.update(new LookMotion.Input(0, 60, -30, false, true, true));
        LookMotion.Pose lockedPose = null;
        for (int i = 1; i <= 240; i++)
            lockedPose = locked.update(new LookMotion.Input(i / 240.0, 60, -30, false, true, true));
        if (lockedPose.yaw() != 0 || lockedPose.pitch() != 0 || lockedPose.eyeYaw() < 59 || lockedPose.eyePitch() > -29)
            throw new AssertionError("A locked body must keep the eye aperture tracking the target");

        LookMotion eyesClosed = new LookMotion(limits);
        eyesClosed.update(new LookMotion.Input(0, 60, -30, true, true, true));
        for (int i = 1; i <= 120; i++)
            eyesClosed.update(new LookMotion.Input(i / 240.0, 60, -30, true, true, true));
        LookMotion.Pose reopened = null;
        for (int i = 1; i <= 240; i++)
            reopened = eyesClosed.update(new LookMotion.Input(.5 + i / 240.0, 60, -30, true, false, true));
        if (reopened.yaw() < 17 || Math.abs(reopened.eyeYaw()) > .01F || Math.abs(reopened.eyePitch()) > .01F)
            throw new AssertionError("Disabling eye tracking must not stop the bounded head turn");

        LookMotion.EyeOffset forward = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, 0));
        if (forward.horizontal() != 0 || forward.vertical() != 0)
            throw new AssertionError("A forward gaze must not translate the eyes");

        LookMotion.EyeOffset rightward = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, 25));
        LookMotion.EyeOffset leftward = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, -25));
        if (rightward.horizontal() < .59F || Math.abs(rightward.horizontal() - leftward.horizontal()) > .00001F
                || Math.abs(rightward.vertical()) > .00001F || Math.abs(leftward.vertical()) > .00001F)
            throw new AssertionError("Mirrored yaw must share the same signed side-eye projection");

        LookMotion.EyeOffset sideways = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, 65));
        LookMotion.EyeOffset upward = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, -30, 0));
        LookMotion.EyeOffset extreme = sideEye.project(new LookMotion.Pose(0, 0, 0, 0, -80, 170));
        if (sideways.horizontal() < .55F || sideways.horizontal() > .6001F
                || upward.vertical() < .3F || upward.vertical() > .3501F
                || extreme.horizontal() < 0 || extreme.horizontal() > .6001F
                || Math.abs(extreme.vertical()) > .3501F)
            throw new AssertionError("Eye travel must be visible in model pixels and bounded by its calibration");

        checkAllVariantGeometries();
        System.out.println("Unicorn attention & 14 variant geometries passed");
    }

    private static void checkPupilAperture() {
        GeoVertex[] face = {
                new GeoVertex(0, 0, 0, .2F, .1F), new GeoVertex(0, 2, 0, .2F, .9F),
                new GeoVertex(0, 2, 2, .6F, .9F), new GeoVertex(0, 0, 2, .6F, .1F)
        };
        var original = PupilApertureLayer.clip(face, new Matrix4f(), new Aperture(0, 2, 0, 2));
        if (!original.equals(java.util.List.of(face)))
            throw new AssertionError("A resting pupil must retain every original vertex and UV");
        Matrix4f moved = new Matrix4f().translation(0, .5F, .25F);
        var cropped = PupilApertureLayer.clip(face, moved, new Aperture(0, 2, 0, 2));
        if (cropped.size() != 4) throw new AssertionError("Translated rectangular pupil must remain a quad");
        for (GeoVertex vertex : cropped) {
            var point = moved.transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), new org.joml.Vector3f());
            if (point.y < 0 || point.y > 2 || point.z < 0 || point.z > 2)
                throw new AssertionError("A moved pupil escaped its stationary aperture");
            near(vertex.texU(), .2F + vertex.posZ() * .2F, "clipping retains the original horizontal UV density");
            near(vertex.texV(), .1F + vertex.posY() * .4F, "clipping retains the original vertical UV density");
        }
        var outside = PupilApertureLayer.clip(face, new Matrix4f().translation(0, 4, 0), new Aperture(0, 2, 0, 2));
        if (!outside.isEmpty()) throw new AssertionError("Fully occluded pupil must submit no geometry");
        Matrix4f tilted = new Matrix4f().rotateX(.25F).translate(0, .4F, .2F);
        for (GeoVertex vertex : PupilApertureLayer.clip(face, tilted, new Aperture(0, 2, 0, 2))) {
            var point = tilted.transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), new org.joml.Vector3f());
            if (point.y < -.00001F || point.y > 2.00001F || point.z < -.00001F || point.z > 2.00001F)
                throw new AssertionError("Eye aperture must remain anchored when its child bone tilts");
        }
        // Verify front-facing baby unicorn eye projection & X/Y aperture clipping
        var frontEye = new LookMotion.FrontEyeProjection(.42F, .26F, 28, 22);
        var lookRight = frontEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, 28));
        var lookLeft = frontEye.project(new LookMotion.Pose(0, 0, 0, 0, 0, -28));
        var lookUp = frontEye.project(new LookMotion.Pose(0, 0, 0, 0, -22, 0));
        if (lookRight.horizontal() >= -0.41F || lookLeft.horizontal() <= 0.41F || lookUp.vertical() <= 0.25F)
            throw new AssertionError("Baby front-eye projection directions must map yaw to Bedrock X and pitch to Y");
        Aperture babyLeft = Aperture.frontModelPixels(1.422F, 4.078F, 19.702F, 22.407F);
        if (Math.abs(babyLeft.minX() - (-4.078F / 16)) > 0.0001F || Math.abs(babyLeft.maxX() - (-1.422F / 16)) > 0.0001F)
            throw new AssertionError("frontModelPixels must negate Bedrock X into GeckoLib vertex space");
        System.out.println("Pupil aperture passed: rest geometry, moving bounds, UV density, tilted bones and baby front eyes");
    }

    private static void checkGroundGait() {
        WalkAnimationState walk = new WalkAnimationState();
        boolean moving = false;
        for (int i = 0; i < 12; i++) {
            walk.update(.08F, .4F, 1);
            moving = UnicornAnimations.isGroundMoving(moving, walk.speed());
        }
        if (!moving) throw new AssertionError("A walking unicorn must enter its ground gait");
        for (int packet = 0; packet < 6; packet++) {
            walk.update(.08F, .4F, 1);
            moving = UnicornAnimations.isGroundMoving(moving, walk.speed());
            for (int gap = 0; gap < 2; gap++) {
                walk.update(0, .4F, 1);
                moving = UnicornAnimations.isGroundMoving(moving, walk.speed());
                if (!moving) throw new AssertionError("A position-update gap must not switch a walking unicorn to idle");
            }
        }
        for (int i = 0; i < 12; i++) {
            walk.update(0, .4F, 1);
            moving = UnicornAnimations.isGroundMoving(moving, walk.speed());
        }
        if (moving) throw new AssertionError("An actually stationary unicorn must return to idle");
        walk.update(.08F, .4F, 1);
        moving = UnicornAnimations.isGroundMoving(moving, walk.speed());
        if (moving) throw new AssertionError("Sub-threshold startup must not repeatedly restart the gait");
        walk.update(.08F, .4F, 1);
        if (!UnicornAnimations.isGroundMoving(moving, walk.speed()))
            throw new AssertionError("A resumed walk must leave idle promptly");
        System.out.println("Ground gait passed: native smoothing, interpolation gaps, stopping and restarting");
    }

    private static void checkAllVariantGeometries() {
        for (UnicornVariant variant : UnicornVariant.values()) {
            checkGeometry("/assets/eden_realm/geckolib/models/" + variant.adultModel().getPath() + ".geo.json",
                    true, ADULT_LOCATORS);
            checkGeometry("/assets/eden_realm/geckolib/models/" + variant.babyModel().getPath() + ".geo.json",
                    false, BABY_LOCATORS);
        }
    }

    private static void checkGeometry(String path, boolean adult, Set<String> requiredLocators) {
        try (var stream = UnicornAnimationCheck.class.getResourceAsStream(path)) {
            if (stream == null) throw new AssertionError("Missing unicorn geometry: " + path);
            JsonObject model = ActorAnimations.GSON.fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), JsonObject.class);
            var parents = new HashMap<String, String>();
            var locators = new HashSet<String>();
            for (var bone : model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
                JsonObject data = bone.getAsJsonObject();
                String name = data.get("name").getAsString();
                if (data.has("parent")) parents.put(name, data.get("parent").getAsString());
                if (data.has("locators")) locators.addAll(data.getAsJsonObject("locators").keySet());
            }
            if (!"body".equals(parents.get("look_neck")) || !"look_neck".equals(parents.get("neck"))
                    || !"neck".equals(parents.get("look_head")) || !"look_head".equals(parents.get("head")))
                throw new AssertionError("Invalid look hierarchy in " + path);
            if (!"head".equals(parents.get("look_eye_left")) || !"head".equals(parents.get("look_eye_right"))
                    || !"look_eye_left".equals(parents.get("pupil_left"))
                    || !"look_eye_right".equals(parents.get("pupil_right")))
                throw new AssertionError("Invalid eye look hierarchy in " + path);
            if (adult && !"body".equals(parents.get("double_saddle")))
                throw new AssertionError("Adult unicorn geometry missing double_saddle bone under body: " + path);
            var missingLocators = new HashSet<>(requiredLocators);
            missingLocators.removeAll(locators);
            if (!missingLocators.isEmpty())
                throw new AssertionError("Missing VFX locators in " + path + ": " + missingLocators);
        } catch (IOException error) {
            throw new AssertionError("Could not read unicorn geometry: " + path, error);
        }
    }

    private static void checkFold() throws IOException {
        try (var stream = UnicornAnimationCheck.class.getResourceAsStream(ADULT_ANIM_PATH)) {
            if (stream == null) throw new AssertionError("Missing adult unicorn animations");
            JsonObject animations = ActorAnimations.GSON.fromJson(
                    new InputStreamReader(stream, StandardCharsets.UTF_8), JsonObject.class)
                    .getAsJsonObject("animations");
            JsonObject fold = animations.getAsJsonObject("animation.unicorn.fold_wings");
            if (fold == null || fold.has("loop") && fold.get("loop").getAsBoolean())
                throw new AssertionError("The stopping wing fold must play once");
            JsonObject idle = animations.getAsJsonObject("animation.unicorn.idle_wings").getAsJsonObject("bones");
            for (var bone : fold.getAsJsonObject("bones").entrySet()) {
                if (!idle.has(bone.getKey())) throw new AssertionError("Wing fold wrote a body bone: " + bone.getKey());
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    var end = channel.getValue().getAsJsonObject().getAsJsonObject("1.5").get("vector");
                    var rest = idle.getAsJsonObject(bone.getKey()).getAsJsonObject(channel.getKey());
                    if (rest == null) {
                        if (!end.equals(ActorAnimations.GSON.toJsonTree(new int[]{1, 1, 1})))
                            throw new AssertionError("Wing fold must restore unit scale: " + bone.getKey());
                    } else if (!end.equals(rest.getAsJsonObject("0.0").get("vector"))) {
                        throw new AssertionError("Wing fold must finish at the idle wing pose: " + bone.getKey());
                    }
                }
            }
        }
        System.out.println("Unicorn stopping wing fold passed: one-shot, wing-only channels and exact folded endpoints");
    }

    private static void near(float actual, float expected, float tolerance, String contract) {
        if (Math.abs(actual - expected) > tolerance) throw new AssertionError(contract + ": " + actual + " != " + expected);
    }
}
