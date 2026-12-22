package gtnhtweaks.modules.extrautilities.client;

import static gtnhtweaks.common.model.Shapes.box;
import static gtnhtweaks.common.model.Shapes.cube;
import static gtnhtweaks.common.model.Shapes.easeOut;
import static gtnhtweaks.common.model.Shapes.endGlow;
import static gtnhtweaks.common.model.Shapes.face;
import static gtnhtweaks.common.model.Shapes.frac;
import static gtnhtweaks.common.model.Shapes.glow;
import static gtnhtweaks.common.model.Shapes.mix;
import static gtnhtweaks.common.model.Shapes.rand;
import static gtnhtweaks.common.model.Shapes.translucent;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glRotatef;
import static org.lwjgl.opengl.GL11.glScalef;
import static org.lwjgl.opengl.GL11.glTranslatef;

import gtnhtweaks.common.model.EyeSpace;
import gtnhtweaks.common.model.Shapes;

/**
 * The steel right hand of a robot from the future, a cigarette held between the index and middle fingers, the filter
 * to the palm side and the burning end out of the back of the hand. Over a cycle of {@link #PERIOD} seconds it lights
 * the cigarette from a flame out of the tip of its thumb, takes a drag, lets the smoke out, knocks the ash off, takes
 * another drag, and lets the cigarette go out at the end, to light it again.
 * <p>
 * In first person it is drawn in place of the arm of the player ({@link #renderAsArm}): for a drag the arm brings the
 * filter to the mouth and the smoke comes out before the eyes. Elsewhere ({@link #render}) it stands on its forearm.
 * <p>
 * The model is made with the wrist at the origin, the fingers up (+y), the palm toward +z and the thumb at +x, as a
 * right hand is seen palm on. In the rain the cigarette smoulders less, at night the light on the wrist burns brighter.
 */
public final class TerminatorHandModel implements CompanionModel {

    public static final TerminatorHandModel INSTANCE = new TerminatorHandModel();

    private static final int STEEL = 0x9AA1A9;
    private static final int STEEL_LIGHT = 0xCDD3DA;
    private static final int STEEL_DARK = 0x5A6068;
    private static final int JOINT = 0x2E3135;
    private static final int CABLE = 0x23262A;
    private static final int RED_LIGHT = 0xFF2418;
    private static final int RED_DIM = 0x7A120C;
    private static final int PAPER = 0xF2F0E9;
    private static final int FILTER = 0xD68A3E;
    private static final int FILTER_DOTS = 0xB86E2A;
    private static final int ASH = 0x8A8580;
    private static final int ASH_DARK = 0x55504C;
    private static final int EMBER_COLD = 0x3E2A22;
    private static final int EMBER_DIM = 0xA8300C;
    private static final int EMBER_HOT = 0xFFB040;
    private static final int FLAME = 0xFFC845;
    private static final int FLAME_TIP = 0xFF7A1E;
    private static final int FLAME_CORE = 0x7FB2FF;
    private static final int SMOKE = 0xD9D9D9;
    private static final int SPARK = 0xFFD070;

    /** Seconds of one cycle: light, drag, smoke, ash, drag, smoke, going out. */
    private static final double PERIOD = 24;

    /** Turned from the viewer when it stands, so the cigarette is seen from the side. */
    private static final float THREE_QUARTERS = -70;
    /** The wrist of the standing hand, in the unit cube. */
    private static final float STAND_WRIST = -0.12F;

    /** The cigarette: between the index and middle fingers at x and y, along z from the burning end to the filter. */
    private static final float CIG_X = 0.047F, CIG_Y = 0.265F, CIG_Z = 0.012F, CIG_R = 0.0135F;
    private static final float CIG_END = -0.17F, CIG_FILTER = 0.055F, CIG_BACK = 0.11F;

    /** The base of the thumb. */
    private static final float THUMB_X = 0.09F, THUMB_Y = 0.035F, THUMB_Z = 0.02F;

