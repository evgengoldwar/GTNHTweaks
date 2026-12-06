package gtnhtweaks.modules.hands.client;

/**
 * An animation of the hand by key poses: each key is a time from 0 to 1, then x, y, z, pitch, yaw and roll as in
 * {@link Pose}. Between the keys the pose follows a cubic curve, smooth through every key and still at the ends.
 */
public final class Clip {

    /** Length in ticks. */
    public final float ticks;
    private final float[][] keys;

    public Clip(float ticks, float[]... keys) {
        this.ticks = ticks;
        this.keys = keys;
    }

    /** Adds the pose at the time, from 0 to 1, times the weight. */
    public void sample(float time, float weight, Pose out) {
        if (weight == 0) return;
        float t = Math.max(0, Math.min(1, time));
        int next = 1;
        while (next < keys.length - 1 && t > keys[next][0]) next++;
        int previous = next - 1;
        float span = Math.max(1e-4F, keys[next][0] - keys[previous][0]);
        float s = Math.max(0, Math.min(1, (t - keys[previous][0]) / span));
        out.x += value(previous, next, s, span, 1) * weight;
        out.y += value(previous, next, s, span, 2) * weight;
        out.z += value(previous, next, s, span, 3) * weight;
        out.pitch += value(previous, next, s, span, 4) * weight;
        out.yaw += value(previous, next, s, span, 5) * weight;
        out.roll += value(previous, next, s, span, 6) * weight;
    }

    private float value(int previous, int next, float s, float span, int c) {
        float s2 = s * s, s3 = s2 * s;
        return (2 * s3 - 3 * s2 + 1) * keys[previous][c] + (s3 - 2 * s2 + s) * span * tangent(previous, c)
            + (-2 * s3 + 3 * s2) * keys[next][c]
            + (s3 - s2) * span * tangent(next, c);
    }

    private float tangent(int key, int c) {
        if (key == 0 || key == keys.length - 1) return 0;
        return (keys[key + 1][c] - keys[key - 1][c]) / (keys[key + 1][0] - keys[key - 1][0]);
    }

    /** A key: the time, then the pose. */
    public static float[] key(float time, float x, float y, float z, float pitch, float yaw, float roll) {
        return new float[] { time, x, y, z, pitch, yaw, roll };
    }

    /** A key at rest. */
    public static float[] rest(float time) {
        return key(time, 0, 0, 0, 0, 0, 0);
    }
}
