package com.kltyton.eden_realm.mixin.client;

import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps a rider's own vehicle out of inside-box picks while preserving explicit rider interaction. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMountPickMixin {
    @WrapOperation(method = "raycastHitResult", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/component/AttackRange;getClosesetHit(Lnet/minecraft/world/entity/Entity;FLjava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult edenRealm$attackRangeTargets(AttackRange range, Entity cameraEntity, float partialTick,
                                                  Predicate<Entity> matching, Operation<HitResult> original) {
        return original.call(range, cameraEntity, partialTick, edenRealm$mountTargets(matching, cameraEntity));
    }

    @WrapOperation(method = "pick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private static @Nullable EntityHitResult edenRealm$interactionTargets(Entity cameraEntity, Vec3 from, Vec3 to,
            AABB box, Predicate<Entity> matching, double maxDistanceSquared, Operation<EntityHitResult> original) {
        return original.call(cameraEntity, from, to, box, edenRealm$mountTargets(matching, cameraEntity), maxDistanceSquared);
    }

    @Unique
    private static Predicate<Entity> edenRealm$mountTargets(Predicate<Entity> matching, Entity cameraEntity) {
        Entity vehicle = cameraEntity.getRootVehicle();
        if (!(vehicle instanceof FlyingMount)) return matching;
        return matching.and(candidate -> candidate.getRootVehicle() != vehicle || candidate.canRiderInteract());
    }
}