    /**
     * As an arm, in the space of the right arm of the player model after its postRender (+y from the shoulder to the
     * fist, in blocks): the middle of the arm across, where the wrist goes, where the shoulder is, the size, and the
     * turn around the arm that brings the burning end toward the middle of the screen.
     */
    private static final float ARM_X = -1 / 16F, ARM_WRIST = 6F / 16, ARM_ELBOW = 2F / 16, ARM_SHOULDER = -2 / 16F,
        ARM_SCALE = 1.35F, ARM_TURN = 15, ARM_BEND = -20;
    /**
     * At rest: how far the forearm is raised at the elbow, and the turn of the hand on the wrist that faces the palm
     * to the middle of the screen. For a drag: where the fist goes, in the space of the eye, as the arm bends at the
     * elbow; the turn of the hand that brings the filter to the mouth, and how much less it is bent back.
     */
    private static final float REST_LIFT = -15, REST_ROLL = 150, MOUTH_X = 0.04F, MOUTH_Y = -0.09F, MOUTH_Z = -0.3F,
        WRIST_ROLL = 200, WRIST_UNBEND = 20;
    /**
     * How much of the way to the mouth the forearm lacks is made up by moving the arm at the shoulder: all of it would
     * bring the hand into the eye, so it stops in front of the face.
     */
    private static final float REACH = 0.5F;
    /** Where the smoke comes out of the mouth, in the space of the eye. */
    private static final float BREATH_X = 0, BREATH_Y = -0.13F, BREATH_Z = -0.14F;

    private TerminatorHandModel() {}

    /** What the hand is doing at a moment of the cycle. */
    private static final class Act {

        /** The thumb reaching to the end, and its flame. */
        float reach, flame;
        /** At the mouth (as an arm) or raised (standing). */
        float drag;
        /** The quick shakes that knock the ash off. */
        float knock;
        /** How hot the end burns, 0 out to 1 drawn on. */
        float heat;
        /** Seconds since the smoke started to come out, negative for none. */
        double breath;
        /** Seconds since the ash was knocked off, negative for none. */
        double ash;
        /** Seconds into the cycle. */
        double u;
        double t;
    }

    private static Act act(double time, int seed, Mood mood) {
        Act a = new Act();
        a.t = time + rand(seed, 0) * 1000;
        double u = a.u = frac(a.t / PERIOD) * PERIOD;
        a.reach = phase(u, 0, 0.7, 2.3, 3);
        a.flame = phase(u, 0.6, 0.8, 2.1, 2.3);
        a.drag = Math.max(smooth(u, 3.5, 4.5, 5.6, 6.6), smooth(u, 15.5, 16.5, 17.4, 18.4));
        a.knock = u > 11.8 && u < 12.6 ? (float) Math.sin((u - 11.8) / 0.8 * Math.PI * 3) : 0;
        a.breath = u > 6.2 && u < 10 ? u - 6.2 : u > 18 && u < 21.8 ? u - 18 : -1;
        a.ash = u > 12.05 && u < 13 ? u - 12.05 : -1;

        // out at first, caught by the flame, hot while drawn on, dying at the end of the cycle
        float lit = u < 1.3 ? 0
            : u < 1.8 ? (float) (u - 1.3) / 0.5F : u > 21.5 ? (float) Math.max(0, (23.5 - u) / 2) : 1;
        float smoulder = 0.42F + 0.12F * (float) Math.sin(a.t * 2.3) + 0.08F * (float) Math.sin(a.t * 5.7);
        float heat = smoulder * lit * (1 - mood.rain * 0.6F);
        heat = Math.max(heat, a.flame * (float) Math.max(0, Math.min(1, (u - 0.9) / 0.7)) * 0.85F);
        heat = Math.max(heat, a.drag * lit * (0.85F + 0.15F * (float) Math.sin(a.t * 17)));
        a.heat = Math.min(1, heat);
        return a;
    }

    /** 0 before start, eased up to 1 by up, 1 until down, eased back to 0 by end. */
    private static float phase(double u, double start, double up, double down, double end) {
        if (u <= start || u >= end) return 0;
        if (u < up) return (float) easeOut((u - start) / (up - start));
        if (u <= down) return 1;
        return (float) (1 - easeOut((u - down) / (end - down)));
    }

