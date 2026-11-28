package com.kltyton.eden_realm.mixin.client.render;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.kltyton.lumenfx.client.render.motion.MotionHistory;
import com.kltyton.lumenfx.client.render.motion.SourceVertexIdentity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Associates animated Gecko vertices with their persistent baked face and vertex. */
@Mixin(GeoQuad.class)
abstract class GeoQuadMotionIdentityMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;addVertex(FFFIFFIIFFF)V"))
    private void edenRealm$vertexIdentity(VertexConsumer consumer, float x, float y, float z, int color,
                                         float u, float v, int overlay, int light, float nx, float ny, float nz,
                                         Operation<Void> original, @Local GeoVertex vertex) {
        boolean capturing = MotionHistory.INSTANCE.isCapturingVertices();
        if (capturing) SourceVertexIdentity.push(this, vertex);
        try { original.call(consumer, x, y, z, color, u, v, overlay, light, nx, ny, nz); }
        finally { if (capturing) SourceVertexIdentity.pop(); }
    }
}
