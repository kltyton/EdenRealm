package com.kltyton.eden_realm.common.entity.passive.unicorn;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.kltyton.eden_realm.common.entity.ai.goal.OwnerAwareLookAtPlayerGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.mount.FlyingMountPanicGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.mount.FlyingMountRecallGoal;
import com.kltyton.eden_realm.common.entity.ai.goal.mount.FlyingMountWanderGoal;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightData;
import com.kltyton.eden_realm.common.entity.mount.flight.FlightMotion;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.entity.mount.flight.MountFlightController;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import com.kltyton.eden_realm.registry.EREntityTypes;
import com.kltyton.eden_realm.registry.ERItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

public final class UnicornEntity extends AbstractHorse implements GeoEntity, FlyingMount {
    public enum EffectState { OFF, IDLE, WALK, RUN, FLY }

    private static final FlightData FLIGHT_DATA = new FlightData(
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.BOOLEAN),
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.BOOLEAN),
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.BOOLEAN));
    private static final EntityDataAccessor<Float> SWIMMING_SPEED = SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> PANICKING = SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ATTENTION_TARGET_ID = SynchedEntityData.defineId(UnicornEntity.class, EntityDataSerializers.INT);

    private final UnicornVariant variant;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final UnicornAnimations animations = new UnicornAnimations(this);
    private final MountFlightController flight = new MountFlightController(this, FLIGHT_DATA);
    private final AutonomousFlightController autonomousFlight = new AutonomousFlightController(this);

    public UnicornEntity(EntityType<? extends AbstractHorse> type, Level level, UnicornVariant variant) {
        super(type, level);
        this.variant = variant;
    }

    public UnicornVariant variant() { return variant; }

    public static AttributeSupplier.Builder createAttributes() { return UnicornAttributes.create(); }

    @Override
    protected SoundEvent getAmbientSound() { return isBaby() ? SoundEvents.HORSE_AMBIENT_BABY : SoundEvents.HORSE_AMBIENT; }

    @Override
    protected SoundEvent getDeathSound() { return isBaby() ? SoundEvents.HORSE_DEATH_BABY : SoundEvents.HORSE_DEATH; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return isBaby() ? SoundEvents.HORSE_HURT_BABY : SoundEvents.HORSE_HURT; }

    @Override
    protected SoundEvent getEatingSound() { return isBaby() ? SoundEvents.HORSE_EAT_BABY : SoundEvents.HORSE_EAT; }

    @Override
    protected SoundEvent getAngrySound() { return isBaby() ? SoundEvents.HORSE_ANGRY_BABY : SoundEvents.HORSE_ANGRY; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        FLIGHT_DATA.define(data);
        data.define(SWIMMING_SPEED, 5.0F);
        data.define(PANICKING, false);
        data.define(ATTENTION_TARGET_ID, -1);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) { UnicornAttributes.randomize(this, random); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(true) : group);
    }

    @Override
    protected void addBehaviourGoals() {
        super.addBehaviourGoals();
        goalSelector.addGoal(0, new FlyingMountPanicGoal(this));
        goalSelector.addGoal(1, new FlyingMountRecallGoal(this));
        goalSelector.addGoal(2, new FlyingMountWanderGoal(this, () -> !isTamed() && !isInLove() && !isEating() && !isStanding()
                && goalSelector.getAvailableGoals().stream().noneMatch(goal -> goal.isRunning()
                && goal.getPriority() < 5 && !(goal.getGoal() instanceof FlyingMountWanderGoal))));
        goalSelector.addGoal(3, new TemptGoal(this, 1.25, stack -> stack.is(ERItems.MOON_CLOVER.get()), false));
        goalSelector.addGoal(6, new OwnerAwareLookAtPlayerGoal<>(this, 6, 7,
                () -> isTamed() && !isVehicle() && !isFlying() && !isPanicking(), this::setAttentionTarget));
    }

    @Override
    public boolean isFood(ItemStack stack) { return stack.is(ERItems.MOON_CLOVER.get()) || super.isFood(stack); }

    @Override
    protected boolean handleEating(Player player, ItemStack stack) {
        boolean ate = super.handleEating(player, stack.is(ERItems.MOON_CLOVER.get()) ? Items.WHEAT.getDefaultInstance() : stack);
        if (ate && !level().isClientSide()) {
            triggerAnim("body", "eat");
        }
        return ate;
    }

    @Override
    public void makeMad() {
        super.makeMad();
        if (!level().isClientSide()) {
            triggerAnim("body", "tame_failed");
        }
    }

    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.SADDLE ? isAlive() && !isBaby() && isTamed() : super.canUseSlot(slot);
    }

    @Override
    public boolean isEquippableInSlot(ItemStack stack, EquipmentSlot slot) {
        return (slot != EquipmentSlot.SADDLE || ERItems.isUnicornSaddle(stack)) && super.isEquippableInSlot(stack, slot);
    }

    @Override
    public boolean isSaddled() {
        return canUseSlot(EquipmentSlot.SADDLE) && ERItems.isUnicornSaddle(getItemBySlot(EquipmentSlot.SADDLE));
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    public boolean canJump() { return !isFlying() && super.canJump(); }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && !isBaby() && getPassengers().size() < (isSaddled() ? 2 : 1);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isVehicle() && !player.isSecondaryUseActive() && !held.isEmpty()
                && (!isBaby() || !player.isHolding(Items.GOLDEN_DANDELION))) {
            if (isFood(held)) return fedFood(player, held);
            if (!isTamed()) {
                makeMad();
                return InteractionResult.SUCCESS;
            }
        }
        if (isVehicle() && !hasPassenger(player) && isSaddled() && getPassengers().size() < 2
                && !player.isSecondaryUseActive()) {
            if (isFood(held)) return fedFood(player, held);
            InteractionResult itemResult = held.interactLivingEntity(player, this, hand);
            if (itemResult.consumesAction()) return itemResult;
            if (!level().isClientSide()) doPlayerRide(player);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void onEquipItem(EquipmentSlot slot, ItemStack oldStack, ItemStack stack) {
        super.onEquipItem(slot, oldStack, stack);
        if (!level().isClientSide() && slot == EquipmentSlot.SADDLE && ERItems.isUnicornSaddle(oldStack)
                && !ERItems.isUnicornSaddle(stack)) {
            flight.resetControls();
            if (getPassengers().size() > 1) getPassengers().get(1).stopRiding();
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        flight.resetControls();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return seatOffset(getPassengers().indexOf(passenger)).scale(scale);
    }

    @Override
    public Vec3 seatOffset(int seat) {
        Vec3 anchor = seatAnchor(seat);
        float standing = getStandAnim(0);
        return new Vec3(anchor.x / 16, anchor.y / 16 + .15 * standing, -anchor.z / 16 - .7 * standing)
                .yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public UnicornEntity mountEntity() { return this; }

    @Override
    public MountFlightController flight() { return flight; }

    @Override
    public AutonomousFlightController autonomousFlight() { return autonomousFlight; }

    @Override
    public void useAutonomousMoveControl(MoveControl<?> control) { this.moveControl = control; }

    @Override
    public Vec3 seatAnchor(int seat) { return new Vec3(0, isSaddled() ? 23 : 21, seat == 0 ? 1 : 10.6); }

    public float swimmingSpeed() { return entityData.get(SWIMMING_SPEED); }
    public boolean isPanicking() { return entityData.get(PANICKING); }
    public EffectState effectState() { return animations.effectState(); }
    public @Nullable Player attentionTarget() {
        int id = entityData.get(ATTENTION_TARGET_ID);
        return id >= 0 && level().getEntity(id) instanceof Player player ? player : null;
    }
    private void setAttentionTarget(@Nullable Player target) {
        entityData.set(ATTENTION_TARGET_ID, target == null ? -1 : target.getId());
    }
    void setSwimmingSpeed(float speed) { entityData.set(SWIMMING_SPEED, speed); }

    @Override
    public boolean isFlyingVehicle() { return isFlying(); }

    @Override
    public void tick() {
        flight.beforeTick();
        autonomousFlight.tick();
        super.tick();
        flight.afterTick();
        if (!level().isClientSide()) {
            entityData.set(PANICKING, goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof PanicGoal));
        }
        if (level().isClientSide()) animations.update();
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return super.getRiddenSpeed(player) * (1 + boostProgress());
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 selfInput) {
        Vec3 input = super.getRiddenInput(player, selfInput);
        return input.lengthSqr() > 0.98 * 0.98 ? input.normalize().scale(0.98) : input;
    }

    @Override
    public void travel(Vec3 input) {
        if (isFlying()) {
            if (isLocalInstanceAuthoritative()) FlightMotion.fly(this, input);
        } else if (isInWater() && getControllingPassenger() instanceof Player && isLocalInstanceAuthoritative()) {
            FlightMotion.swim(this, input, swimmingSpeed());
        } else super.travel(input);
    }

    @Override
    protected void onChangedBlock(ServerLevel level, BlockPos pos) {
        super.onChangedBlock(level, pos);
        if (variant.hasFrostWalker() && onGround() && !isPassenger()) {
            freezeWaterUnderfoot(level);
        }
    }

    private void freezeWaterUnderfoot(ServerLevel level) {
        int radius = 3; // Vanilla Frost Walker level I disk radius; frosted ice melts naturally via vanilla ticks.
        BlockPos center = blockPosition().below();
        BlockPos.MutableBlockPos candidate = new BlockPos.MutableBlockPos();
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                candidate.set(x, center.getY(), z);
                BlockState water = level.getBlockState(candidate);
                if (candidate.distToCenterSqr(getX(), candidate.getY() + 0.5, getZ()) >= radius * radius
                        || !level.getBlockState(candidate.above()).is(BlockTags.AIR)
                        || !water.is(Blocks.WATER)
                        || !water.getFluidState().is(Fluids.WATER)
                        || !level.isUnobstructed(null, Shapes.block().move(candidate))) {
                    continue;
                }
                if (level.setBlockAndUpdate(candidate, Blocks.FROSTED_ICE.defaultBlockState())) {
                    level.gameEvent(this, GameEvent.BLOCK_PLACE, candidate);
                }
            }
        }
    }

    @Override
    public float getAgeScale() { return isBaby() ? 0.7F : 1; }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) { return getType().getDimensions().scale(getAgeScale()); }

    @Override
    public boolean canMate(Animal partner) {
        return partner instanceof UnicornEntity horse && horse != this && canParent() && horse.canParent();
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        UnicornVariant childVariant = partner instanceof UnicornEntity other && random.nextBoolean()
                ? other.variant() : variant;
        UnicornEntity baby = EREntityTypes.unicorn(childVariant).get().create(level, EntitySpawnReason.BREEDING);
        if (baby != null) UnicornAttributes.inherit(this, (UnicornEntity) partner, baby, random);
        return baby;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("SwimmingSpeed", swimmingSpeed());
        output.putBoolean("Flying", isFlying());
        output.putBoolean("AutonomousFlight", flight.isAutonomousFlying());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setSwimmingSpeed(input.getFloatOr("SwimmingSpeed", 5));
        flight.restoreFlying(input.getBooleanOr("Flying", false));
        flight.restoreAutonomousFlight(input.getBooleanOr("AutonomousFlight", false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { animations.register(controllers); }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }
}