    /** As phase, but eased in and out both ways, so a move starts and ends at rest. */
    private static float smooth(double u, double start, double up, double down, double end) {
        if (u <= start || u >= end) return 0;
        double x = u < up ? (u - start) / (up - start) : u <= down ? 1 : (end - u) / (end - down);
        return (float) (x * x * (3 - 2 * x));
    }

    @Override
    public void render(double time, int seed, float faceYaw, float facePitch, Mood mood) {
        Act a = act(time, seed, mood);
        glPushMatrix();
        glRotatef(faceYaw + THREE_QUARTERS, 0, 1, 0);
        glRotatef(-facePitch * 0.4F, 1, 0, 0);
        glScalef(0.95F, 0.95F, 0.95F);
        glTranslatef(0, STAND_WRIST, 0);
        // a drag: the hand comes up and turns the filter toward the viewer
        glTranslatef(0, 0.04F * a.drag, 0);
        drawHand(a, mood, -0.5F / 0.95F - STAND_WRIST, 0, 0);
        glPopMatrix();
    }

    /**
     * In first person, in place of the arm of the player: drawn in the space of the right arm of the player model after
     * its postRender, where +y goes from the shoulder down to the fist, at the size of that arm.
     */
    public void renderAsArm(double time, int seed, Mood mood) {
        Act a = act(time, seed, mood);
        glPushMatrix();
        // for a drag the arm is raised and pushed forward at the shoulder as much as the bend at the elbow lacks
        float[] reach = a.drag > 0 ? mouthReach() : null;
        if (reach != null) glTranslatef(reach[0] * a.drag, reach[1] * a.drag, reach[2] * a.drag);
        glPushMatrix();
        glTranslatef(ARM_X, ARM_ELBOW, 0);
        glScalef(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        glRotatef(ARM_TURN, 0, 1, 0);
        drawUpperArm(-(ARM_ELBOW - ARM_SHOULDER) / ARM_SCALE);
        glPopMatrix();
        // at rest the forearm is raised a little at the elbow and rises and falls with the breath
        float lift = (REST_LIFT + 2.5F * (float) Math.sin(a.t * 1.3)) * (1 - a.drag);
        glTranslatef(ARM_X, ARM_ELBOW, 0);
        glRotatef(lift, 1, 0, 0);
        glTranslatef(-ARM_X, -ARM_ELBOW, 0);
        if (reach != null) bendToMouth(a.drag);
        glTranslatef(ARM_X, ARM_WRIST, 0);
        glScalef(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        glRotatef(ARM_TURN, 0, 1, 0);
        drawHand(
            a,
            mood,
            -(ARM_WRIST - ARM_ELBOW) / ARM_SCALE,
            ARM_BEND + WRIST_UNBEND * a.drag,
            REST_ROLL + (WRIST_ROLL - REST_ROLL) * a.drag);
        glPopMatrix();
        if (a.breath >= 0) breathOut(a);
    }

    /** Where the fist is aimed for a drag, from the elbow, in the space of the arm. */
    private static float[] mouthFromElbow() {
        float[] mouth = EyeSpace.current()
            .point(MOUTH_X, MOUTH_Y, MOUTH_Z);
        return new float[] { mouth[0] - ARM_X, mouth[1] - ARM_ELBOW, mouth[2] };
    }

    /** The length of the forearm, from the elbow to the point of the hand brought to the mouth. */
    private static final float FOREARM = ARM_WRIST + 0.15F - ARM_ELBOW;

    /**
     * How far the arm moves at the shoulder for a drag: along the line from the elbow to the mouth, by what the forearm
     * lacks to reach it.
     */
    private static float[] mouthReach() {
        float[] b = mouthFromElbow();
        float lb = (float) Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
        if (lb < 1e-6F) return new float[3];
        float k = Math.max(0, lb - FOREARM) * REACH / lb;
        return new float[] { b[0] * k, b[1] * k, b[2] * k };
    }

    /**
     * Bends the arm at the elbow, so the fist comes up to the mouth. The shoulder moves along the line to the mouth, so
     * the line is the same wherever it is on the way.
     */
    private static void bendToMouth(float drag) {
        float[] b = mouthFromElbow();
        float bx = b[0], by = b[1], bz = b[2];
        float ay = FOREARM;
        // the axis turning +y onto b, and the angle between them
        float cx = ay * bz, cz = -ay * bx;
        float cross = (float) Math.sqrt(cx * cx + cz * cz);
        glTranslatef(ARM_X, ARM_ELBOW, 0);
        if (cross > 1e-6F) {
            float angle = (float) Math.toDegrees(Math.atan2(cross, ay * by));
            glRotatef(angle * drag, cx / cross, 0, cz / cross);
        }
        glTranslatef(-ARM_X, -ARM_ELBOW, 0);
    }

    /** The smoke let out of the mouth after a drag, before the eyes and rising. */
    private static void breathOut(Act a) {
        EyeSpace eye = EyeSpace.current();
        float[] up = eye.direction(0, 1, 0), away = eye.direction(0, 0, -1), side = eye.direction(1, 0, 0);
        float[] from = eye.point(BREATH_X, BREATH_Y, BREATH_Z);
        translucent(true);
        for (int k = 0; k < 9; k++) {
            double p = (a.breath - k * 0.12) / 2.6;
            if (p <= 0 || p >= 1) continue;
            float out = 0.42F * (float) easeOut(p), rise = 0.22F * (float) (p * p) + 0.04F * (float) p;
            float drift = 0.06F * (float) Math.sin(k * 1.9 + p * 3);
            float x = from[0] + away[0] * out + up[0] * rise + side[0] * drift;
            float y = from[1] + away[1] * out + up[1] * rise + side[1] * drift;
            float z = from[2] + away[2] * out + up[2] * rise + side[2] * drift;
            float s = 0.015F + 0.065F * (float) p;
            float alpha = 0.34F * (float) (1 - p) * (float) Math.min(1, p * 10);
            glPushMatrix();
            glTranslatef(x, y, z);
            glRotatef((float) (k * 41 + p * 80), 0.3F, 1, 0.2F);
            Shapes.box(-s, -s, -s, s, s, s, SMOKE, alpha);
            glPopMatrix();
        }
        translucent(false);
    }

    /**
     * @param elbow how far the forearm goes down from the wrist
     * @param bend  the bend of the hand at the wrist, back (-) or forward
     * @param roll  the turn of the hand on the wrist
     */
    private static void drawHand(Act a, Mood mood, float elbow, float bend, float roll) {
        drawForearm(a.t, mood, elbow);
        glPushMatrix();
        glRotatef(roll, 0, 1, 0);
        // bent at the wrist, and standing, back a little for a drag
        glRotatef(bend - 18 * a.drag * (bend == 0 ? 1 : 0), 1, 0, 0);
        // the ash knocked off with quick shakes of the wrist
        glRotatef(9 * a.knock, 1, 0, 0);
        glRotatef(2 * (float) Math.sin(a.t * 0.8), 0, 0, 1);
        drawPalm();
        drawFingers();
        drawCigarette(a);
        drawThumb(a);
        drawSmoke(a);
        glPopMatrix();
    }

    /** The upper arm, from the shoulder down to the elbow at the origin: two bones and the joint of the elbow. */
    private static void drawUpperArm(float shoulder) {
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 0.052F;
            box(x - 0.024F, shoulder, -0.026F, x + 0.024F, 0, 0.026F, STEEL);
            face(x - 0.01F, shoulder, x + 0.01F, -0.01F, 0.0265F, STEEL_LIGHT);
        }
        box(-0.022F, shoulder, -0.062F, 0.022F, -0.03F, -0.024F, STEEL_DARK);
        box(-0.075F, -0.035F, -0.045F, 0.075F, 0.035F, 0.045F, JOINT);
        box(-0.085F, -0.02F, -0.03F, 0.085F, 0.02F, 0.03F, STEEL_DARK);
    }

    /**
     * The forearm: two bones from the elbow to the wrist, a piston between them on the back, cables on the palm side,
     * the housing of the wrist with its red light.
     */
    private static void drawForearm(double t, Mood mood, float elbow) {
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 0.05F;
            box(x - 0.022F, elbow, -0.024F, x + 0.022F, -0.06F, 0.024F, STEEL);
            face(x - 0.01F, elbow, x + 0.01F, -0.07F, 0.0245F, STEEL_LIGHT);
            for (float y = -0.2F; y > elbow + 0.04F; y -= 0.18F) {
                box(x - 0.028F, y - 0.02F, -0.03F, x + 0.028F, y, 0.03F, STEEL_DARK);
            }
        }
        // the piston on the back, sliding a little
        float slide = 0.012F * (float) Math.sin(t * 0.8);
        box(-0.02F, elbow, -0.06F, 0.02F, -0.28F, -0.022F, STEEL_DARK);
        box(-0.011F, -0.28F, -0.052F, 0.011F, -0.1F + slide, -0.03F, STEEL_LIGHT);
        box(-0.018F, -0.1F + slide, -0.058F, 0.018F, -0.07F + slide, -0.022F, JOINT);
        // the cables on the palm side
        for (int k = -1; k <= 1; k++)
            box(k * 0.022F - 0.007F, elbow, 0.024F, k * 0.022F + 0.007F, -0.07F, 0.038F, CABLE);
        // the wrist
        box(-0.085F, -0.075F, -0.045F, 0.085F, -0.005F, 0.045F, STEEL_DARK);
        box(-0.07F, -0.06F, -0.05F, 0.07F, -0.02F, 0.05F, JOINT);
        boolean on = frac(t / 2.7) > 0.08;
        boolean lit = glow();
        face(-0.014F, -0.05F, 0.014F, -0.03F, 0.0505F, on ? mix(RED_LIGHT, 0xFF6050, mood.night * 0.6F) : RED_DIM);
        endGlow(lit);
    }

