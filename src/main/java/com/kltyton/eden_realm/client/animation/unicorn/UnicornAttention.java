package com.kltyton.eden_realm.client.animation.unicorn;

import com.geckolib.renderer.base.BoneSnapshots;
import com.kltyton.eden_realm.client.animation.attention.LookMotion;
import com.kltyton.eden_realm.client.animation.attention.PlayerAttentionTracker;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock.Purpose;
import com.kltyton.eden_realm.client.renderer.entity.passive.unicorn.UnicornRenderState;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Visual attention uses separate bones so authored eating, jumping and flying poses remain intact. */
public final class UnicornAttention {
    private static final PlayerAttentionTracker.Config ATTENTION =
            new PlayerAttentionTracker.Config(6, 7, 80);
    private static final LookMotion.SideEyeProjection SIDE_EYE =
            new LookMotion.SideEyeProjection(.6F, .35F, 25, 20);
    private static final LookMotion.FrontEyeProjection BABY_FRONT_EYE =
            new LookMotion.FrontEyeProjection(.42F, .26F, 28, 22);
    private final Map<Purpose, Sampling> samples = new EnumMap<>(Purpose.class);

    private static final class Sampling {
        final Map<UnicornEntity, LookMotion> motions = new WeakHashMap<>();
        final PlayerAttentionTracker<UnicornEntity> tracker = new PlayerAttentionTracker<>(ATTENTION);
    }

    public record Frame(LookMotion motion, double time, double yaw, double pitch,
                        boolean headTracking, boolean eyeTracking, boolean alive, boolean baby) { }

    public Frame extract(UnicornEntity horse, UnicornRenderState state, float partialTick) {
        Purpose purpose = RenderFrameClock.purposeFor(partialTick, horse.level().tickRateManager().isEntityFrozen(horse));
        Sampling sampling = samples.computeIfAbsent(purpose, ignored -> new Sampling());
        LookMotion motion = sampling.motions.computeIfAbsent(horse,
                ignored -> new LookMotion(new LookMotion.Limits(18, 9, .8F, 65, 30)));
        double time = (horse.tickCount + partialTick) / 20.0;
        boolean alive = horse.isAlive();
        Player target = alive && horse.isTamed() && !horse.isVehicle() ? horse.attentionTarget() : null;
        PlayerAttentionTracker.Frame attention = target != null
                ? sampling.tracker.track(horse, time, partialTick, state.bodyRot, target)
                : sampling.tracker.update(horse, time, partialTick, state.bodyRot, alive && !horse.isVehicle(), true);
        double yaw = state.yRot;
        double pitch = state.xRot;
        boolean eyeTracking = attention.hasTarget();
        if (horse.isVehicle()) {
            yaw = 0;
            pitch = 0;
            if (horse.getControllingPassenger() instanceof Player driver) {
                yaw = Mth.wrapDegrees(driver.getViewYRot(partialTick) - state.bodyRot);
                pitch = driver.getViewXRot(partialTick) * 0.5;
                eyeTracking = true;
            }
        } else if (attention.hasTarget()) {
            yaw = attention.yaw();
            pitch = attention.pitch();
        }
        return new Frame(motion, attention.time(), yaw, pitch,
                alive && !horse.isFlying(), alive && eyeTracking, alive, state.isBaby);
    }

    public void apply(Frame frame, BoneSnapshots bones, boolean gesture) {
        LookMotion.Pose pose = frame.motion.update(new LookMotion.Input(frame.time, frame.yaw, frame.pitch,
                frame.headTracking && !gesture, frame.eyeTracking, frame.alive));
        bones.ifPresent("look_neck", bone -> bone.setRotation(-pose.neckPitch() * Mth.DEG_TO_RAD, -pose.neckYaw() * Mth.DEG_TO_RAD, 0));
        bones.ifPresent("look_head", bone -> bone.setRotation(-pose.headPitch() * Mth.DEG_TO_RAD, -pose.headYaw() * Mth.DEG_TO_RAD, 0));
        if (frame.baby) {
            LookMotion.EyeOffset eye = BABY_FRONT_EYE.project(pose);
            // Baby unicorns have front-facing eyes on the XY plane: keep Z at 0 so pupils never sink behind sclera.
            bones.ifPresent("look_eye_left", bone -> bone.setTranslation(eye.horizontal(), eye.vertical(), 0));
            bones.ifPresent("look_eye_right", bone -> bone.setTranslation(eye.horizontal(), eye.vertical(), 0));
        } else {
            LookMotion.EyeOffset eye = SIDE_EYE.project(pose);
            bones.ifPresent("look_eye_left", bone -> bone.setTranslation(0, eye.vertical(), eye.horizontal()));
            bones.ifPresent("look_eye_right", bone -> bone.setTranslation(0, eye.vertical(), eye.horizontal()));
        }
    }
}
