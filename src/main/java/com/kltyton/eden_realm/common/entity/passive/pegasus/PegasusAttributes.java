package com.kltyton.eden_realm.common.entity.passive.pegasus;

import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

/** Per-animal ranges, expressed through the native horse attributes and jump physics. */
final class PegasusAttributes {
    // Native rider input is 0.98; ordinary grass retains 0.6 * 0.91 horizontal velocity.
    private static final double GROUND_BLOCKS_PER_SECOND = 20 * 0.98 / (1 - 0.6 * 0.91);
    private static final double MIN_JUMP = jumpImpulse(2.5);
    private static final double MAX_JUMP = jumpImpulse(6);

    private PegasusAttributes() { }

    static AttributeSupplier.Builder create() {
        return AbstractHorse.createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 34)
                .add(Attributes.MOVEMENT_SPEED, 15 / GROUND_BLOCKS_PER_SECOND)
                .add(Attributes.JUMP_STRENGTH, jumpImpulse(4))
                .add(Attributes.FLYING_SPEED, 1.25)
                .add(Attributes.ARMOR, 3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.1);
    }

    static void randomize(IceCrystalPegasus horse, RandomSource random) {
        set(horse, Attributes.MAX_HEALTH, 28 + random.nextInt(13));
        set(horse, Attributes.MOVEMENT_SPEED, (10 + random.nextDouble() * 10) / GROUND_BLOCKS_PER_SECOND);
        set(horse, Attributes.JUMP_STRENGTH, jumpImpulse(2.5 + random.nextDouble() * 3.5));
        set(horse, Attributes.FLYING_SPEED, 1 + random.nextDouble() * 0.5);
        horse.setSwimmingSpeed(4 + random.nextFloat() * 2);
        horse.setHealth(horse.getMaxHealth());
    }

    static void inherit(IceCrystalPegasus a, IceCrystalPegasus b, IceCrystalPegasus baby, RandomSource random) {
        inherit(a, b, baby, Attributes.MAX_HEALTH, 28, 40, random);
        inherit(a, b, baby, Attributes.MOVEMENT_SPEED, 10 / GROUND_BLOCKS_PER_SECOND, 20 / GROUND_BLOCKS_PER_SECOND, random);
        inherit(a, b, baby, Attributes.JUMP_STRENGTH, MIN_JUMP, MAX_JUMP, random);
        inherit(a, b, baby, Attributes.FLYING_SPEED, 1, 1.5, random);
        baby.setSwimmingSpeed((float) AbstractHorse.createOffspringAttribute(a.swimmingSpeed(), b.swimmingSpeed(), 4, 6, random));
        baby.setHealth(baby.getMaxHealth());
    }

    private static void inherit(IceCrystalPegasus a, IceCrystalPegasus b, IceCrystalPegasus baby,
                                Holder<Attribute> attribute, double minimum, double maximum, RandomSource random) {
        set(baby, attribute, AbstractHorse.createOffspringAttribute(a.getAttributeBaseValue(attribute),
                b.getAttributeBaseValue(attribute), minimum, maximum, random));
    }

    private static void set(IceCrystalPegasus horse, Holder<Attribute> attribute, double value) {
        horse.getAttribute(attribute).setBaseValue(value);
    }

    private static double jumpImpulse(double height) {
        double low = 0, high = 2;
        for (int iteration = 0; iteration < 32; iteration++) {
            double impulse = (low + high) * 0.5;
            double peak = 0;
            for (double velocity = impulse; velocity > 0; velocity = (velocity - 0.08) * 0.98) peak += velocity;
            if (peak < height) low = impulse; else high = impulse;
        }
        return (low + high) * 0.5;
    }
}