    /** The palm: the back plate with the bones of the hand on it, the darker palm, the bar of the knuckles. */
    private static void drawPalm() {
        box(-0.098F, 0, -0.03F, 0.098F, 0.2F, 0.032F, STEEL);
        face(-0.085F, 0.015F, 0.085F, 0.185F, 0.0325F, STEEL_DARK);
        // the bones on the back, from the wrist out to every finger
        float[] xs = { 0.07F, 0.023F, -0.023F, -0.07F };
        for (float x : xs) {
            box(x - 0.012F, 0.012F, -0.042F, x + 0.012F, 0.19F, -0.03F, STEEL_LIGHT);
            box(x - 0.016F, 0.17F, -0.046F, x + 0.016F, 0.205F, -0.028F, STEEL_DARK);
        }
        // the heel of the thumb
        box(0.06F, 0.005F, -0.02F, 0.11F, 0.09F, 0.04F, STEEL);
    }

    /** The index and middle fingers a little apart, holding the cigarette; the ring and little fingers curled in. */
    private static void drawFingers() {
        finger(0.07F, 0.2F, -7, 0.038F, 0.085F, 12, 0.055F, 16, 0.04F, 10);
        finger(0.023F, 0.205F, 4, 0.038F, 0.095F, 12, 0.06F, 16, 0.042F, 10);
        finger(-0.023F, 0.2F, 3, 0.037F, 0.085F, 62, 0.055F, 85, 0.04F, 55);
        finger(-0.07F, 0.19F, 8, 0.032F, 0.07F, 68, 0.045F, 85, 0.035F, 55);
    }

