package com.kltyton.eden_realm.client.renderer.entity.mount;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/** A frame-local attachment with a rigid orientation independent of model stretch. */
public final class MountSeatPose {
    private final Vec3 position;
    private final Quaternionf rotation;

    public MountSeatPose(Matrix4f transform, Quaternionfc rotation, Vec3 mountPosition) {
        position = mountPosition.add(transform.m30(), transform.m31(), transform.m32());
        this.rotation = new Quaternionf(rotation).normalize();
    }

    public Vec3 riderPosition(Vec3 vehicleAttachment) {
        return eyePosition(vehicleAttachment, 0);
    }

    /** The passenger attachment is expressed in the model's local axes, before world yaw. */
    public Vec3 eyePosition(Vec3 vehicleAttachment, double eyeHeight) {
        Vector3f offset = rotation.transform(new Vector3f((float) -vehicleAttachment.x,
                (float) (eyeHeight - vehicleAttachment.y), (float) -vehicleAttachment.z));
        return position.add(offset.x, offset.y, offset.z);
    }

    public Quaternionf riderRotation(float bodyYaw) {
        return new Quaternionf(rotation).rotateY((bodyYaw - 180) * Mth.DEG_TO_RAD);
    }

    /** Projects the seat's up axis into the view plane without changing mouse yaw or pitch. */
    public float cameraRoll(float yaw, float pitch) {
        Quaternionf look = new Quaternionf().rotationYXZ(-yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD, 0);
        Vector3f up = rotation.transform(new Vector3f(0, 1, 0));
        Vector3f viewUp = look.transform(new Vector3f(0, 1, 0));
        Vector3f viewLeft = look.transform(new Vector3f(1, 0, 0));
        float x = up.dot(viewLeft);
        float y = up.dot(viewUp);
        if (x * x + y * y < 1.0E-6F) {
            Vector3f left = rotation.transform(new Vector3f(1, 0, 0));
            return (float) Math.atan2(left.dot(viewUp), left.dot(viewLeft)) * Mth.RAD_TO_DEG;
        }
        return (float) Math.atan2(-x, y) * Mth.RAD_TO_DEG;
    }
}
