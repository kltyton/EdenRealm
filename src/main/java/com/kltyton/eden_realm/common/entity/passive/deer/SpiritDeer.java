package com.kltyton.eden_realm.common.entity.passive.deer;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.kltyton.eden_realm.common.entity.ai.goal.deer.SpiritDeerAlertAndFleeGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.deer.SpiritDeerGrazeGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.deer.SpiritDeerHerdStrollGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.deer.SpiritDeerRestGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpiritDeer extends PathfinderMob implements GeoEntity {
    public static final byte STATE_CALM = 0;
    public static final byte STATE_GRAZING = 1;
    public static final byte STATE_RESTING = 2;
    public static final byte STATE_ALERT = 3;
    public static final byte STATE_FLEEING = 4;

    private static final EntityDataAccessor<Byte> BEHAVIOR_STATE =
            SynchedEntityData.defineId(SpiritDeer.class, EntityDataSerializers.BYTE);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.spirit_deer.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.spirit_deer.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.spirit_deer.run");
    private static final RawAnimation EAT = RawAnimation.begin().thenPlay("animation.spirit_deer.eat");
    private static final RawAnimation LIE_DOWN_AND_REST = RawAnimation.begin()
            .thenPlay("animation.spirit_deer.idle2")
            .thenLoop("animation.spirit_deer.sit");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Vec3 herdAlarmSource;
    private int herdAlarmTicks;

    public SpiritDeer(EntityType<? extends SpiritDeer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BEHAVIOR_STATE, STATE_CALM);
    }

    public byte behaviorState() {
        return entityData.get(BEHAVIOR_STATE);
    }

    public void setBehaviorState(byte state) {
        entityData.set(BEHAVIOR_STATE, state);
    }

    public boolean isGrazing() {
        return behaviorState() == STATE_GRAZING;
    }

    public boolean isResting() {
        return behaviorState() == STATE_RESTING;
    }

    public boolean isAlert() {
        return behaviorState() == STATE_ALERT;
    }

    public boolean isFleeing() {
        return behaviorState() == STATE_FLEEING;
    }

    public void triggerHerdAlarm(Vec3 threatPos, int durationTicks) {
        this.herdAlarmSource = threatPos;
        this.herdAlarmTicks = Math.max(this.herdAlarmTicks, durationTicks);
    }

    public boolean hasHerdAlarm() {
        return herdAlarmTicks > 0 && herdAlarmSource != null;
    }

    public @Nullable Vec3 herdAlarmSource() {
        return herdAlarmSource;
    }

    public void clearHerdAlarm() {
        herdAlarmTicks = 0;
        herdAlarmSource = null;
    }

    public boolean isRecentlyHurt() {
        return hurtTime > 0 || (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 65);
    }

    public @Nullable Player findNearestObservingPlayer(double maxRange) {
        Player nearest = level().getNearestPlayer(this, maxRange);
        if (nearest == null || nearest.isCreative() || nearest.isSpectator()) {
            return null;
        }
        return nearest;
    }

    public boolean isDisturbedByPlayer(double walkRange, double sprintRange, double sneakRange) {
        Player player = findNearestObservingPlayer(Math.max(walkRange, sprintRange));
        if (player == null) {
            return false;
        }
        double distSq = distanceToSqr(player);
        double threshold;
        if (player.isSprinting()) {
            threshold = sprintRange;
        } else if (player.isShiftKeyDown()) {
            threshold = sneakRange;
        } else {
            threshold = walkRange;
        }
        return distSq <= threshold * threshold;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SpiritDeerAlertAndFleeGoal(this));
        goalSelector.addGoal(2, new SpiritDeerGrazeGoal(this));
        goalSelector.addGoal(3, new SpiritDeerRestGoal(this));
        goalSelector.addGoal(4, new SpiritDeerHerdStrollGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) {
            if (herdAlarmTicks > 0) {
                herdAlarmTicks--;
                if (herdAlarmTicks == 0) {
                    herdAlarmSource = null;
                }
            }
            if ((isGrazing() || isResting()) && (!onGround() || isInWater())) {
                setBehaviorState(STATE_CALM);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 3, this::selectAnimation));
    }

    private PlayState selectAnimation(AnimationTest<SpiritDeer> test) {
        byte state = behaviorState();
        if (state == STATE_FLEEING) {
            return test.setAndContinue(test.isMoving() ? RUN : IDLE);
        }
        if (test.isMoving()) {
            double speedSqr = getDeltaMovement().horizontalDistanceSqr();
            return test.setAndContinue(speedSqr > 0.03 ? RUN : WALK);
        }
        if (state == STATE_GRAZING) {
            return test.setAndContinue(EAT);
        }
        if (state == STATE_RESTING) {
            return test.setAndContinue(LIE_DOWN_AND_REST);
        }
        return test.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
