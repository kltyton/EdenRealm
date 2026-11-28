package com.kltyton.eden_realm.client.animation.villager;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.kltyton.eden_realm.client.animation.attention.PlayerAttentionTracker;
import com.kltyton.eden_realm.client.animation.math.AnimationMath;
import com.kltyton.eden_realm.client.renderer.entity.passive.villager.PlainsVillagerRenderState;
import com.kltyton.eden_realm.common.entity.passive.villager.PlainsVillager;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Client visual attention and secondary motion, applied after authored keyframes.
 */
public final class PlainsVillagerLivelyAnimation {
    private static final double ACQUIRE_RADIUS = 6;
    private static final double KEEP_RADIUS = 7;
    private static final PlayerAttentionTracker.Config ATTENTION =
            new PlayerAttentionTracker.Config(ACQUIRE_RADIUS, KEEP_RADIUS, 100);
    private static final String[] AUTHORED_HEAD_CHAIN = {"Root", "body", "UpperBody", "head"};
    private final Map<PlainsVillager, Entry> states = new WeakHashMap<>();
    private final PlayerAttentionTracker<PlainsVillager> attention = new PlayerAttentionTracker<>(ATTENTION);

    private static final class Entry {
        final PlainsVillagerMotion motion;

        Entry(PlainsVillager entity) {
            UUID id = entity.getUUID();
            motion = new PlainsVillagerMotion(id.getMostSignificantBits() ^ id.getLeastSignificantBits());
        }
    }

    /**
     * Contains no entity or Level reference; bone application only consumes this frame's data.
     */
    public record Frame(PlainsVillagerMotion motion, double time, double yaw, double pitch,
                        boolean hasTarget, double speed, double bodyYaw, boolean disabled) {
    }

    public Frame extract(PlainsVillager entity, PlainsVillagerRenderState state, float partialTick) {
        Entry entry = states.computeIfAbsent(entity, Entry::new);
        boolean disabled = !entity.isAlive() || entity.isSleeping() || state.bedOrientation != null;
        double time = (entity.tickCount + partialTick) / 20.0;
        PlayerAttentionTracker.Frame attentionFrame =
                attention.update(entity, time, partialTick, state.bodyRot, !disabled, !state.speaking);
        double yaw = 0;
        double pitch = 0;
        if (state.speaking) {
            // The server's LookControl already tracks the conversation partner, including in multiplayer.
            yaw = state.yRot;
            pitch = state.xRot;
        } else if (attentionFrame.hasTarget()) {
            yaw = attentionFrame.yaw();
            pitch = attentionFrame.pitch();
        }
        double speed = AnimationMath.clamp(entity.getDeltaMovement().horizontalDistance() / 0.18, 0, 1);
        return new Frame(entry.motion, attentionFrame.time(), yaw, pitch,
                state.speaking || attentionFrame.hasTarget(), speed, state.bodyRot, disabled);
    }

    public void apply(Frame frame, BoneSnapshots bones) {
        BoneSnapshot flags = required(bones, "alive_flags");
        double authoredYaw = 0;
        double authoredPitch = 0;
        for (String name : AUTHORED_HEAD_CHAIN) {
            BoneSnapshot bone = required(bones, name);
            authoredYaw -= Math.toDegrees(bone.getRotY());
            authoredPitch -= Math.toDegrees(bone.getRotX());
        }
        PlainsVillagerMotion.Pose pose = frame.motion.update(new PlainsVillagerMotion.Input(
                frame.time, frame.yaw, frame.pitch, frame.hasTarget, frame.speed,
                flags.getScaleX(), flags.getScaleY(), flags.getScaleZ(),
                authoredYaw, authoredPitch, frame.bodyYaw, frame.disabled));
        for (int i = 0; i < PlainsVillagerMotion.BONES.length; i++) {
            BoneSnapshot bone = required(bones, PlainsVillagerMotion.BONES[i]);
            double y = pose.get(i, 4);
            if (i == 4 || i == 5) {
                double open = AnimationMath.clamp(required(bones, i == 4 ? "Eyelid" : "Eyelid2").getTranslateY(), 0, 2);
                y = Math.max(-open, Math.min(0, y));
            }
            // GeckoLib's X/Y rotation signs oppose Minecraft's facing angles.
            bone.setRotation((float) -Math.toRadians(pose.get(i, 0)),
                            (float) -Math.toRadians(pose.get(i, 1)), (float) Math.toRadians(pose.get(i, 2)))
                    .setTranslation((float) pose.get(i, 3), (float) y, (float) pose.get(i, 5))
                    .setScale(1, 1, 1);
        }
    }

    private static BoneSnapshot required(BoneSnapshots bones, String name) {
        return bones.get(name).orElseThrow(() -> new IllegalStateException("Missing plains villager bone: " + name));
    }
}