    private static void finger(float x, float y, float splay, float width, float first, float bend1, float second,
        float bend2, float third, float bend3) {
        glPushMatrix();
        glTranslatef(x, y, 0);
        glRotatef(splay, 0, 0, 1);
        glRotatef(bend1, 1, 0, 0);
        bone(width, first);
        glRotatef(bend2, 1, 0, 0);
        bone(width * 0.95F, second);
        glRotatef(bend3, 1, 0, 0);
        bone(width * 0.9F, third);
        // the tip
        box(-width * 0.38F, -0.004F, -width * 0.42F, width * 0.38F, 0.008F, width * 0.42F, STEEL_DARK);
        glPopMatrix();
    }

    /** One bone with the joint at its base, along +y; moves to its end. */
    private static void bone(float width, float length) {
        float h = width / 2;
        box(-h * 1.05F, -0.008F, -h * 1.05F, h * 1.05F, 0.01F, h * 1.05F, JOINT);
        box(-h * 0.85F, 0.01F, -h * 0.9F, h * 0.85F, length - 0.004F, h * 0.9F, STEEL);
        // a plate on the back and a tendon on the palm side
        box(-h * 0.55F, 0.016F, -h * 1.0F, h * 0.55F, length - 0.012F, -h * 0.85F, STEEL_LIGHT);
        face(-h * 0.3F, 0.018F, h * 0.3F, length - 0.014F, h * 0.905F, CABLE);
        glTranslatef(0, length, 0);
    }

