package com.kltyton.eden_realm.common.entity.passive.insect;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightData;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightMotion;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.entity.mount.flight.MountFlightController;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rideable flying insect mount that allows direct right-click mounting without a saddle.
 */
public final class HerculesBeetle extends PathfinderMob implements GeoEntity, FlyingMount {
    private static final FlightData FLIGHT_DATA = new FlightData(
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.BOOLEAN),
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.BOOLEAN),
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(HerculesBeetle.class, EntityDataSerializers.BOOLEAN));

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.hercules_beetle.idle_1");
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("animation.hercules_beetle.crawl");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.hercules_beetle.fly");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final MountFlightController flight = new MountFlightController(this, FLIGHT_DATA);
    private final AutonomousFlightController autonomousFlight = new AutonomousFlightController(this);

    public HerculesBeetle(EntityType<? extends HerculesBeetle> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        FLIGHT_DATA.define(data);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive() && canAddPassenger(player)) {
            if (!level().isClientSide()) {
                player.setYRot(getYRot());
                player.setXRot(getXRot());
                player.startRiding(this);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        flight.resetControls();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return seatOffset(0).scale(scale);
    }

    @Override
    public HerculesBeetle mountEntity() {
        return this;
    }

    @Override
    public MountFlightController flight() {
        return flight;
    }

    @Override
    public AutonomousFlightController autonomousFlight() {
        return autonomousFlight;
    }

    @Override
    public void useAutonomousMoveControl(MoveControl<?> control) {
        this.moveControl = control;
    }

    @Override
    public Vec3 seatAnchor(int seat) {
        return new Vec3(0.0, 40.0, 2.0);
    }

    @Override
    public boolean isFlyingVehicle() {
        return isFlying();
    }

    @Override
    public void tick() {
        flight.beforeTick();
        autonomousFlight.tick();
        super.tick();
        flight.afterTick();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;
        if (forward <= 0.0F) {
            forward *= 0.25F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (1.0F + boostProgress());
    }

    @Override
    public void travel(Vec3 input) {
        if (isFlying()) {
            if (isLocalInstanceAuthoritative()) {
                FlightMotion.fly(this, input);
            }
        } else {
            super.travel(input);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (!isFlying()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Flying", isFlying());
        output.putBoolean("AutonomousFlight", flight.isAutonomousFlying());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        flight.restoreFlying(input.getBooleanOr("Flying", false));
        flight.restoreAutonomousFlight(input.getBooleanOr("AutonomousFlight", false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 3, this::selectAnimation));
    }

    private PlayState selectAnimation(AnimationTest<HerculesBeetle> test) {
        if (isFlying() || !onGround()) {
            return test.setAndContinue(FLY);
        }
        boolean moving = test.isMoving() || Mth.lengthSquared(getX() - xo, getZ() - zo) > 0.0004;
        return test.setAndContinue(moving ? CRAWL : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
