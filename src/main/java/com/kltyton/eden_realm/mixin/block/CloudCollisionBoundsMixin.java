package com.kltyton.eden_realm.mixin.block;

import com.kltyton.eden_realm.common.block.cloud.ERSinkingCloudBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cloud collision variants stay inside their block despite requiring dynamic shape evaluation. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class CloudCollisionBoundsMixin {
    @ModifyReturnValue(method = "hasLargeCollisionShape", at = @At("RETURN"))
    private boolean edenRealm$boundedCloudCollision(boolean original) {
        return original && !(((BlockBehaviour.BlockStateBase) (Object) this).getBlock() instanceof ERSinkingCloudBlock);
    }
}