    /** The cigarette, across the hand: the filter out of the palm side, the burning end out of the back. */
    private static void drawCigarette(Act a) {
        float x0 = CIG_X - CIG_R, x1 = CIG_X + CIG_R, y0 = CIG_Y - CIG_R, y1 = CIG_Y + CIG_R;
        glPushMatrix();
        glTranslatef(0, 0, CIG_Z);
        box(x0, y0, CIG_FILTER, x1, y1, CIG_BACK, FILTER);
        face(x0 + 0.004F, y0 + 0.006F, x1 - 0.004F, y1 - 0.006F, CIG_BACK + 0.0005F, FILTER_DOTS);
        box(x0 - 0.0005F, y0 - 0.0005F, CIG_FILTER - 0.004F, x1 + 0.0005F, y1 + 0.0005F, CIG_FILTER, 0xE8C9A0);
        box(x0, y0, CIG_END + 0.016F, x1, y1, CIG_FILTER - 0.004F, PAPER);
        // the ash, longer as it burns, gone when knocked off
        float ash = a.ash >= 0 ? 0.004F : 0.004F + 0.012F * (float) frac((a.u - 13) / PERIOD);
        box(x0 + 0.001F, y0 + 0.001F, CIG_END + 0.006F - ash, x1 - 0.001F, y1 - 0.001F, CIG_END + 0.016F, ASH);
        box(
            x0 + 0.0015F,
            y0 + 0.0015F,
            CIG_END + 0.004F - ash,
            x1 - 0.0015F,
            y1 - 0.0015F,
            CIG_END + 0.0062F - ash,
            ASH_DARK);
        boolean lit = glow();
        int ember = a.heat < 0.5F ? mix(EMBER_COLD, EMBER_DIM, a.heat * 2) : mix(EMBER_DIM, EMBER_HOT, a.heat * 2 - 1);
        box(x0 + 0.0025F, y0 + 0.0025F, CIG_END - ash, x1 - 0.0025F, y1 - 0.0025F, CIG_END + 0.004F - ash, ember);
        // sparks from the end while it is drawn on
        if (a.drag > 0.5F) {
            for (int k = 0; k < 3; k++) {
                double p = frac(a.t * 1.7 + k / 3.0);
                float s = 0.0035F * (float) (1 - p);
                glPushMatrix();
                glTranslatef(
                    CIG_X + 0.02F * (float) Math.sin(k * 2.4 + a.t),
                    CIG_Y + 0.05F * (float) p,
                    CIG_END - ash - 0.012F * (float) p);
                cube(s, s, s, SPARK);
                glPopMatrix();
            }
        }
        endGlow(lit);
        glPopMatrix();
        // the ash falling
        if (a.ash >= 0 && a.ash < 0.7) {
            glPushMatrix();
            glTranslatef(CIG_X, CIG_Y - 1.3F * (float) (a.ash * a.ash), CIG_Z + CIG_END - 0.03F * (float) a.ash);
            glRotatef((float) (a.ash * 500), 1, 0.3F, 0);
            cube(0.008F, 0.006F, 0.008F, ASH);
            glPopMatrix();
        }
    }

