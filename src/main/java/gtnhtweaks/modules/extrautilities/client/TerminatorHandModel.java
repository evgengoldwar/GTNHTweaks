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

/**
 * The steel right hand of a robot from the future, a cigarette held between the index and middle fingers, the filter
 * to the palm side and the burning end out of the back of the hand. Over a cycle of {@link #PERIOD} seconds it lights
 * the cigarette from a flame out of the tip of its thumb, takes a drag, knocks the ash off and lets the smoke out,
 * takes another drag and knocks the ash off again as it burns down, flicks the butt away and slides a new cigarette out
 * of a pack, to light it again. A
 * little screen on the back of the wrist shows a pulse, how much of the cigarette is left and how many are in the pack.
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
    private static final int PACK_WHITE = 0xF3F1EC;
    private static final int PACK_RED = 0xC41E24;
    private static final int PACK_GOLD = 0xD8B04A;
    private static final int SCREEN = 0x140606;
    private static final int SCREEN_DIM = 0x4A0E0A;
    private static final int SCREEN_AMBER = 0xFFA030;

    /** Seconds of one cycle: light, drag, smoke, ash, drag, smoke, going out. */
    private static final double PERIOD = 28;

    /** Turned from the viewer when it stands, so the cigarette is seen from the side. */
    private static final float THREE_QUARTERS = -70;
    /** The wrist of the standing hand, in the unit cube. */
    private static final float STAND_WRIST = -0.12F;

    /** The cigarette: between the index and middle fingers at x and y, along z from the burning end to the filter. */
    private static final float CIG_X = 0.047F, CIG_Y = 0.265F, CIG_Z = 0.012F, CIG_R = 0.0135F;
    private static final float CIG_END = -0.17F, CIG_FILTER = 0.055F, CIG_BACK = 0.11F;
    /** How far the end burns back by the end, and how far the new cigarette comes out of the pack. */
    private static final float BURN = 0.15F, FROM_PACK = 0.3F;
    /** The pack: across x and y, the top just behind where the burning end of a new cigarette is, its length. */
    private static final float PACK_X = CIG_X - 0.05F, PACK_HX = 0.095F, PACK_HY = 0.036F, PACK_TOP = CIG_END - 0.025F,
        PACK_LENGTH = 0.3F, PACK_LID = 0.065F;
    /** Cigarettes in a pack. */
    private static final int PACK_SIZE = 20;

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
    /** While a new cigarette comes out of the pack: the raise of the forearm that shows the pack swinging up. */
    private static final float FETCH_LIFT = -10;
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
        /** Whether a cigarette is between the fingers; how far the new one is out of the pack, 0 in to 1 held. */
        boolean held;
        float slide;
        /** Seconds since the butt was flicked away, negative for none. */
        double flick;
        /** How far the pack has come to the hand, 0 away to 1 there, and how open its lid is. */
        float pack, lid;
        /** Seconds into the cycle. */
        double u;
        double t;
    }

    /** When the ash falls off in each knocking. */
    private static final double KNOCK_1 = 7.15, KNOCK_2 = 18.95;

    private static Act act(double time, int seed, Mood mood) {
        Act a = new Act();
        a.t = time + rand(seed, 0) * 1000;
        double u = a.u = frac(a.t / PERIOD) * PERIOD;
        a.reach = phase(u, 0, 0.7, 2.3, 3);
        a.flame = phase(u, 0.6, 0.8, 2.1, 2.3);
        a.drag = Math.max(smooth(u, 3.5, 4.5, 5.6, 6.8), smooth(u, 15.5, 16.5, 17.4, 18.6));
        // the ash knocked off as soon as the hand is down from each drag
        a.knock = u > 6.9 && u < 7.7 ? (float) Math.sin((u - 6.9) / 0.8 * Math.PI * 3)
            : u > 18.7 && u < 19.5 ? (float) Math.sin((u - 18.7) / 0.8 * Math.PI * 3)
                : u > 22 && u < 22.45 ? -1.6F * (float) Math.sin((u - 22) / 0.45 * Math.PI) : 0;
        a.breath = u > 6.2 && u < 10 ? u - 6.2 : u > 18 && u < 21.8 ? u - 18 : -1;
        a.ash = u > KNOCK_1 && u < KNOCK_1 + 0.95 ? u - KNOCK_1 : u > KNOCK_2 && u < KNOCK_2 + 0.95 ? u - KNOCK_2 : -1;

        // burning down mostly while drawn on, the butt flicked away, the new one coming out of the pack
        a.burn = u < 22.2 ? burnt(u) : 0;
        a.ashLength = u < 1.6 || u >= 22.2 ? 0
            : 0.003F + 0.75F * BURN * (a.burn - burnt(u >= KNOCK_2 ? KNOCK_2 : u >= KNOCK_1 ? KNOCK_1 : 1.6));
        a.flick = u > 22.2 && u < 23.6 ? u - 22.2 : -1;
        a.pack = smooth(u, 22.5, 23.5, 25.3, 26.3);
        a.lid = phase(u, 23.4, 23.7, 25.0, 25.3);
        a.slide = u < 23.8 ? 1 : smooth01((float) (u - 23.8) / 1.1F);
        a.held = u < 22.2 || u >= 23.8;
        a.end = CIG_Z + CIG_END + BURN * a.burn - FROM_PACK * (1 - a.slide);

        // out at first, caught by the flame, hot while drawn on and as the butt flies off
        float lit = u < 1.3 ? 0 : u < 1.8 ? (float) (u - 1.3) / 0.5F : u < 23.6 ? 1 : 0;
        float smoulder = 0.42F + 0.12F * (float) Math.sin(a.t * 2.3) + 0.08F * (float) Math.sin(a.t * 5.7);
        float heat = smoulder * lit * (1 - mood.rain * 0.6F);
        heat = Math.max(heat, a.flame * (float) Math.max(0, Math.min(1, (u - 0.9) / 0.7)) * 0.85F);
        heat = Math.max(heat, a.drag * lit * (0.85F + 0.15F * (float) Math.sin(a.t * 17)));
        a.heat = Math.min(1, heat);
        return a;
    }

    /**
     * How much of the cigarette has burnt by u: a little while it smoulders, most of it in the two drags, each one
     * eating its way down while drawn on.
     */
    private static float burnt(double u) {
        float smouldered = 0.24F * clamp((float) (u - 1.3) / 20.9F);
        float first = smooth01((float) (u - 4.1) / 1.7F), second = smooth01((float) (u - 16.1) / 1.6F);
        return smouldered + 0.38F * first + 0.38F * second;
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
        float lift = (REST_LIFT + LIGHT_LIFT * a.reach + FETCH_LIFT * a.pack + 2.5F * (float) Math.sin(a.t * 1.3))
            * (1 - a.drag);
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
        if (a.breath >= 0) breathOut(a);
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
     * for every cigarette left in the pack.
     */
    private static void drawScreen(Act a) {
        box(-0.064F, -0.062F, -0.055F, 0.064F, -0.018F, -0.05F, CABLE);
        box(-0.0605F, -0.0592F, -0.0552F, 0.0605F, -0.0208F, -0.055F, SCREEN);
        boolean lit = glow();
        // the pulse: a beat every so often, sooner while drawing on the cigarette
        double rate = 1.1 + 1.4 * a.drag;
        for (int c = 0; c < 16; c++) {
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
            boolean on = k < Math.round(left * 16F / PACK_SIZE);
            pixel(k, 0, on ? RED_LIGHT : SCREEN_DIM);
        }
        // the bar of what is left of the cigarette, blinking when it is nearly gone or there is none
        float rest = a.held ? 1 - a.burn : 0;
        boolean blink = (rest < 0.2F) && frac(a.t * 2) < 0.5;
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

    /**
     * The cigarette, across the hand: the filter out of the palm side, the burning end out of the back, shorter as it
     * burns. Then the butt flicked away, and the pack the new one comes out of.
     */
    private static void drawCigarette(Act a) {
        if (a.held) {
            float ash = a.ashLength;
            glPushMatrix();
            glTranslatef(0, 0, CIG_Z - FROM_PACK * (1 - a.slide));
            float end = CIG_END + BURN * a.burn;
            stick(end, ash, a.heat, a.drag);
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
        // the ash falling
        if (a.ash >= 0 && a.ash < 0.7) {
            glPushMatrix();
            glTranslatef(CIG_X, CIG_Y - 1.3F * (float) (a.ash * a.ash), a.end - 0.03F * (float) a.ash);
            glRotatef((float) (a.ash * 500), 1, 0.3F, 0);
            cube(0.009F, 0.009F, 0.012F, ASH);
            glPopMatrix();
        }
        if (a.flick >= 0) drawButt(a);
        drawPack(a);
    }

    /**
     * A cigarette from its end at z to the filter, along z, at the place of the cigarette across x and y: the paper,
     * the burning ring at the end under its ash, and the ash on the tip. While drawn on the ring flares up, wider and
     * brighter, and the paper behind it chars and glows as the burning eats into it.
     */
    private static void stick(float end, float ash, float heat, float drag) {
        float x0 = CIG_X - CIG_R, x1 = CIG_X + CIG_R, y0 = CIG_Y - CIG_R, y1 = CIG_Y + CIG_R;
        float ring = 0.008F + 0.008F * drag, char_ = 0.004F + 0.012F * drag;
        box(x0, y0, CIG_FILTER, x1, y1, CIG_BACK, FILTER);
        box(x0 + 0.004F, y0 + 0.006F, CIG_BACK - 0.002F, x1 - 0.004F, y1 - 0.006F, CIG_BACK + 0.0015F, FILTER_DOTS);
        box(x0 - 0.0015F, y0 - 0.0015F, CIG_FILTER - 0.004F, x1 + 0.0015F, y1 + 0.0015F, CIG_FILTER, 0xE8C9A0);
        box(x0, y0, end + ring + char_, x1, y1, CIG_FILTER - 0.004F, PAPER);
        boolean lit = glow();
        if (heat > 0.01F || ash > 0) {
            // the charring paper, browning to the ember
            box(x0, y0, end + ring, x1, y1, end + ring + char_, mix(CHAR, EMBER_DIM, drag * heat));
            int ember = heat < 0.5F ? mix(EMBER_COLD, EMBER_DIM, heat * 2) : mix(EMBER_DIM, EMBER_HOT, heat * 2 - 1);
            float swell = 0.0012F * drag;
            box(x0 - swell, y0 - swell, end, x1 + swell, y1 + swell, end + ring, ember);
        } else {
            // the tobacco of an end not burnt yet
            box(x0 + 0.001F, y0 + 0.001F, end, x1 - 0.001F, y1 - 0.001F, end + ring + char_, TOBACCO);
        }
        endGlow(lit);
        if (ash > 0) {
            box(x0 + 0.0008F, y0 + 0.0008F, end - ash, x1 - 0.0008F, y1 - 0.0008F, end, ASH);
            box(x0 + 0.002F, y0 + 0.002F, end - ash - 0.002F, x1 - 0.002F, y1 - 0.002F, end - ash, ASH_DARK);
        }
    }

    /** The butt flicked off the fingers, tumbling away out of the back of the hand and falling, still glowing. */
    private static void drawButt(Act a) {
        float f = (float) a.flick;
        if (f > 1.2F) return;
        float size = f < 0.9F ? 1 : (1.2F - f) / 0.3F;
        glPushMatrix();
        glTranslatef(CIG_X + 0.12F * f, CIG_Y + 0.55F * f - 0.9F * f * f, CIG_Z - 0.7F * f);
        glRotatef(900 * f, 1, 0.4F, 0.2F);
        glScalef(size, size, size);
        glTranslatef(-CIG_X, -CIG_Y, -(CIG_END + BURN + CIG_BACK) / 2);
        stick(CIG_END + BURN, 0.003F, 0.6F + 0.3F * (float) Math.sin(a.t * 19), 0);
        glPopMatrix();
    }

    /**
     * The pack swings about this point from where it is carried, along the back of the forearm with its top to the
     * wrist, to behind the hand with its top to where the burning end of a new cigarette goes.
     */
    private static final float PACK_PIVOT_Y = 0.135F, PACK_PIVOT_Z = 0.03F;
    /** The hinge of the struts that carry the pack, on the back of the wrist. */
    private static final float HINGE_Y = -0.085F, HINGE_Z = -0.062F;

    /**
     * The pack, red and white, carried on the back of the forearm: for a new cigarette it swings up on its struts to
     * behind the hand, its lid flips open, the cigarette slides out of it between the fingers, the lid shuts and it
     * folds back. As many filters are left in it as the screen on the wrist shows.
     */
    private static void drawPack(Act a) {
        float fold = -90 * (1 - a.pack);
        float cx = PACK_X, cy = CIG_Y, z1 = PACK_TOP, z0 = PACK_TOP - PACK_LENGTH;
        float hx = PACK_HX, hy = PACK_HY;
        // the struts, from the hinge to the inner edge of the top of the pack, sliding out as it swings
        double r = Math.toRadians(fold);
        float ey = cy - hy - PACK_PIVOT_Y, ez = z1 - 0.03F - PACK_PIVOT_Z;
        float sy = PACK_PIVOT_Y + ey * (float) Math.cos(r) - ez * (float) Math.sin(r);
        float sz = PACK_PIVOT_Z + ey * (float) Math.sin(r) + ez * (float) Math.cos(r);
        float[] d = norm(0, sy - HINGE_Y, sz - HINGE_Z);
        float reach = length(0, sy - HINGE_Y, sz - HINGE_Z);
        for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * (hx - 0.02F);
            glPushMatrix();
            glTranslatef(x, HINGE_Y, HINGE_Z);
            box(-0.008F, -0.008F, -0.008F, 0.008F, 0.008F, 0.008F, JOINT);
            aim(d);
            box(-0.0055F, 0, -0.0055F, 0.0055F, Math.min(reach, 0.06F), 0.0055F, STEEL_DARK);
            box(-0.0035F, 0, -0.0035F, 0.0035F, reach, 0.0035F, CHROME);
            glPopMatrix();
        }
        glPushMatrix();
        glTranslatef(0, PACK_PIVOT_Y, PACK_PIVOT_Z);
        glRotatef(fold, 1, 0, 0);
        glTranslatef(0, -PACK_PIVOT_Y, -PACK_PIVOT_Z);
        float body = z1 - PACK_LID, band = z0 + 0.09F;
        // the red band at the bottom, the white body, the gold seal on both faces
        box(cx - hx, cy - hy, z0, cx + hx, cy + hy, band, PACK_RED);
        box(cx - hx, cy - hy, band, cx + hx, cy + hy, body, PACK_WHITE);
        // sunk into the faces, so no face of them lies on a face of the pack
        box(cx - 0.02F, cy + hy - 0.003F, band + 0.03F, cx + 0.02F, cy + hy + 0.002F, band + 0.07F, PACK_GOLD);
        box(cx - 0.02F, cy - hy - 0.002F, band + 0.03F, cx + 0.02F, cy - hy + 0.003F, band + 0.07F, PACK_GOLD);
        // the filters inside, under the lid, one gone for every cigarette taken
        if (a.lid > 0) {
            int left = left(a);
            for (int k = 0; k < 10; k++) {
                float fx = cx + hx - 0.014F - k * 0.0175F;
                for (int row = 0; row < 2; row++) {
                    if (k * 2 + row >= left) continue;
                    float fy = cy + (row == 0 ? 0.016F : -0.016F);
                    box(fx - 0.0075F, fy - 0.0075F, body - 0.006F, fx + 0.0075F, fy + 0.0075F, body + 0.008F, FILTER);
                }
            }
        }
        // the lid, hinged at the bottom of its back edge
        glPushMatrix();
        glTranslatef(0, cy - hy, body);
        glRotatef(-115 * a.lid, 1, 0, 0);
        glTranslatef(0, -(cy - hy), -body);
        // a little smaller than the body across, so its sides do not lie on the sides of the body when shut
        float in = 0.0012F;
        box(cx - hx + in, cy - hy + in, body + 0.0015F, cx + hx - in, cy + hy - in, z1, PACK_RED);
        box(
            cx - hx + 0.006F,
            cy + hy - in - 0.003F,
            body + 0.008F,
            cx + hx - 0.006F,
            cy + hy - in + 0.002F,
            z1 - 0.008F,
            PACK_WHITE);
        glPopMatrix();
        glPopMatrix();
    }

    /** How many cigarettes are left in the pack, one taken every cycle. */
    private static int left(Act a) {
        long cycle = (long) Math.floor(a.t / PERIOD);
        int taken = (int) Math.floorMod(cycle, (long) PACK_SIZE);
        // the one coming out now is taken once it is out
        return PACK_SIZE - 1 - taken + (a.u >= 23.8 && a.slide < 1 ? 1 : 0);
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
