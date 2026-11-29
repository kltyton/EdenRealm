package com.kltyton.eden_realm.client.renderer.entity.passive.deer;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.passive.deer.SpiritDeer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class SpiritDeerRenderer<R extends LivingEntityRenderState & GeoRenderState>
        extends GeoEntityRenderer<SpiritDeer, R> {
    private static final DataTicket<Boolean> GRAZING_TICKET =
            DataTicket.create("eden_realm:spirit_deer_grazing", Boolean.class);

    public SpiritDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ERConstants.id("passive/spirit_deer")));
        shadowRadius = 0.7F;
        withRenderLayer(new SpiritDeerGlowLayer<>(this));
    }

    @Override
    public void addRenderData(SpiritDeer entity, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.addGeckolibData(GRAZING_TICKET, entity.isGrazing());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
        R state = pass.renderState();
        if (state.deathTime > 0.0F || state.getOrDefaultGeckolibData(GRAZING_TICKET, false)) {
            return;
        }
        float yawDeg = Mth.clamp(state.yRot, -48.0F, 48.0F);
        float pitchDeg = Mth.clamp(state.xRot, -22.0F, 22.0F);
        if (Math.abs(yawDeg) < 0.25F && Math.abs(pitchDeg) < 0.25F) {
            return;
        }
        float yawRad = (float) -Math.toRadians(yawDeg);
        float pitchRad = (float) -Math.toRadians(pitchDeg);
        bones.ifPresent("neck2", neck -> neck.setRotation(
                neck.getRotX() + pitchRad * 0.30F,
                neck.getRotY() + yawRad * 0.30F,
                neck.getRotZ()));
        bones.ifPresent("head", head -> head.setRotation(
                head.getRotX() + pitchRad * 0.70F,
                head.getRotY() + yawRad * 0.70F,
                head.getRotZ()));
    }

    /**
     * GeckoLib {@link AutoGlowingGeoLayer} using {@code spirit_deer_glowmask.png} with
     * {@link LightCoordsUtil#FULL_BRIGHT} and vanilla {@link RenderTypes#eyes(Identifier)} so the
     * emissive cyan markings glow cleanly at full brightness under both vanilla MC 26.2 and Iris shaders.
     */
    private static final class SpiritDeerGlowLayer<R extends LivingEntityRenderState & GeoRenderState>
            extends AutoGlowingGeoLayer<SpiritDeer, Void, R> {
        private SpiritDeerGlowLayer(GeoRenderer<SpiritDeer, Void, R> renderer) {
            super(renderer);
        }

        @Override
        protected int getBrightness(R renderState) {
            return LightCoordsUtil.FULL_BRIGHT;
        }

        @Override
        protected @Nullable RenderType getRenderType(R renderState) {
            Identifier texture = getTextureResource(renderState);
            boolean invisible = renderState.isInvisible;
            if (invisible && !renderState.getOrDefaultGeckolibData(DataTickets.INVISIBLE_TO_PLAYER, false)) {
                return RenderTypes.entityTranslucentCullItemTarget(texture);
            }
            if (invisible) {
                return renderState.appearsGlowing() ? RenderTypes.outline(texture) : null;
            }
            return RenderTypes.eyes(texture);
        }
    }
}
