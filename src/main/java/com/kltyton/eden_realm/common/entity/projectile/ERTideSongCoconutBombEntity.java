package com.kltyton.eden_realm.common.entity.projectile;

import com.kltyton.eden_realm.registry.EREntityTypes;
import com.kltyton.eden_realm.registry.content.item.ERCoconutItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public final class ERTideSongCoconutBombEntity extends ThrowableItemProjectile {
    private static final float EXPLOSION_RADIUS = 4.0F;

    public ERTideSongCoconutBombEntity(EntityType<? extends ERTideSongCoconutBombEntity> type, Level level) {
        super(type, level);
    }

    public ERTideSongCoconutBombEntity(Level level, LivingEntity owner, ItemStack itemStack) {
        super(EREntityTypes.TIDE_SONG_COCONUT_BOMB.get(), owner, level, itemStack);
    }

    public ERTideSongCoconutBombEntity(Level level, double x, double y, double z, ItemStack itemStack) {
        super(EREntityTypes.TIDE_SONG_COCONUT_BOMB.get(), x, y, z, level, itemStack);
    }

    @Override
    protected Item getDefaultItem() {
        return ERCoconutItems.TIDE_SONG_COCONUT_BOMB.get();
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverLevel) {
            DamageSource damageSource = Explosion.getDefaultDamageSource(serverLevel, this);
            serverLevel.explode(this, damageSource, new CoconutBombExplosionDamageCalculator(this),
                    this.position(), EXPLOSION_RADIUS, false, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }

    private static final class CoconutBombExplosionDamageCalculator extends EntityBasedExplosionDamageCalculator {
        private CoconutBombExplosionDamageCalculator(Entity source) {
            super(source);
        }

        @Override
        public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
            float damage = super.getEntityDamageAmount(explosion, entity, exposure);
            return entity instanceof LivingEntity ? damage : damage * 2.0F;
        }
    }
}

