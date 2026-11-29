package com.kltyton.eden_realm.client.particle.unicorn;

import com.geckolib.renderer.base.RenderPassInfo;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant;
import com.kltyton.lumenfx.api.client.attachment.EntityLocatorAttachments;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Theme-crafted four-hoof LumenFX attachment host for all seven unicorn variants
 * (sakura & sunset clouds, celestial feathers, frost snowflakes & shards, prism rainbows & bubbles,
 * dawn sunbursts, emerald leaves & fireflies, starry crescent moons & nebulae; no horn or wing VFX).
 */
@EventBusSubscriber(modid = ERConstants.MOD_ID, value = Dist.CLIENT)
public final class UnicornVfx {
    private static final String[] HOOF_LOCATORS = {
            "hoof_fx_front_left", "hoof_fx_front_right", "hoof_fx_rear_left", "hoof_fx_rear_right"
    };

    private static final EnumMap<UnicornVariant, EntityLocatorAttachments> HOOF_CHANNELS = new EnumMap<>(UnicornVariant.class);
    private static final Map<UnicornEntity, EntityListeners> LISTENERS = new IdentityHashMap<>();

    static {
        for (UnicornVariant variant : UnicornVariant.values()) {
            HOOF_CHANNELS.put(variant, new EntityLocatorAttachments(variant.hoofEffectId(), HOOF_LOCATORS.length));
        }
    }

    private UnicornVfx() { }

    public static void prepare(UnicornEntity unicorn, RenderPassInfo<?> pass, Vec3 actorPosition) {
        UnicornEntity.EffectState state = unicorn.effectState();
        EntityLocatorAttachments hooves = HOOF_CHANNELS.get(unicorn.variant());
        if (state == UnicornEntity.EffectState.OFF || unicorn.isRemoved()) {
            hooves.deactivate(unicorn);
            LISTENERS.remove(unicorn);
            return;
        }

        long frame = RenderFrameClock.current();
        float scale = unicorn.getScale() * (unicorn.isBaby() ? 0.7F : 1.0F);
        EntityListeners entry = LISTENERS.computeIfAbsent(unicorn, ignored -> new EntityListeners(HOOF_LOCATORS.length));
        var session = hooves.beginFrame(unicorn, actorPosition, scale, frame);
        entry.session = session;
        if (!session.isActive()) {
            return;
        }
        for (int i = 0; i < HOOF_LOCATORS.length; i++) {
            String locator = HOOF_LOCATORS[i];
            if (pass.model().getLocator(locator).isPresent()) {
                pass.addLocatorPositionListener(locator, entry.listeners[i]);
            }
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel activeLevel = Minecraft.getInstance().level;
        for (EntityLocatorAttachments hooves : HOOF_CHANNELS.values()) {
            hooves.deactivateWhere(activeLevel,
                    entity -> entity instanceof UnicornEntity unicorn && unicorn.effectState() == UnicornEntity.EffectState.OFF);
        }
        var iterator = LISTENERS.keySet().iterator();
        while (iterator.hasNext()) {
            UnicornEntity unicorn = iterator.next();
            if (unicorn.isRemoved() || activeLevel == null || unicorn.level() != activeLevel
                    || unicorn.effectState() == UnicornEntity.EffectState.OFF) {
                iterator.remove();
            }
        }
    }

    private static final class EntityListeners {
        private EntityLocatorAttachments.Session session;
        private final RenderPassInfo.BonePositionListener[] listeners;

        private EntityListeners(int count) {
            this.listeners = new RenderPassInfo.BonePositionListener[count];
            for (int i = 0; i < count; i++) {
                int slot = i;
                this.listeners[i] = (world, model, local) -> {
                    var current = this.session;
                    if (local != null && current != null && current.isActive()) {
                        current.sampleLocalIfFrame(slot, local, RenderFrameClock.current());
                    }
                };
            }
        }
    }
}
