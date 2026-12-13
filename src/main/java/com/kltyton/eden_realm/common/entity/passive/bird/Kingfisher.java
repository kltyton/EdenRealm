package com.kltyton.eden_realm.common.entity.passive.bird;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.kltyton.eden_realm.common.entity.ai.goal.bird.KingfisherForageGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.bird.KingfisherPerchAndFlyGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.bird.KingfisherStartleGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Kingfisher extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> PECKING =
            SynchedEntityData.defineId(Kingfisher.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.kingfisher.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.kingfisher.walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.kingfisher.fly");
    private static final RawAnimation EAT = RawAnimation.begin().thenPlay("animation.kingfisher.eat");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final MoveControl<Kingfisher> groundMoveControl;
    private final FlyingMoveControl<Kingfisher> flyingMoveControl;
    private final GroundPathNavigation groundNavigation;
    private final FlyingPathNavigation flyingNavigation;
    private boolean flightMode;

    public Kingfisher(EntityType<? extends Kingfisher> type, Level level) {
        super(type, level);
        this.groundMoveControl = new MoveControl<>(this);
        this.flyingMoveControl = new FlyingMoveControl<>(this, 20, false);
        this.groundNavigation = new GroundPathNavigation(this, level);
        this.groundNavigation.setCanFloat(true);
        this.flyingNavigation = new FlyingPathNavigation(this, level);
        this.flyingNavigation.setCanOpenDoors(false);
        this.flyingNavigation.setCanFloat(true);
        this.moveControl = groundMoveControl;
        this.navigation = groundNavigation;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.48)
                .add(Attributes.MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PECKING, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation nav = new GroundPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    public boolean isPecking() {
        return entityData.get(PECKING);
    }

    public void setPecking(boolean pecking) {
        entityData.set(PECKING, pecking);
    }

    public void setFlightMode(boolean flying) {
        if (this.flightMode == flying) {
            if (!flying) {
                setNoGravity(false);
            }
            return;
        }
        this.navigation.stop();
        this.flightMode = flying;
        if (flying) {
            this.moveControl = flyingMoveControl;
            this.navigation = flyingNavigation;
        } else {
            setNoGravity(false);
            this.moveControl = groundMoveControl;
            this.navigation = groundNavigation;
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new KingfisherStartleGoal(this));
        goalSelector.addGoal(2, new KingfisherForageGoal(this));
        goalSelector.addGoal(3, new KingfisherPerchAndFlyGoal(this));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isPecking() && (!onGround() || isInWater())) {
            setPecking(false);
        }
        // Gentle fluttering descent like a real small bird instead of falling like a stone.
        Vec3 movement = getDeltaMovement();
        if (!onGround() && !isInWater() && movement.y < 0.0) {
            setDeltaMovement(movement.multiply(1.0, 0.6, 1.0));
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Flying bird does not take fall damage.
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 2, this::selectAnimation));
    }

    private PlayState selectAnimation(AnimationTest<Kingfisher> test) {
        if (!onGround() && !isInWater()) {
            return test.setAndContinue(FLY);
        }
        if (isPecking()) {
            return test.setAndContinue(EAT);
        }
        return test.setAndContinue(test.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
