package gtnhtweaks.modules.extrautilities.client;

import static gtnhtweaks.common.model.Shapes.box;
import static gtnhtweaks.common.model.Shapes.clamp;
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
import gtnhtweaks.modules.extrautilities.ExtraUtilitiesModule;

/**
 * The steel right hand of a robot from the future, a cigarette held between the index and middle fingers, the filter
 * to the palm side and the burning end out of the back of the hand. Over a cycle of {@link #PERIOD} seconds it lights
 * the cigarette from a flame out of the tip of its thumb, takes a drag, knocks the ash off and lets the smoke out,
 * takes another drag and knocks the ash off again, and a last one that burns it down to the butt; flicks the butt away
 * at once, and a new cigarette is shot up out of the magazine on the back of the hand and caught between the fingers,
 * to light it again. A
 * little screen on the back of the wrist shows a pulse, how much of the cigarette is left and how many are in the
 * magazine.
 * <p>
 * In first person it is drawn in place of the arm of the player ({@link #renderAsArm}): for a drag the arm brings the
 * filter to the mouth and the smoke comes out before the eyes. Elsewhere ({@link #render}) it stands on its forearm.
 * <p>
 * The model is made with the wrist at the origin, the fingers up (+y), the palm toward +z and the thumb at +x, as a
 * right hand is seen palm on. In the rain the cigarette smoulders less, at night the light on the wrist burns brighter.
 */
public final class TerminatorHandModel implements ArmCompanionModel {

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
    private static final int CHROME = 0xE4E9EE;
    private static final int HOT_TIP = 0xFF5A1A;
    private static final int TOBACCO = 0x8A5A2B;
    private static final int CHAR = 0x6B4A32;
    private static final int SCREEN = 0x140606;
    private static final int SCREEN_DIM = 0x4A0E0A;
    private static final int SCREEN_AMBER = 0xFFA030;

    /** Seconds of one cycle: light, drag, smoke, ash, drag, smoke, going out. */
    private static final double PERIOD = 26;

    /** Turned from the viewer when it stands, so the cigarette is seen from the side. */
    private static final float THREE_QUARTERS = -70;
    /** The wrist of the standing hand, in the unit cube. */
    private static final float STAND_WRIST = -0.12F;