    /**
     * The thumb, along the side of the index finger at rest; to light up it reaches round the back of the hand to the
     * end of the cigarette, its tip flips open and a flame comes out of it.
     */
    private static void drawThumb(Act a) {
        float reach = a.reach;
        // at rest: up and out, a little to the palm side; reaching: toward the burning end
        float rx = 0.55F, ry = 1, rz = 0.5F;
        float lx = CIG_X - THUMB_X, ly = CIG_Y - THUMB_Y, lz = CIG_Z + CIG_END - THUMB_Z;
        float rl = (float) Math.sqrt(rx * rx + ry * ry + rz * rz), ll = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        float dx = rx / rl * (1 - reach) + lx / ll * reach;
        float dy = ry / rl * (1 - reach) + ly / ll * reach;
        float dz = rz / rl * (1 - reach) + lz / ll * reach;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;

        glPushMatrix();
        glTranslatef(THUMB_X, THUMB_Y, THUMB_Z);
        float axis = (float) Math.sqrt(dx * dx + dz * dz);
        if (axis > 1e-5F) {
            glRotatef((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dy)))), dz / axis, 0, -dx / axis);
        }
        bone(0.042F, 0.06F);
        glRotatef(18 * (1 - reach), 1, 0, 0);
        bone(0.04F, 0.045F);
        glRotatef(14 * (1 - reach), 1, 0, 0);
        bone(0.037F, 0.035F);
        // the tip opens on a hinge at its back
        glPushMatrix();
        glTranslatef(0, 0, -0.017F);
        glRotatef(-120 * Math.min(1, a.flame * 1.5F), 1, 0, 0);
        box(-0.015F, 0, 0, 0.015F, 0.012F, 0.034F, STEEL_DARK);
        glPopMatrix();
        if (a.flame > 0.02F) {
            float flicker = 0.85F + 0.15F * (float) Math.sin(a.t * 31) + 0.08F * (float) Math.sin(a.t * 47 + 1);
            float h = 0.15F * a.flame * flicker;
            float w = 0.014F * (0.6F + 0.4F * a.flame);
            float lean = 0.004F * (float) Math.sin(a.t * 23);
            boolean lit = glow();
            box(-w * 0.6F, 0, -w * 0.6F, w * 0.6F, h * 0.3F, w * 0.6F, FLAME_CORE);
            box(-w + lean, h * 0.12F, -w, w + lean, h * 0.75F, w, FLAME);
            box(-w * 0.55F + lean * 2, h * 0.7F, -w * 0.55F, w * 0.55F + lean * 2, h, w * 0.55F, FLAME_TIP);
            endGlow(lit);
        }
        glPopMatrix();
    }

    /** A thin smoke always rising from the end while it burns. */
    private static void drawSmoke(Act a) {
        float x = CIG_X, y = CIG_Y + 0.02F, z = CIG_Z + CIG_END - 0.01F;
        translucent(true);
        for (int k = 0; k < 4; k++) {
            double p = frac(a.t / 2.3 + k / 4.0);
            float alpha = 0.32F * Math.min(1, a.heat * 2) * (float) (1 - p) * (float) Math.min(1, p * 8);
            float s = 0.008F + 0.026F * (float) p;
            float sway = 0.03F * (float) Math.sin(k * 2.7 + p * 5 + a.t * 0.5);
            puff(x + sway, y + 0.24F * (float) p, z - 0.02F * (float) p, s, alpha, k);
        }
        translucent(false);
    }

    private static void puff(float x, float y, float z, float s, float alpha, int k) {
        if (alpha <= 0.01F) return;
        glPushMatrix();
        glTranslatef(x, y, z);
        glRotatef(k * 37, 0, 1, 0);
        glScalef(1, 1.3F, 1);
        Shapes.box(-s, -s, -s, s, s, s, SMOKE, alpha);
        glPopMatrix();
    }
}
