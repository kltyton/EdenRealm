package com.kltyton.eden_realm.common.entity.passive.unicorn;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.kltyton.eden_realm.common.entity.animation.StableAnimationController;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightControls;

/** Independent locomotion, wing-fold, and authored facial animation tracks for adult and baby unicorns. */
final class UnicornAnimations {
    private static final int TRANSITION_TICKS = 3;
    private static final int BLINK_MIN_TICKS = 48;
    private static final int BLINK_MAX_TICKS = 116;

    private final UnicornEntity horse;
    private boolean moving;
    private boolean running;
    private boolean galloping;
    private boolean airborne;
    private int stoppedAt = -100;
    private String stop = "run_stop";
    private String body = "idle";
    private String wings = "idle_wings";
    private UnicornEntity.EffectState effectState = UnicornEntity.EffectState.IDLE;
    private int nextBlinkAt = -1;
    private boolean blinkRequested;

    UnicornAnimations(UnicornEntity horse) { this.horse = horse; }

    void update() {
        double distance = Math.hypot(horse.getX() - horse.xo, horse.getZ() - horse.zo);
        boolean driven = horse.getControllingPassenger() != null;
        boolean nowMoving = driven ? distance > 0.015 && horse.controlDown(FlightControls.MOVING)
                : isGroundMoving(moving, horse.walkAnimation.speed());
        boolean nowRunning = nowMoving && (driven || horse.isPanicking() || horse.flight().hasAutonomousControl());
        boolean nowGalloping = nowRunning && driven && horse.boostProgress() > 0.05F;
        if (moving && !nowMoving && running && !horse.isFlying() && horse.onGround()) {
            stoppedAt = horse.tickCount;
            stop = galloping ? "gallop_stop" : "run_stop";
        }
        if (horse.isFlying()) {
            stoppedAt = -100;
            if (horse.isDiving()) body = "dive";
            else if (!(horse.flight().isAutonomousFlying() ? horse.getDeltaMovement().lengthSqr() > .0004
                    : horse.controlDown(FlightControls.MOVING))) body = "hover";
            else if (horse.boostProgress() > 0.05F) body = "fly_fast";
            else if (horse.flightPitch() > 10 && !horse.controlDown(FlightControls.ASCEND)) body = "glide";
            else body = "fly";
            wings = body + "_wings";
        } else if (horse.isInWater()) {
            stoppedAt = -100;
            body = "swim";
            wings = "swim_wings";
        } else if (!horse.onGround()) {
            stoppedAt = -100;
            if (!airborne) horse.triggerAnim("body", running ? "jump_run" : "jump_idle");
            wings = "idle_wings";
        } else if (nowMoving) {
            stoppedAt = -100;
            body = nowGalloping ? "gallop" : nowRunning ? "run" : "walk";
            wings = body + "_wings";
        } else {
            body = horse.tickCount - stoppedAt < 25 + TRANSITION_TICKS ? stop : "idle";
            wings = horse.tickCount - stoppedAt < 30 + TRANSITION_TICKS ? "fold_wings" : "idle_wings";
        }
        boolean displaced = distance > 0.015 || Math.abs(horse.getY() - horse.yo) > 0.015;
        if (horse.isDeadOrDying()) {
            effectState = UnicornEntity.EffectState.OFF;
        } else if (horse.isFlying()) {
            effectState = UnicornEntity.EffectState.FLY;
        } else if (horse.isInWater() || !horse.onGround()) {
            effectState = displaced ? UnicornEntity.EffectState.RUN : UnicornEntity.EffectState.IDLE;
        } else {
            effectState = !(nowMoving || displaced) ? UnicornEntity.EffectState.IDLE
                    : nowRunning || driven ? UnicornEntity.EffectState.RUN : UnicornEntity.EffectState.WALK;
        }
        moving = nowMoving;
        running = nowRunning;
        galloping = nowGalloping;
        airborne = !horse.onGround();
        if (nextBlinkAt < 0) nextBlinkAt = horse.tickCount + nextBlinkDelay();
        if (!horse.isDeadOrDying() && !blinkRequested && horse.tickCount >= nextBlinkAt) {
            blinkRequested = true;
            nextBlinkAt = horse.tickCount + nextBlinkDelay();
        }
    }

    private int nextBlinkDelay() {
        return BLINK_MIN_TICKS + horse.getRandom().nextInt(BLINK_MAX_TICKS - BLINK_MIN_TICKS + 1);
    }

    static boolean isGroundMoving(boolean moving, float walkSpeed) {
        return walkSpeed > (moving ? 0.01F : 0.04F);
    }

    UnicornEntity.EffectState effectState() { return effectState; }

    void register(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new StableAnimationController<UnicornEntity>("body", TRANSITION_TICKS, test -> {
            test.controller().setTransitionTicks(horse.isFlying() ? 0 : TRANSITION_TICKS);
            if (test.controller().isPlayingTriggeredAnimation()) {
                if (!horse.isFlying()) return PlayState.CONTINUE;
                test.controller().stopTriggeredAnimation();
            }
            return test.setAndContinue(bodyAnimation(body, body.endsWith("_stop")));
        }).receiveTriggeredAnimations()
                .triggerableAnim("eat", animation("eat", true, false))
                .triggerableAnim("tame_failed", animation("tame_failed", true, false))
                .triggerableAnim("jump_idle", animation("jump_idle", true, false))
                .triggerableAnim("jump_run", animation("jump_run", true, false)));
        controllers.add(new StableAnimationController<UnicornEntity>("wings", TRANSITION_TICKS, test -> {
            if (horse.isBaby()) {
                return PlayState.STOP;
            }
            test.controller().setTransitionTicks(horse.isFlying() ? 0 : TRANSITION_TICKS);
            return test.setAndContinue(animation(wings, wings.equals("fold_wings"), false));
        }));
        controllers.add(new StableAnimationController<UnicornEntity>("face", 0, test -> {
            if (horse.isDeadOrDying()) {
                blinkRequested = false;
                return PlayState.STOP;
            }
            if (blinkRequested) {
                blinkRequested = false;
                nextBlinkAt = Math.max(nextBlinkAt, horse.tickCount + BLINK_MIN_TICKS);
                test.controller().reset();
                String prefix = horse.isBaby() ? "animation.unicorn_baby." : "animation.unicorn.";
                return test.setAndContinue(RawAnimation.begin()
                        .thenPlay(prefix + "blink")
                        .thenLoop(prefix + "face_idle"));
            }
            if (test.controller().getCurrentRawAnimation() == null) {
                return test.setAndContinue(animation("face_idle", false, horse.isBaby()));
            }
            return PlayState.CONTINUE;
        }));
    }

    private RawAnimation bodyAnimation(String clip, boolean once) {
        if (horse.isBaby()) {
            String mapped = switch (clip) {
                case "hover", "fly", "fly_fast", "glide", "dive" -> "fly";
                default -> clip;
            };
            return animation(mapped, once, true);
        }
        return animation(clip, once, false);
    }

    private static RawAnimation animation(String name, boolean once, boolean baby) {
        String id = (baby ? "animation.unicorn_baby." : "animation.unicorn.") + name;
        return once ? RawAnimation.begin().thenPlay(id) : RawAnimation.begin().thenLoop(id);
    }
}
