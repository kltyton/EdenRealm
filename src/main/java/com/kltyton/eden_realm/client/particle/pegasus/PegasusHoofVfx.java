package com.kltyton.eden_realm.client.particle.pegasus;

import com.geckolib.renderer.base.RenderPassInfo;
import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.client.animation.pose.RenderFrameClock;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import com.kltyton.lumenfx.api.client.attachment.EntityLocatorAttachments;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = ERConstants.MOD_ID, value = Dist.CLIENT)
public final class PegasusHoofVfx {
    private static final String[] LOCATORS = {
            "hoof_fx_front_left", "hoof_fx_front_right", "hoof_fx_rear_left", "hoof_fx_rear_right"
    };
    private static final EntityLocatorAttachments ATTACHMENTS =
            new EntityLocatorAttachments(ERConstants.id("pegasus/aurora_trail"), LOCATORS.length);
    private static final Map<IceCrystalPegasus, HorseListeners> LISTENERS = new IdentityHashMap<>();

    private PegasusHoofVfx() { }

    public static void prepare(IceCrystalPegasus horse, RenderPassInfo<?> pass, Vec3 actorPosition) {
        if (horse.hoofEffectState() == IceCrystalPegasus.HoofEffectState.OFF || horse.isRemoved()) {
            ATTACHMENTS.deactivate(horse);
            LISTENERS.remove(horse);
            return;
        }
        long frame = RenderFrameClock.current();
        float scale = horse.getScale() * horse.getAgeScale();
        var session = ATTACHMENTS.beginFrame(horse, actorPosition, scale, frame);
        if (!session.isActive()) {
            LISTENERS.remove(horse);
            return;
        }
        HorseListeners entry = LISTENERS.get(horse);
        if (entry == null) {
            entry = new HorseListeners(session, LOCATORS.length);
            LISTENERS.put(horse, entry);
        } else {
            entry.session = session;
        }
        for (int i = 0; i < LOCATORS.length; i++) {
            String locator = LOCATORS[i];
            if (pass.model().getLocator(locator).isEmpty()) {
                throw new IllegalStateException("Missing pegasus hoof locator: " + locator);
            }
            // GeckoLib's world sample uses the tick position. The local sample is relative to the rendered entity root.
            pass.addLocatorPositionListener(locator, entry.listeners[i]);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel activeLevel = Minecraft.getInstance().level;
        ATTACHMENTS.deactivateWhere(
                activeLevel,
                entity -> entity instanceof IceCrystalPegasus horse
                        && horse.hoofEffectState() == IceCrystalPegasus.HoofEffectState.OFF);
        var iterator = LISTENERS.keySet().iterator();
        while (iterator.hasNext()) {
            IceCrystalPegasus horse = iterator.next();
            if (horse.isRemoved() || activeLevel == null || horse.level() != activeLevel
                    || horse.hoofEffectState() == IceCrystalPegasus.HoofEffectState.OFF) {
                iterator.remove();
            }
        }
    }

    private static final class HorseListeners {
        private EntityLocatorAttachments.Session session;
        private final RenderPassInfo.BonePositionListener[] listeners;

        private HorseListeners(EntityLocatorAttachments.Session session, int count) {
            this.session = session;
            this.listeners = new RenderPassInfo.BonePositionListener[count];
            for (int i = 0; i < count; i++) {
                int slot = i;
                this.listeners[i] = (world, model, local) -> {
                    if (local != null) {
                        this.session.sampleLocalIfFrame(slot, local, RenderFrameClock.current());
                    }
                };
            }
        }
    }
}
