package gtnhtweaks.modules.hands.client;

/**
 * A move of the hand and its item: a shift in the space of the camera, in blocks, then turns in degrees around the
 * grip, pitch around X, yaw around Y and roll around Z. Poses add up: every animation adds its own to the hand.
 */
public final class Pose {

    public float x, y, z;
    public float pitch, yaw, roll;

    public Pose clear() {
        x = y = z = pitch = yaw = roll = 0;
        return this;
    }

    /** Adds the pose times the weight. */
    public Pose add(Pose other, float weight) {
        x += other.x * weight;
        y += other.y * weight;
        z += other.z * weight;
        pitch += other.pitch * weight;
        yaw += other.yaw * weight;
        roll += other.roll * weight;
        return this;
    }

    public Pose set(float x, float y, float z, float pitch, float yaw, float roll) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.pitch = pitch;
        this.yaw = yaw;
        this.roll = roll;
        return this;
    }

    public boolean isRest() {
        return x == 0 && y == 0 && z == 0 && pitch == 0 && yaw == 0 && roll == 0;
    }
}