    /** The cigarette: between the index and middle fingers at x and y, along z from the burning end to the filter. */
    private static final float CIG_X = 0.047F, CIG_Y = 0.245F, CIG_Z = -0.025F, CIG_R = 0.0135F;
    private static final float CIG_END = -0.17F, CIG_FILTER = 0.055F, CIG_BACK = 0.11F;
    /** How far the end burns back by the end. */
    private static final float BURN = 0.15F;
    /**
     * The magazine on the back of the hand, over the bones of the index and middle fingers: half its width, from the
     * wrist end up to its mouth just short of the knuckles, its outer face and inner face in z, and the middle of the
     * channel the cigarettes come up in.
     */
    private static final float MAG_HALF = 0.022F, MAG_BOTTOM = 0.03F, MAG_TOP = 0.165F, MAG_OUT = -0.079F,
        MAG_IN = -0.041F, MAG_Z = -0.061F;
    /** How high the new cigarette is shot out of the magazine, its middle, before it falls between the fingers. */
    private static final float LAUNCH_TOP = 0.43F;
    /** The times of the reloading after RISE: shot up, fallen and turned into the hold, caught by the fingers. */
    private static final double SHOT = 0.35, CAUGHT = 0.8;
    /** Cigarettes in the magazine. */
    private static final int MAGAZINE = 20;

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
    /** While lighting up: the turn of the hand and the raise of the forearm that show the thumb and its flame. */
    private static final float LIGHT_ROLL = -45, LIGHT_LIFT = -15;
    private static final float REST_LIFT = -15, REST_ROLL = 150, MOUTH_X = 0.04F, MOUTH_Y = -0.09F, MOUTH_Z = -0.3F,
        WRIST_ROLL = 200, WRIST_UNBEND = 20;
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
        /** How much of the cigarette is burnt, 0 to 1; the burning end, in z. */
        float burn, end;
        /** How long the ash on the end is, in z. */
        float ashLength;
        /** Whether a cigarette is between the fingers. */
        boolean held;
        /** How long the ash knocked off was, and where the end it fell from was, in z of the cigarette. */
        float ashFell, ashEnd;
        /** Seconds since the butt was flicked away, negative for none. */
        double flick;
        /** How open the lid of the magazine is; how far the reloading has got, 0 to 1. */
        float flap, loaded;
        /** Where the middle of the cigarette is in y and z, and its tilt up out of the hold, in degrees. */
        float cigY = CIG_Y, cigZ = CIG_Z, tilt;
        /** While it comes up out of the magazine: what of it is still inside is not drawn. */
        boolean inMagazine;
        /** How far the index and middle fingers are spread to catch it, below 0 squeezing on it. */
        float spread;
        /** Reloading: from the flap opening to the new cigarette held. */
        boolean reloading;
        /** Seconds into the cycle. */
        double u;
        double t;
    }

    /** When the ash falls off in each knocking. */
    private static final double KNOCK_1 = 7.15, KNOCK_2 = 13.95;
    /** When the butt is flicked away, straight after the last drag, and when the new cigarette starts to come up. */
    private static final double FLICK = 20.7, RISE = 21.9;
    /** When the knocking of the ash starts, a quarter of a second before the ash falls off. */
    private static final double TAPS_1 = KNOCK_1 - 0.25, TAPS_2 = KNOCK_2 - 0.25;
    /** How long the ash and the butt are seen falling. */
    private static final double ASH_FALL = 1.0, BUTT_FLIGHT = 1.3;
    /** The bend of the hand at the wrist for a knock of 1. */
    private static final float KNOCK_ANGLE = 10;

    /**
     * The bend of the wrist that knocks the ash off and flicks the butt away, in {@link #KNOCK_ANGLE}s. For the ash:
     * the hand cocks up a little, then taps twice, each a sharp swing that bounces back; the ash falls off at the
     * height of the first. For the butt: the hand winds slowly back, snaps forward ever faster, lets go at the end
     * of the snap and swings on past and back.
     */
    private static float knock(double u) {
        for (double start : new double[] { TAPS_1, TAPS_2 }) {
            double s = u - start;
            if (s < 0 || s > 1) continue;
            float cock = s < 0.2 ? (float) easeOut(s / 0.2) : Math.max(0, 1 - (float) (s - 0.2) / 0.06F);
            return -0.45F * cock + tap(s - 0.2) + 0.7F * tap(s - 0.45);
        }
        double r = u - RISE;
        if (r > -0.1 && r < 1.6) return 0.35F * tap(r) + 0.45F * tap(r - CAUGHT);
        double s = u - (FLICK - 0.5);
        if (s < 0 || s > 1.2) return 0;
        if (s < 0.35) return 1.1F * smooth01((float) s / 0.35F);
        if (s < 0.5) {
            float p = (float) (s - 0.35) / 0.15F;
            return 1.1F - 2.9F * p * p;
        }
        double after = s - 0.5;
        return -1.8F * (float) (Math.exp(-6 * after) * Math.cos(14 * after));
    }

    /** One tap of the wrist, a swing that bounces back and dies away. */
    private static float tap(double s) {
        return s < 0 ? 0 : 1.3F * (float) (Math.exp(-8 * s) * Math.sin(30 * s));
    }

    private static Act act(double time, int seed, Mood mood) {
        Act a = new Act();
        a.t = time + rand(seed, 0) * 1000;
        double u = a.u = frac(a.t / PERIOD) * PERIOD;
        a.reach = phase(u, 0, 0.7, 2.3, 3);
        a.flame = phase(u, 0.6, 0.8, 2.1, 2.3);
        a.drag = Math.max(
            smooth(u, 3.5, 4.5, 5.6, 6.8),
            Math.max(smooth(u, 10.3, 11.3, 12.4, 13.6), smooth(u, 17.1, 18.1, 19.2, 20.4)));
        // the ash knocked off as soon as the hand is down from the first two drags; after the last the butt is
        // flicked away at once
        a.knock = knock(u);
        a.breath = u > 6.2 && u < 10 ? u - 6.2 : u > 13 && u < 16.8 ? u - 13 : u > 19.8 && u < 23.6 ? u - 19.8 : -1;
        a.ash = u > KNOCK_1 && u < KNOCK_1 + ASH_FALL ? u - KNOCK_1
            : u > KNOCK_2 && u < KNOCK_2 + ASH_FALL ? u - KNOCK_2 : -1;
        if (a.ash >= 0) {
            boolean first = u < KNOCK_2;
            double at = first ? KNOCK_1 : KNOCK_2, before = first ? 1.6 : KNOCK_1;
            a.ashFell = 0.003F + 0.75F * BURN * (burnt(at) - burnt(before));
            a.ashEnd = CIG_END + BURN * burnt(at);
        }

        // burning down mostly while drawn on, the butt flicked away, the new one coming out of the magazine
        a.burn = u < FLICK ? burnt(u) : 0;
        a.ashLength = u < 1.6 || u >= FLICK ? 0
            : 0.003F + 0.75F * BURN * (a.burn - burnt(u >= KNOCK_2 ? KNOCK_2 : u >= KNOCK_1 ? KNOCK_1 : 1.6));
        a.flick = u > FLICK && u < FLICK + BUTT_FLIGHT ? u - FLICK : -1;
        reload(a, u - RISE);
        a.held = u < FLICK || u >= RISE;
        a.end = CIG_Z + CIG_END + BURN * a.burn;

        // out at first, caught by the flame, hot while drawn on; the new one is not lit
        float lit = u < 1.3 ? 0 : u < 1.8 ? (float) (u - 1.3) / 0.5F : u < FLICK ? 1 : 0;
        float smoulder = 0.42F + 0.12F * (float) Math.sin(a.t * 2.3) + 0.08F * (float) Math.sin(a.t * 5.7);
        float heat = smoulder * lit * (1 - mood.rain * 0.6F);
        heat = Math.max(heat, a.flame * (float) Math.max(0, Math.min(1, (u - 0.9) / 0.7)) * 0.85F);
        heat = Math.max(heat, a.drag * lit * (0.85F + 0.15F * (float) Math.sin(a.t * 17)));
        // the ember bared by the ash knocked off flares up for a moment
        if (a.ash >= 0) heat = Math.max(heat, lit * 0.95F * (float) Math.exp(-a.ash / 0.3));
        a.heat = Math.min(1, heat);
        return a;
    }

    /**
     * How much of the cigarette has burnt by u: a little while it smoulders, most of it in the three drags, each one
     * eating its way down while drawn on, to the butt at the end of the last.
     */
    private static float burnt(double u) {
        float smouldered = 0.16F * clamp((float) (u - 1.3) / 18.5F);
        float drawn = smooth01((float) (u - 4.1) / 1.7F) + smooth01((float) (u - 10.9) / 1.7F)
            + smooth01((float) (u - 17.7) / 1.7F);
        return smouldered + 0.28F * drawn;
    }

    /**
     * The reloading, s seconds after the new cigarette starts to come: the lid of the magazine on the back of the hand
     * flips open, the cigarette is shot up out of it filter first, the index and middle fingers spread; it falls
     * turning over into the hold and the fingers snap shut on it, squeezing past and back; the lid shuts.
     */
    private static void reload(Act a, double s) {
        a.flap = phase(s, -0.35, -0.1, 0.55, 0.8);
        a.reloading = s > -0.4 && s < 1.4;
        a.loaded = s < 0 ? 0 : Math.min(1, (float) (s / CAUGHT));
        if (s >= 0 && s < SHOT) {
            float p = (float) easeOut(s / SHOT);
            a.cigY = lerp(MAG_TOP - CIG_BACK, LAUNCH_TOP, p);
            a.cigZ = MAG_Z;
            a.tilt = -90;
            a.inMagazine = true;
        } else if (s >= SHOT && s < CAUGHT) {
            float p = (float) ((s - SHOT) / (CAUGHT - SHOT)), q = smooth01(p);
            // falling ever faster, turning over as it falls
            a.cigY = lerp(LAUNCH_TOP, CIG_Y, p * p);
            a.cigZ = lerp(MAG_Z, CIG_Z, q);
            a.tilt = -90 * (1 - q);
        }
        if (s > 0.1 && s < CAUGHT) a.spread = smooth01((float) (s - 0.1) / 0.3F);
        else if (s >= CAUGHT && s < CAUGHT + 0.8) {
            double after = s - CAUGHT;
            a.spread = (float) (Math.exp(-7 * after) * Math.cos(18 * after));
        }
    }

    private static float lerp(float from, float to, float f) {
        return from + (to - from) * f;
    }

    /** 0 before start, eased up to 1 by up, 1 until down, eased back to 0 by end. */
    private static float phase(double u, double start, double up, double down, double end) {
        if (u <= start || u >= end) return 0;
        if (u < up) return (float) easeOut((u - start) / (up - start));
        if (u <= down) return 1;
        return (float) (1 - easeOut((u - down) / (end - down)));
    }

    /**
     * As phase, but eased in and out both ways: the arm starts and ends each move at rest, not at full speed, which
     * looked like a jump.
     */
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
        drawHand(a, mood, -0.5F / 0.95F - STAND_WRIST, -18 * a.drag, 0);
        glPopMatrix();
    }

    /**
     * In first person, in place of the arm of the player: drawn in the space of the right arm of the player model after
     * its postRender, where +y goes from the shoulder down to the fist, at the size of that arm.
     */
    public void renderAsArm(double time, int seed, Mood mood) {
        Act a = act(time, seed, mood);
        glPushMatrix();
        // the upper arm stays where it is; for a drag the arm bends at the elbow
        glPushMatrix();
        glTranslatef(ARM_X, ARM_ELBOW, 0);
        glScalef(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        glRotatef(ARM_TURN, 0, 1, 0);
        drawUpperArm(-(ARM_ELBOW - ARM_SHOULDER) / ARM_SCALE);
        glPopMatrix();
        // at rest the forearm is raised a little at the elbow and rises and falls with the breath
        float lift = (REST_LIFT + LIGHT_LIFT * a.reach + 2.5F * (float) Math.sin(a.t * 1.3)) * (1 - a.drag);
        glTranslatef(ARM_X, ARM_ELBOW, 0);
        glRotatef(lift, 1, 0, 0);
        glTranslatef(-ARM_X, -ARM_ELBOW, 0);
        if (a.drag > 0) bendToMouth(a.drag);
        glTranslatef(ARM_X, ARM_WRIST, 0);
        glScalef(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        glRotatef(ARM_TURN, 0, 1, 0);
        drawHand(
            a,
            mood,
            -(ARM_WRIST - ARM_ELBOW) / ARM_SCALE,
            ARM_BEND + WRIST_UNBEND * a.drag,
            REST_ROLL + (WRIST_ROLL - REST_ROLL) * a.drag + LIGHT_ROLL * a.reach);
        glPopMatrix();
        if (a.breath >= 0 && ExtraUtilitiesModule.breathSmoke) breathOut(a);
    }

    /** Bends the arm at the elbow, so the fist comes up to the mouth. */
    private static void bendToMouth(float drag) {
        EyeSpace eye = EyeSpace.current();
        float ex = ARM_X, ey = ARM_ELBOW;
        float[] mouth = eye.point(MOUTH_X, MOUTH_Y, MOUTH_Z);
        float ay = ARM_WRIST + 0.15F - ey;
        float bx = mouth[0] - ex, by = mouth[1] - ey, bz = mouth[2];
        // the axis turning +y onto b, and the angle between them
        float cx = ay * bz, cz = -ay * bx;
        float cross = (float) Math.sqrt(cx * cx + cz * cz);
        glTranslatef(ex, ey, 0);
        if (cross > 1e-6F) {
            float angle = (float) Math.toDegrees(Math.atan2(cross, ay * by));
            glRotatef(angle * drag, cx / cross, 0, cz / cross);
        }
        glTranslatef(-ex, -ey, 0);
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
        drawForearm(a, mood, elbow);
        glPushMatrix();
        glRotatef(roll, 0, 1, 0);
        glRotatef(bend, 1, 0, 0);
        drawFalling(a);
        // the ash knocked off with taps of the wrist, the butt flicked away with a snap of it
        glRotatef(KNOCK_ANGLE * a.knock, 1, 0, 0);
        glRotatef(2 * (float) Math.sin(a.t * 0.8), 0, 0, 1);
        drawPalm();
        drawFingers(a.spread);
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
     * The forearm: two bones from the elbow to the wrist, a piston between them on the back with a glowing line of
     * power along it, cables on the palm side, the housing of the wrist with its red light on the palm side and its
     * screen on the back.
     */
    private static void drawForearm(Act a, Mood mood, float elbow) {
        double t = a.t;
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
        // the line of power along the housing of the piston, pulsing up to the hand
        boolean glowing = glow();
        int segments = 6;
        float from = elbow + 0.03F, to = -0.11F;
        for (int k = 0; k < segments; k++) {
            float y0 = from + (to - from) * k / segments, y1 = from + (to - from) * (k + 0.7F) / segments;
            float wave = 0.5F + 0.5F * (float) Math.sin(t * 4 - k * 0.9);
            box(-0.005F, y0, -0.0612F, 0.005F, y1, -0.0602F, mix(RED_DIM, RED_LIGHT, 0.3F + 0.7F * wave * wave));
        }
        endGlow(glowing);
        // the cables on the palm side
        for (int k = -1; k <= 1; k++)
            box(k * 0.022F - 0.007F, elbow, 0.024F, k * 0.022F + 0.007F, -0.07F, 0.038F, CABLE);
        // the wrist
        box(-0.085F, -0.075F, -0.045F, 0.085F, -0.005F, 0.045F, STEEL_DARK);
        box(-0.07F, -0.06F, -0.05F, 0.07F, -0.02F, 0.05F, JOINT);
        drawScreen(a);
        boolean on = frac(t / 2.7) > 0.08;
        boolean lit = glow();
        face(-0.014F, -0.05F, 0.014F, -0.03F, 0.0505F, on ? mix(RED_LIGHT, 0xFF6050, mood.night * 0.6F) : RED_DIM);
        endGlow(lit);
    }

    /** The screen: a bezel on the back of the wrist, its pixels in rows and columns from the bottom left as seen. */
    private static final int SCREEN_W = 24, SCREEN_H = 7;
    private static final float PIXEL = 0.0049F, SCREEN_X = 0.0588F, SCREEN_Y = -0.0572F, SCREEN_Z = -0.0556F;

    /**
     * The screen on the back of the wrist, in red like the sight of the robot: a pulse running across, faster for a
     * drag and as a line of flame while lighting up; a bar of how much of the cigarette is left; under the pulse a dot
     * for every cigarette left in the magazine. While it reloads, an amber bar runs across in place of the pulse and
     * the bar of the cigarette fills up as the new one comes.
     */
    private static void drawScreen(Act a) {
        box(-0.064F, -0.062F, -0.055F, 0.064F, -0.018F, -0.05F, CABLE);
        box(-0.0605F, -0.0592F, -0.0552F, 0.0605F, -0.0208F, -0.055F, SCREEN);
        boolean lit = glow();
        // the pulse: a beat every so often, sooner while drawing on the cigarette
        double rate = 1.1 + 1.4 * a.drag;
        for (int c = 0; c < 16 && a.reloading; c++) {
            // the reloading: a bar running across, the dot at its head bright
            int head = (int) (frac(a.t * 1.6) * 20) - 2;
            boolean on = c <= head && c > head - 6;
            pixel(c, 3, on ? (c == head ? 0xFFFFFF : SCREEN_AMBER) : SCREEN_DIM);
            pixel(c, 4, on ? SCREEN_AMBER : SCREEN_DIM);
            if (c % 4 == 0) pixel(c, 6, frac(a.t * 3) < 0.5 ? SCREEN_AMBER : SCREEN_DIM);
        }
        for (int c = 0; c < 16 && !a.reloading; c++) {
            double back = (15 - c) * 0.045;
            double beat = frac((a.t - back) * rate);
            int row = beat < 0.06 ? 6 : beat < 0.1 ? 1 : beat < 0.14 ? 4 : 3;
            int color = a.flame > 0.1F ? (c % 2 == 0 ? SCREEN_AMBER : FLAME) : RED_LIGHT;
            if (a.flame > 0.1F) row = 3 + (int) Math.round(2 * Math.sin(a.t * 9 + c * 0.8));
            pixel(c, Math.max(2, Math.min(6, row)), c == 15 ? 0xFFFFFF : color);
            // a faint trail under the line
            pixel(c, 2, SCREEN_DIM);
        }
        // the dots of the cigarettes left
        int left = left(a);
        for (int k = 0; k < 16; k++) {
            boolean on = k < Math.round(left * 16F / MAGAZINE);
            pixel(k, 0, on ? RED_LIGHT : SCREEN_DIM);
        }
        // the bar of what is left of the cigarette, blinking when it is nearly gone or there is none
        float rest = a.reloading ? a.loaded : a.held ? 1 - a.burn : 0;
        boolean blink = !a.reloading && rest < 0.2F && frac(a.t * 2) < 0.5;
        int filled = Math.round(rest * SCREEN_H);
        for (int r = 0; r < SCREEN_H; r++) {
            int color = r < filled && !blink ? (rest < 0.3F ? SCREEN_AMBER : RED_LIGHT) : SCREEN_DIM;
            for (int c = 18; c < 23; c++) pixel(c, r, color);
        }
        endGlow(lit);
    }

    /** A pixel of the screen. Seen from the back of the hand, so the columns go toward -x. */
    private static void pixel(int column, int row, int rgb) {
        float x1 = SCREEN_X - column * PIXEL, y0 = SCREEN_Y + row * PIXEL;
        box(x1 - PIXEL * 0.82F, y0, SCREEN_Z - 0.0006F, x1, y0 + PIXEL * 0.82F, SCREEN_Z, rgb);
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
    private static void drawFingers(float spread) {
        finger(0.07F, 0.2F, -7 - 11 * spread, 0.038F, 0.085F, 12 - 6 * spread, 0.055F, 16, 0.04F, 10);
        finger(0.023F, 0.205F, 4 + 9 * spread, 0.038F, 0.095F, 12 - 6 * spread, 0.06F, 16, 0.042F, 10);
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

    /**
     * The cigarette, across the hand: the filter out of the palm side, the burning end out of the back, shorter as it
     * burns. Then the butt flicked away, and the new one shot up out of the magazine on the back of the hand.
     */
    private static void drawCigarette(Act a) {
        if (a.held) {
            float ash = a.ashLength;
            glPushMatrix();
            // in the hold, or coming out of the magazine: shot up standing, turning over into the hold
            glTranslatef(CIG_X, a.cigY, a.cigZ);
            if (a.tilt != 0) glRotatef(a.tilt, 1, 0, 0);
            glTranslatef(-CIG_X, -CIG_Y, 0);
            float end = CIG_END + BURN * a.burn;
            // standing, the cigarette goes up along its z; what is below the mouth of the magazine is still inside
            cut = a.inMagazine ? MAG_TOP - a.cigY : -1;
            stick(end, ash, a.heat, a.drag);
            cut = -1;
            // sparks crackling off the end while it is drawn on
            if (a.drag > 0.3F) {
                boolean glowing = glow();
                for (int k = 0; k < 6; k++) {
                    double p = frac(a.t * 2.3 + k / 6.0);
                    float s = 0.004F * (float) (1 - p) * a.drag;
                    float angle = (float) (k * 2.4 + Math.floor(a.t * 2.3 + k / 6.0) * 1.7);
                    glPushMatrix();
                    glTranslatef(
                        CIG_X + 0.035F * (float) (p * Math.cos(angle)),
                        CIG_Y + 0.035F * (float) (p * Math.sin(angle)) + 0.03F * (float) (p * p),
                        end + 0.004F - 0.02F * (float) p);
                    cube(s, s, s, k % 2 == 0 ? SPARK : EMBER_HOT);
                    glPopMatrix();
                }
                endGlow(glowing);
            }
            glPopMatrix();
        }
        drawMagazine(a);
    }

    /**
     * A cigarette from its end at z to the filter, along z, at the place of the cigarette across x and y: the paper,
     * the burning ring at the end under its ash, and the ash on the tip. While drawn on the ring flares up, wider and
     * brighter, and the paper behind it chars and glows as the burning eats into it.
     */
    /** Below this z of the cigarette nothing of it is drawn, for the part still in the magazine; -1 for none. */
    private static float cut = -1;

    /** A box of the cigarette, cut where it is still in the magazine. */
    private static void part(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        if (cut != -1) {
            if (z1 <= cut) return;
            z0 = Math.max(z0, cut);
        }
        box(x0, y0, z0, x1, y1, z1, rgb);
    }

    private static void stick(float end, float ash, float heat, float drag) {
        float x0 = CIG_X - CIG_R, x1 = CIG_X + CIG_R, y0 = CIG_Y - CIG_R, y1 = CIG_Y + CIG_R;
        float ring = 0.008F + 0.008F * drag, char_ = 0.004F + 0.012F * drag;
        part(x0, y0, CIG_FILTER, x1, y1, CIG_BACK, FILTER);
        part(x0 + 0.004F, y0 + 0.006F, CIG_BACK - 0.002F, x1 - 0.004F, y1 - 0.006F, CIG_BACK + 0.0015F, FILTER_DOTS);
        part(x0 - 0.0015F, y0 - 0.0015F, CIG_FILTER - 0.004F, x1 + 0.0015F, y1 + 0.0015F, CIG_FILTER, 0xE8C9A0);
        part(x0, y0, end + ring + char_, x1, y1, CIG_FILTER - 0.004F, PAPER);
        boolean lit = glow();
        if (heat > 0.01F || ash > 0) {
            // the charring paper, browning to the ember
            part(x0, y0, end + ring, x1, y1, end + ring + char_, mix(CHAR, EMBER_DIM, drag * heat));
            int ember = heat < 0.5F ? mix(EMBER_COLD, EMBER_DIM, heat * 2) : mix(EMBER_DIM, EMBER_HOT, heat * 2 - 1);
            float swell = 0.0012F * drag;
            part(x0 - swell, y0 - swell, end, x1 + swell, y1 + swell, end + ring, ember);
        } else {
            // the tobacco of an end not burnt yet
            part(x0 + 0.001F, y0 + 0.001F, end, x1 - 0.001F, y1 - 0.001F, end + ring + char_, TOBACCO);
        }
        endGlow(lit);
        if (ash > 0) {
            part(x0 + 0.0008F, y0 + 0.0008F, end - ash, x1 - 0.0008F, y1 - 0.0008F, end, ASH);
            part(x0 + 0.002F, y0 + 0.002F, end - ash - 0.002F, x1 - 0.002F, y1 - 0.002F, end - ash, ASH_DARK);
        }
    }

    /**
     * What falls off the hand: the ash knocked off and the butt flicked away. Drawn in the space of the hand before
     * the knock, from where they left the cigarette, and falling down the screen as seen, not down the hand, so they
     * do not swing with the wrist once they are off.
     */
    private static void drawFalling(Act a) {
        if (a.ash < 0 && a.flick < 0) return;
        EyeSpace eye = EyeSpace.current();
        float[] up = norm(eye.direction(0, 1, 0)), away = norm(eye.direction(0, 0, -1)),
            side = norm(eye.direction(eye.mirrored() ? -1 : 1, 0, 0));
        if (a.ash >= 0) drawAsh(a, up, away, side);
        if (a.flick >= 0) drawButt(a, up, away, side);
    }

    /** A point of the cigarette as the wrist had it bent at u: x, y and z of the hand, z along the cigarette. */
    private static float[] bentAt(double u, float x, float y, float z) {
        double r = Math.toRadians(KNOCK_ANGLE * knock(u));
        float c = (float) Math.cos(r), sn = (float) Math.sin(r);
        return new float[] { x, y * c - z * sn, y * sn + z * c };
    }

    /** Where something is t seconds after leaving from with the speed v (up, away, to the side) and the fall g. */
    private static void moveTo(float[] from, float[] up, float[] away, float[] side, float t, float vUp, float vAway,
        float vSide, float g) {
        float h = vUp * t - 0.5F * g * t * t, o = vAway * t, d = vSide * t;
        glTranslatef(
            from[0] + up[0] * h + away[0] * o + side[0] * d,
            from[1] + up[1] * h + away[1] * o + side[1] * d,
            from[2] + up[2] * h + away[2] * o + side[2] * d);
    }

    /**
     * The ash knocked off: the long bit of it tumbling down and breaking in two, flakes fluttering down slower, a
     * puff of ash dust and a few sparks off the bared ember.
     */
    private static void drawAsh(Act a, float[] up, float[] away, float[] side) {
        float t = (float) a.ash, length = a.ashFell;
        double at = a.u < KNOCK_2 ? KNOCK_1 : KNOCK_2;
        float[] mid = bentAt(at, CIG_X, CIG_Y, CIG_Z + a.ashEnd - length / 2);
        float[] tip = bentAt(at, CIG_X, CIG_Y, CIG_Z + a.ashEnd);
        // the long bit, in two halves that come apart a little after it has left
        for (int half = -1; half <= 1; half += 2) {
            float apart = t < 0.25F ? 0 : (t - 0.25F) * 0.12F * half;
            float size = Math.min(1, (float) (ASH_FALL - t) / 0.25F);
            glPushMatrix();
            moveTo(mid, up, away, side, t, -0.25F, 0.05F + apart, 0.04F * half + apart, 1.5F);
            glRotatef((float) (KNOCK_ANGLE * knock(at)), 1, 0, 0);
            glRotatef(t * (260 + 140 * half), 1, 0.25F * half, 0.4F);
            glTranslatef(0, 0, half * length / 4);
            glScalef(size, size, size);
            cube(CIG_R - 0.001F, CIG_R - 0.001F, length / 4, half < 0 ? ASH : mix(ASH, ASH_DARK, 0.4F));
            glPopMatrix();
        }
        // flakes, slow and fluttering
        for (int k = 0; k < 6; k++) {
            float r1 = (float) rand(k, 1), r2 = (float) rand(k, 2), r3 = (float) rand(k, 3);
            float tk = t - 0.03F * k;
            if (tk < 0) continue;
            float s = (0.0025F + 0.002F * r1) * Math.min(1, (float) (ASH_FALL - t) / 0.3F);
            glPushMatrix();
            float[] from = bentAt(
                at,
                CIG_X + (r2 - 0.5F) * CIG_R,
                CIG_Y + (r3 - 0.5F) * CIG_R,
                CIG_Z + a.ashEnd - length * r1);
            moveTo(
                from,
                up,
                away,
                side,
                tk,
                -0.08F,
                0.03F * (r3 - 0.5F),
                0.1F * (r2 - 0.5F) + 0.025F * (float) Math.sin(tk * 9 + k),
                0.45F + 0.25F * r3);
            glRotatef(tk * (400 + 300 * r1), r2, 1, r3);
            cube(s, s * 0.5F, s, k % 3 == 0 ? ASH_DARK : ASH);
            glPopMatrix();
        }
        // sparks off the ember, bared as the ash comes off
        if (t < 0.3F) {
            boolean lit = glow();
            for (int k = 0; k < 4; k++) {
                float angle = k * 1.57F + 0.6F;
                float s = 0.0022F * (1 - t / 0.3F);
                glPushMatrix();
                moveTo(
                    tip,
                    up,
                    away,
                    side,
                    t,
                    0.25F * (float) Math.sin(angle),
                    0.08F,
                    0.25F * (float) Math.cos(angle),
                    2);
                cube(s, s, s, k % 2 == 0 ? SPARK : EMBER_HOT);
                glPopMatrix();
            }
            endGlow(lit);
        }
        // a little puff of ash dust, spreading and thinning out
        translucent(true);
        for (int k = 0; k < 3; k++) {
            float p = t / (float) ASH_FALL;
            float s = 0.006F + 0.03F * p * (1 + 0.3F * k);
            float alpha = 0.28F * (1 - p) * Math.min(1, t * 12);
            glPushMatrix();
            moveTo(mid, up, away, side, t, 0.04F - 0.03F * k, 0.02F * (k - 1), 0.03F * (k - 1), 0.05F);
            glRotatef(k * 37 + t * 40, 0.3F, 1, 0.2F);
            Shapes.box(-s, -s, -s, s, s, s, ASH, alpha);
            glPopMatrix();
        }
        translucent(false);
    }

    /**
     * The butt flicked off the fingers at the end of the snap of the wrist: flying off to the side and away from the
     * eye in an arc,
     * spinning end over end and slowing in its spin, its end glowing in the rush of air and leaving a trail of
     * sparks, a burst of them where it left the fingers.
     */
    private static void drawButt(Act a, float[] up, float[] away, float[] side) {
        float t = (float) a.flick;
        float end = CIG_END + BURN, middle = (end + CIG_BACK) / 2;
        float[] from = bentAt(FLICK, CIG_X, CIG_Y, CIG_Z + middle);
        float[] tip = bentAt(FLICK, CIG_X, CIG_Y, CIG_Z + end);
        float start = KNOCK_ANGLE * knock(FLICK);
        float size = Math.min(1, (float) (BUTT_FLIGHT - t) / 0.3F);
        final float vUp = 0.95F, vAway = 0.45F, vSide = 0.75F, g = 2.8F;
        glPushMatrix();
        moveTo(from, up, away, side, t, vUp, vAway, vSide, g);
        glRotatef(start - 760 * (t - 0.35F * t * t), 1, 0, 0);
        glRotatef(25 * (float) Math.sin(t * 7), 0, 1, 0);
        glScalef(size, size, size);
        glTranslatef(-CIG_X, -CIG_Y, -middle);
        float heat = 0.75F + 0.25F * (float) Math.sin(a.t * 23) * (float) Math.sin(a.t * 7);
        stick(end, 0.002F, heat, 0.4F);
        glPopMatrix();
        boolean lit = glow();
        // the trail: sparks shed along the path a little after the butt went by
        for (int k = 1; k <= 8; k++) {
            float tk = t - 0.035F * k;
            if (tk < 0) break;
            float s = 0.0028F * (1 - k / 9F) * size;
            glPushMatrix();
            moveTo(from, up, away, side, tk, vUp, vAway, vSide, g);
            // where the end of the spinning butt was then, roughly: off the middle along the spin
            float spin = (float) Math.toRadians(start - 760 * (tk - 0.35F * tk * tk));
            float r = middle - end;
            glTranslatef(0, r * (float) Math.sin(spin), -r * (float) Math.cos(spin));
            cube(s, s, s, k % 2 == 0 ? EMBER_HOT : SPARK);
            glPopMatrix();
        }
        // the burst where it left the fingers
        if (t < 0.25F) {
            for (int k = 0; k < 5; k++) {
                float angle = k * 1.26F;
                float s = 0.0025F * (1 - t / 0.25F);
                glPushMatrix();
                moveTo(
                    tip,
                    up,
                    away,
                    side,
                    t,
                    0.3F * (float) Math.sin(angle),
                    0.2F,
                    0.3F * (float) Math.cos(angle),
                    2.5F);
                cube(s, s, s, k % 2 == 0 ? SPARK : EMBER_HOT);
                glPopMatrix();
            }
        }
        endGlow(lit);
    }

    /**
     * The magazine on the back of the hand: a casing over the bones of the index and middle fingers, a window down
     * its face showing how full it is, ribs across it, a red light by its mouth blinking while it reloads, and a lid
     * on its mouth hinged at the outer edge, flipping open toward the eye.
     */
    private static void drawMagazine(Act a) {
        float x0 = CIG_X - MAG_HALF, x1 = CIG_X + MAG_HALF;
        box(x0, MAG_BOTTOM, MAG_OUT + 0.002F, x1, MAG_TOP, MAG_IN, STEEL_DARK);
        // a bevel down the sides and the foot on the hand
        box(x0 + 0.003F, MAG_BOTTOM - 0.008F, MAG_OUT + 0.012F, x1 - 0.003F, MAG_BOTTOM + 0.002F, MAG_IN, JOINT);
        box(x0 + 0.003F, MAG_BOTTOM + 0.004F, MAG_OUT, x1 - 0.003F, MAG_TOP - 0.004F, MAG_OUT + 0.004F, STEEL);
        // ribs across the face
        for (int k = 0; k < 3; k++) {
            float y = MAG_BOTTOM + 0.015F + k * 0.012F;
            box(x0 + 0.001F, y, MAG_OUT - 0.002F, x1 - 0.001F, y + 0.005F, MAG_OUT + 0.006F, STEEL_LIGHT);
        }
        // the window, the cigarettes in it up to how many are left
        float w0 = MAG_BOTTOM + 0.055F, w1 = MAG_TOP - 0.014F;
        float level = w0 + (w1 - w0) * left(a) / MAGAZINE;
        box(CIG_X - 0.007F, w0, MAG_OUT - 0.0015F, CIG_X + 0.007F, w1, MAG_OUT + 0.006F, SCREEN);
        if (level > w0 + 0.001F) {
            box(CIG_X - 0.005F, w0, MAG_OUT - 0.002F, CIG_X + 0.005F, level, MAG_OUT + 0.006F, PAPER);
            box(CIG_X - 0.005F, level - 0.008F, MAG_OUT - 0.0025F, CIG_X + 0.005F, level, MAG_OUT + 0.006F, FILTER);
        }
        // the mouth, dark inside while the lid is open
        if (a.flap > 0) box(
            CIG_X - 0.015F,
            MAG_TOP - 0.003F,
            MAG_Z - 0.015F,
            CIG_X + 0.015F,
            MAG_TOP + 0.0005F,
            MAG_Z + 0.015F,
            CABLE);
        glPushMatrix();
        glTranslatef(0, MAG_TOP, MAG_OUT);
        glRotatef(115 * a.flap, 1, 0, 0);
        glTranslatef(0, -MAG_TOP, -MAG_OUT);
        box(x0, MAG_TOP, MAG_OUT, x1, MAG_TOP + 0.006F, MAG_IN, STEEL);
        box(
            x0 + 0.005F,
            MAG_TOP + 0.004F,
            MAG_OUT + 0.005F,
            x1 - 0.005F,
            MAG_TOP + 0.0075F,
            MAG_IN - 0.005F,
            STEEL_LIGHT);
        glPopMatrix();
        boolean lit = glow();
        box(
            x1 - 0.008F,
            MAG_TOP - 0.012F,
            MAG_OUT - 0.0025F,
            x1 - 0.003F,
            MAG_TOP - 0.007F,
            MAG_OUT + 0.003F,
            a.reloading ? (frac(a.t * 4) < 0.5 ? RED_LIGHT : SCREEN_AMBER) : RED_DIM);
        endGlow(lit);
    }

    /** How many cigarettes are left in the magazine, one taken every cycle, as it comes up. */
    private static int left(Act a) {
        long cycle = (long) Math.floor(a.t / PERIOD);
        int taken = (int) Math.floorMod(cycle, (long) MAGAZINE);
        return MAGAZINE - taken - (a.u >= RISE ? 1 : 0);
    }

    /** The bones of the thumb, from its base. */
    private static final float THUMB_1 = 0.06F, THUMB_2 = 0.045F, THUMB_3 = 0.035F;
    /**
     * Directions of the bones of the thumb at rest, along the side of the index finger; and of its first one swung out.
     */
    private static final float[] THUMB_REST_1 = norm(0.55F, 1, 0.5F), THUMB_REST_2 = norm(0.45F, 1, 0.8F),
        THUMB_REST_3 = norm(0.35F, 1, 1.05F), THUMB_OUT = norm(0.8F, 0.45F, -0.45F);
    /** How far the last bone of the thumb slides out of the middle one at most, and the gap the flame bridges. */
    private static final float THUMB_SLIDE = 0.12F, FLAME_GAP = 0.065F;

    /**
     * The thumb, along the side of the index finger at rest. To light up it swings out to the side, round the back of
     * the hand without going through it, and its last bone slides out on a chromed rod toward the end of the
     * cigarette; its tip flips open with a few sparks and a flame comes out of it to the end. The tip stays hot a while
     * after.
     */
    private static void drawThumb(Act a) {
        float reach = a.reach;
        // first out to the side, then round to the back, then sliding out
        float out = smooth01(reach * 1.8F), round = smooth01((reach - 0.25F) / 0.75F),
            slide = smooth01((reach - 0.55F) / 0.45F);
        float ex = CIG_X, ey = CIG_Y, ez = a.end;

        float[] d1 = norm(lerp(THUMB_REST_1, THUMB_OUT, out));
        float x1 = THUMB_X + d1[0] * THUMB_1, y1 = THUMB_Y + d1[1] * THUMB_1, z1 = THUMB_Z + d1[2] * THUMB_1;
        float[] toEnd = norm(ex - x1, ey - y1, ez - z1);
        float[] d2 = norm(lerp(THUMB_REST_2, toEnd, round)), d3 = norm(lerp(THUMB_REST_3, toEnd, round));
        float x2 = x1 + d2[0] * THUMB_2, y2 = y1 + d2[1] * THUMB_2, z2 = z1 + d2[2] * THUMB_2;
        float far = length(ex - x2, ey - y2, ez - z2);
        float rod = slide * Math.max(0, Math.min(THUMB_SLIDE, far - THUMB_3 - FLAME_GAP));
        float x3 = x2 + d3[0] * rod, y3 = y2 + d3[1] * rod, z3 = z2 + d3[2] * rod;
        float tx = x3 + d3[0] * THUMB_3, ty = y3 + d3[1] * THUMB_3, tz = z3 + d3[2] * THUMB_3;

        glPushMatrix();
        glTranslatef(THUMB_X, THUMB_Y, THUMB_Z);
        aim(d1);
        bone(0.042F, THUMB_1);
        glPopMatrix();

        glPushMatrix();
        glTranslatef(x1, y1, z1);
        aim(d2);
        bone(0.04F, THUMB_2);
        glPopMatrix();

        glPushMatrix();
        glTranslatef(x2, y2, z2);
        aim(d3);
        if (rod > 0.001F) {
            box(-0.009F, -0.012F, -0.009F, 0.009F, rod, 0.009F, CHROME);
            box(-0.012F, rod - 0.006F, -0.012F, 0.012F, rod + 0.002F, 0.012F, JOINT);
        }
        glTranslatef(0, rod, 0);
        bone(0.037F, THUMB_3);
        // the tip opens on a hinge at its back, hot inside while the flame burns and a while after
        float open = Math.min(1, a.flame * 1.5F);
        float hot = (float) Math.max(a.flame, a.u > 2.1 && a.u < 5 ? 1 - (a.u - 2.1) / 2.9 : 0)
            * Math.min(1, reach * 3);
        if (hot > 0.02F) {
            boolean lit = glow();
            box(-0.011F, -0.001F, -0.011F, 0.011F, 0.0015F, 0.011F, mix(JOINT, HOT_TIP, hot));
            endGlow(lit);
        }
        glPushMatrix();
        glTranslatef(0, 0, -0.017F);
        glRotatef(-120 * open, 1, 0, 0);
        box(-0.015F, 0, 0, 0.015F, 0.012F, 0.034F, STEEL_DARK);
        glPopMatrix();
        glPopMatrix();

        // sparks when the tip strikes
        if (a.u > 0.62 && a.u < 1.0) {
            double p = (a.u - 0.62) / 0.38;
            boolean lit = glow();
            for (int k = 0; k < 5; k++) {
                float sx = (float) (rand(k, 1) - 0.5) * 0.12F, sy = 0.02F + (float) rand(k, 2) * 0.05F,
                    sz = (float) (rand(k, 3) - 0.5) * 0.12F;
                float size = 0.004F * (float) (1 - p);
                glPushMatrix();
                glTranslatef(tx + sx * (float) p, ty + sy * (float) p - 0.08F * (float) (p * p), tz + sz * (float) p);
                cube(size, size, size, SPARK);
                glPopMatrix();
            }
            endGlow(lit);
        }

        // the flame from the tip to the end
        if (a.flame > 0.02F) {
            float[] f = norm(ex - tx, ey - ty, ez - tz);
            float toward = length(ex - tx, ey - ty, ez - tz);
            float flicker = 0.85F + 0.15F * (float) Math.sin(a.t * 31) + 0.08F * (float) Math.sin(a.t * 47 + 1);
            // licking round the end
            float h = (toward + 0.03F) * a.flame * flicker;
            float w = 0.019F * (0.6F + 0.4F * a.flame);
            float lean = 0.004F * (float) Math.sin(a.t * 23);
            glPushMatrix();
            glTranslatef(tx, ty, tz);
            aim(f);
            boolean lit = glow();
            box(-w * 0.6F, 0, -w * 0.6F, w * 0.6F, h * 0.3F, w * 0.6F, FLAME_CORE);
            box(-w + lean, h * 0.12F, -w, w + lean, h * 0.75F, w, FLAME);
            box(-w * 0.55F + lean * 2, h * 0.7F, -w * 0.55F, w * 0.55F + lean * 2, h, w * 0.55F, FLAME_TIP);
            endGlow(lit);
            glPopMatrix();
        }
    }

    /** Turns +y onto the direction d, of length 1. */
    private static void aim(float[] d) {
        float axis = (float) Math.sqrt(d[0] * d[0] + d[2] * d[2]);
        if (axis > 1e-5F) {
            glRotatef((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, d[1])))), d[2] / axis, 0, -d[0] / axis);
        } else if (d[1] < 0) glRotatef(180, 1, 0, 0);
    }

    private static float smooth01(float f) {
        f = clamp(f);
        return f * f * (3 - 2 * f);
    }

    private static float[] lerp(float[] a, float[] b, float f) {
        return new float[] { a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f };
    }

    private static float length(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private static float[] norm(float x, float y, float z) {
        float l = length(x, y, z);
        return l < 1e-6F ? new float[] { 0, 1, 0 } : new float[] { x / l, y / l, z / l };
    }

    private static float[] norm(float[] v) {
        return norm(v[0], v[1], v[2]);
    }

    /** A thin smoke always rising from the end while it burns. */
    private static void drawSmoke(Act a) {
        if (!a.held) return;
        float x = CIG_X, y = CIG_Y + 0.02F, z = a.end - 0.01F;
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
