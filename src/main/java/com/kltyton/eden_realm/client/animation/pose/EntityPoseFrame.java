package com.kltyton.eden_realm.client.animation.pose;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Owns numeric bone values, never GeckoLib's mutable per-pass snapshots. */
public final class EntityPoseFrame {
    private record Pose(float x, float y, float z, float tx, float ty, float tz,
                        float sx, float sy, float sz, boolean hidden, boolean childrenHidden) {
        Pose(BoneSnapshot bone) {
            this(bone.getRotX(), bone.getRotY(), bone.getRotZ(), bone.getTranslateX(), bone.getTranslateY(), bone.getTranslateZ(),
                    bone.getScaleX(), bone.getScaleY(), bone.getScaleZ(), bone.isHidden(), bone.areChildrenHidden());
        }

        void apply(BoneSnapshot bone) {
            bone.setRotation(x, y, z).setTranslation(tx, ty, tz).setScale(sx, sy, sz)
                    .skipRender(hidden).skipChildrenRender(childrenHidden);
        }
    }

    private @Nullable BakedGeoModel model;
    private long frame = -1;
    private double age;
    private final Map<String, Pose> pose = new HashMap<>();
    private BonePoseTransition transition = new BonePoseTransition();

    public BonePoseTransition transition(BakedGeoModel model) {
        if (this.model != model) {
            this.model = model;
            frame = -1;
            pose.clear();
            transition = new BonePoseTransition();
        }
        return transition;
    }

    public boolean matches(BakedGeoModel model, double age) {
        return this.model == model && frame == RenderFrameClock.current() && this.age == age;
    }

    public void capture(BakedGeoModel model, double age, BoneSnapshots bones) {
        pose.clear();
        model.boneLookup().get().forEach((name, _) -> bones.ifPresent(name, bone -> pose.put(name, new Pose(bone))));
        this.model = model;
        this.age = age;
        frame = RenderFrameClock.current();
    }

    public void apply(BoneSnapshots bones) {
        pose.forEach((name, value) -> bones.ifPresent(name, value::apply));
    }
}
