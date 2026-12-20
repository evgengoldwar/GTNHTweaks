package gtnhtweaks.modules.extrautilities.client;

import static gtnhtweaks.common.model.Shapes.box;
import static gtnhtweaks.common.model.Shapes.cube;
import static gtnhtweaks.common.model.Shapes.easeOut;
import static gtnhtweaks.common.model.Shapes.endGlow;
import static gtnhtweaks.common.model.Shapes.face;
import static gtnhtweaks.common.model.Shapes.frac;
import static gtnhtweaks.common.model.Shapes.glow;
import static gtnhtweaks.common.model.Shapes.mix;
import static gtnhtweaks.common.model.Shapes.pulse;
import static gtnhtweaks.common.model.Shapes.rand;
import static gtnhtweaks.common.model.Shapes.translucent;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glRotatef;
import static org.lwjgl.opengl.GL11.glScalef;
import static org.lwjgl.opengl.GL11.glTranslatef;

import gtnhtweaks.common.model.Shapes;

/**
 * The steel hand of a robot from the future, standing on its forearm: pistons on the sides, a red light on the wrist,
 * a cigarette between the index and middle fingers. Its end smoulders and a thin smoke rises; now and then the thumb
 * flips its tip open, a flame comes out, the hand lights the cigarette, it glows hot and lets out puffs of smoke. Every
 * so often it knocks the ash off.
 * <p>
 * The palm looks toward +z; the hand is turned from the viewer so the cigarette is seen from the side. In the rain the
 * cigarette goes out more and smokes less, at night the light on the wrist burns brighter.
 */
public final class TerminatorHandModel implements CompanionModel {

    public static final TerminatorHandModel INSTANCE = new TerminatorHandModel();

    private static final int STEEL = 0x8C939B;
    private static final int STEEL_LIGHT = 0xBFC6CE;
    private static final int STEEL_DARK = 0x50565E;
    private static final int JOINT = 0x33363B;
    private static final int RED_LIGHT = 0xFF2418;
    private static final int RED_DIM = 0x7A120C;
    private static final int PAPER = 0xF1EFE8;
    private static final int FILTER = 0xD8883A;
    private static final int ASH = 0x77736E;
    private static final int EMBER_COLD = 0x5A1A0C;
    private static final int EMBER_DIM = 0xA8300C;
    private static final int EMBER_HOT = 0xFFA22A;
    private static final int FLAME = 0xFFC845;
    private static final int FLAME_TIP = 0xFF7A1E;
    private static final int FLAME_CORE = 0x7FB2FF;
    private static final int SMOKE = 0xD6D6D6;

    /** Turned from the viewer so the cigarette, held across the hand, is seen from the side. */
    private static final float THREE_QUARTERS = 60;
    /** Seconds between lighting up. */
    private static final double PERIOD = 15;
    /** The cigarette: between the fingers at this x and y, its burning end at this z. */
    private static final float CIG_X = -0.044F, CIG_Y = 0.18F, CIG_HALF = 0.015F, CIG_END = 0.205F;
    /** The base of the thumb. */
    private static final float THUMB_X = -0.1F, THUMB_Y = -0.02F, THUMB_Z = 0.03F;
    private static final float THUMB_LOWER = 0.06F, THUMB_UPPER = 0.05F;
    /** The wrist of the model. */
    private static final float WRIST = -0.11F;
    /**
     * As an arm: the middle of the arm of the player model across, where the wrist goes and where the shoulder is
     * along it, the size, and the turn that brings the palm and the cigarette to the eyes.
     */
    private static final float ARM_X = -1 / 16F, ARM_WRIST = 6F / 16, ARM_SHOULDER = -2 / 16F, ARM_SCALE = 1.5F,
        ARM_TURN = 190;

    private TerminatorHandModel() {}

    /**
     * In first person, in place of the arm of the player: drawn in the space of the right arm of the player model after
     * its postRender, where +y goes from the shoulder down to the fist, at the size of that arm.
     */
    public void renderAsArm(double time, int seed, Mood mood) {
        glPushMatrix();
        glTranslatef(ARM_X, ARM_WRIST, 0);
        glScalef(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        glRotatef(ARM_TURN, 0, 1, 0);
        glTranslatef(0, -WRIST, 0);
        draw(time, seed, mood, WRIST - (ARM_WRIST - ARM_SHOULDER) / ARM_SCALE);
        glPopMatrix();
    }

    @Override
    public void render(double time, int seed, float faceYaw, float facePitch, Mood mood) {
        glPushMatrix();
        glRotatef(faceYaw + THREE_QUARTERS, 0, 1, 0);
        glRotatef(-facePitch * 0.4F, 1, 0, 0);
        draw(time, seed, mood, -0.5F);
        glPopMatrix();
    }

    /** @param bottom where the forearm ends, down from the wrist */
    private static void draw(double time, int seed, Mood mood, float bottom) {
        double t = time + rand(seed, 0) * 1000;
        double u = frac(t / PERIOD) * PERIOD;

        // lighting up: the thumb comes to the end, flames, goes back; then the cigarette draws hot
        float reach = phase(u, 0, 0.6, 2.2, 2.8);
        float flame = phase(u, 0.5, 0.7, 2.1, 2.3);
        float drag = pulse(u - 2.6, PERIOD, 1.4);
        // knocking the ash off: a quick jerk down
        float knock = pulse(u - 9, PERIOD, 0.3);
        float lit = (1 - mood.rain * 0.7F);
        float smoulder = lit * (0.45F + 0.15F * (float) Math.sin(t * 2.3) + 0.1F * (float) Math.sin(t * 5.1));
        float heat = Math
            .min(1, Math.max(smoulder, Math.max(flame * 0.8F * (float) Math.min(1, (u - 0.7) / 0.8), drag)));

        glPushMatrix();
        // a slow sway, a lift while it draws, the jerk for the ash
        glTranslatef(0, -0.5F, 0);
        glRotatef(3 * (float) Math.sin(t * 0.7) - 6 * knock, 0, 0, 1);
        glRotatef(2 * (float) Math.sin(t * 0.5 + 1) - 12 * knock + 5 * drag, 1, 0, 0);
        glTranslatef(0, 0.5F + 0.02F * drag, 0);

        drawForearm(t, mood, bottom);
        drawPalm();
        drawFingers(knock);
        drawCigarette(heat);
        drawThumb(t, reach, flame);
        drawAsh(u);
        drawSmoke(t, u, smoulder, drag);
        glPopMatrix();
    }

    /** 0 before start, eased up to 1 by up, 1 until down, eased back to 0 by end. */
    private static float phase(double u, double start, double up, double down, double end) {
        if (u <= start || u >= end) return 0;
        if (u < up) return (float) easeOut((u - start) / (up - start));
        if (u <= down) return 1;
        return (float) (1 - easeOut((u - down) / (end - down)));
    }

    /** The forearm: a dark steel frame with ribs, two pistons on its sides and the red light on the wrist. */
    private static void drawForearm(double t, Mood mood, float bottom) {
        box(-0.085F, bottom, -0.075F, 0.085F, -0.14F, 0.075F, STEEL_DARK);
        for (float y = -0.59F; y > bottom + 0.03F; y -= 0.16F) box(-0.09F, y - 0.02F, -0.08F, 0.09F, y, 0.08F, STEEL);
        box(-0.09F, -0.43F, -0.08F, 0.09F, -0.41F, 0.08F, STEEL);
        box(-0.09F, -0.27F, -0.08F, 0.09F, -0.25F, 0.08F, STEEL);
        // the pistons, sliding a little with the sway
        float slide = 0.01F * (float) Math.sin(t * 0.7);
        for (int side = -1; side <= 1; side += 2) {
            float x0 = side < 0 ? -0.11F : 0.085F, x1 = side < 0 ? -0.085F : 0.11F;
            box(x0, -0.47F, -0.025F, x1, -0.3F, 0.025F, STEEL_DARK);
            float x2 = side < 0 ? -0.103F : 0.09F, x3 = side < 0 ? -0.09F : 0.103F;
            box(x2, -0.3F, -0.012F, x3, -0.15F + slide * side, 0.012F, STEEL_LIGHT);
        }
        // the wrist: a joint of dark rings
        box(-0.065F, -0.14F, -0.055F, 0.065F, -0.08F, 0.055F, JOINT);
        box(-0.07F, -0.125F, -0.06F, 0.07F, -0.115F, 0.06F, STEEL);
        // the light, blinking now and then, brighter at night
        boolean on = frac(t / 2.7) > 0.08;
        boolean lit = glow();
        face(-0.02F, -0.21F, 0.02F, -0.185F, 0.0755F, on ? mix(RED_LIGHT, 0xFF6050, mood.night * 0.6F) : RED_DIM);
        endGlow(lit);
        face(-0.03F, -0.22F, 0.03F, -0.214F, 0.0752F, JOINT);
        face(-0.03F, -0.181F, 0.03F, -0.175F, 0.0752F, JOINT);
    }

    /** The palm with its tendons and the bar of the knuckles. */
    private static void drawPalm() {
        box(-0.1F, -0.08F, -0.045F, 0.1F, 0.11F, 0.045F, STEEL);
        box(-0.105F, 0.1F, -0.05F, 0.105F, 0.13F, 0.05F, STEEL_DARK);
        for (int i = 0; i < 4; i++) {
            float x = -0.066F + i * 0.044F;
            face(x - 0.006F, -0.06F, x + 0.006F, 0.095F, -0.0455F, JOINT);
            face(x - 0.006F, -0.06F, x + 0.006F, 0.095F, 0.0455F, STEEL_DARK);
        }
    }

    /** The index and middle fingers straight up, holding the cigarette; the ring and little fingers curled in. */
    private static void drawFingers(float knock) {
        finger(-0.066F, 6, 0.07F, 4 + 6 * knock, 0.05F, 8, 0.04F, 8);
        finger(-0.022F, -2, 0.07F, 4 + 6 * knock, 0.055F, 8, 0.042F, 8);
        finger(0.022F, -3, 0.06F, 70, 0.045F, 85, 0.035F, 60);
        finger(0.066F, -6, 0.05F, 75, 0.04F, 80, 0.03F, 60);
    }

    private static void finger(float x, float splay, float first, float bend1, float second, float bend2, float third,
        float bend3) {
        glPushMatrix();
        glTranslatef(x, 0.13F, 0);
        glRotatef(splay, 0, 0, 1);
        glRotatef(bend1, 1, 0, 0);
        segment(first);
        glRotatef(bend2, 1, 0, 0);
        segment(second);
        glRotatef(bend3, 1, 0, 0);
        segment(third);
        glPopMatrix();
    }

    /** One bone of a finger with the joint at its base; moves to its end. */
    private static void segment(float length) {
        box(-0.021F, -0.004F, -0.021F, 0.021F, 0.012F, 0.021F, JOINT);
        box(-0.018F, 0.012F, -0.019F, 0.018F, length, 0.019F, STEEL);
        face(-0.012F, 0.016F, 0.012F, length - 0.006F, 0.0195F, STEEL_LIGHT);
        glTranslatef(0, length, 0);
    }

    /** Across the hand from the back to the palm side: the filter, the paper, the ash and the burning end. */
    private static void drawCigarette(float heat) {
        float x0 = CIG_X - CIG_HALF, x1 = CIG_X + CIG_HALF, y0 = CIG_Y - CIG_HALF, y1 = CIG_Y + CIG_HALF;
        box(x0, y0, -0.08F, x1, y1, -0.02F, FILTER);
        box(x0, y0, -0.02F, x1, y1, CIG_END - 0.02F, PAPER);
        box(x0, y0, CIG_END - 0.02F, x1, y1, CIG_END - 0.006F, ASH);
        boolean lit = glow();
        int ember = heat < 0.5F ? mix(EMBER_COLD, EMBER_DIM, heat * 2) : mix(EMBER_DIM, EMBER_HOT, heat * 2 - 1);
        box(x0 + 0.002F, y0 + 0.002F, CIG_END - 0.006F, x1 - 0.002F, y1 - 0.002F, CIG_END, ember);
        endGlow(lit);
    }

    /**
     * The thumb, turned from beside the palm to the end of the cigarette as it reaches; its tip flips open and a
     * flame comes out of it.
     */
    private static void drawThumb(double t, float reach, float flame) {
        // rest: up and a little out; reaching: along the way to the end of the cigarette
        float rx = -0.35F, ry = 1, rz = 0.45F;
        float lx = CIG_X - THUMB_X, ly = CIG_Y - THUMB_Y, lz = CIG_END - THUMB_Z;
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
        // turn +y onto the way the thumb points
        float axis = (float) Math.sqrt(dx * dx + dz * dz);
        if (axis > 1e-5F) {
            glRotatef((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dy)))), dz / axis, 0, -dx / axis);
        }
        segment(THUMB_LOWER);
        glRotatef(25 * (1 - reach), 1, 0, 0);
        segment(THUMB_UPPER);
        // the tip opens on a hinge at its back
        glPushMatrix();
        glTranslatef(0, 0, -0.019F);
        glRotatef(-110 * Math.min(1, flame * 1.5F), 1, 0, 0);
        box(-0.018F, 0, 0, 0.018F, 0.016F, 0.038F, STEEL_DARK);
        glPopMatrix();
        if (flame > 0.02F) {
            float flicker = 0.85F + 0.15F * (float) Math.sin(t * 31) + 0.08F * (float) Math.sin(t * 47 + 1);
            float h = 0.16F * flame * flicker;
            float w = 0.016F * (0.6F + 0.4F * flame);
            float lean = 0.004F * (float) Math.sin(t * 23);
            boolean lit = glow();
            box(-w * 0.6F, 0, -w * 0.6F, w * 0.6F, h * 0.3F, w * 0.6F, FLAME_CORE);
            box(-w + lean, h * 0.12F, -w, w + lean, h * 0.75F, w, FLAME);
            box(-w * 0.55F + lean * 2, h * 0.7F, -w * 0.55F, w * 0.55F + lean * 2, h, w * 0.55F, FLAME_TIP);
            endGlow(lit);
        }
        glPopMatrix();
    }

    /** A bit of ash knocked off the end, falling. */
    private static void drawAsh(double u) {
        double age = u - 9.12;
        if (age < 0 || age > 0.6) return;
        glPushMatrix();
        glTranslatef(CIG_X, CIG_Y - 1.4F * (float) (age * age), CIG_END + 0.04F * (float) age);
        glRotatef((float) (age * 400), 1, 0.3F, 0);
        cube(0.009F, 0.009F, 0.009F, ASH);
        glPopMatrix();
    }

    /** Thin smoke always going up from the end, and the puffs after it is lit. */
    private static void drawSmoke(double t, double u, float smoulder, float drag) {
        translucent(true);
        // the thin wisps
        for (int k = 0; k < 3; k++) {
            double p = frac(t / 2.1 + k / 3.0);
            puff(p, 0.26F, 0.012F, 0.03F, 0.3F * smoulder, k);
        }
        // the puffs, after the drag
        double since = u - 3.2;
        if (since > 0 && since < 4) {
            for (int k = 0; k < 6; k++) {
                double p = (since - k * 0.3) / 2.2;
                if (p <= 0 || p >= 1) continue;
                puff(p, 0.28F, 0.03F, 0.075F, 0.55F, k + 7);
            }
        }
        translucent(false);
    }

    /**
     * @param p     how far it has risen, 0 to 1
     * @param rise  how high it gets
     * @param size  its half size at first and at the top
     * @param alpha its opacity at first
     */
    private static void puff(double p, float rise, float size, float grow, float alpha, int k) {
        if (alpha <= 0.01F) return;
        float s = size + (grow - size) * (float) p;
        float a = alpha * (float) (1 - p) * (float) Math.min(1, p * 8);
        float drift = 0.035F * (float) Math.sin(k * 2.1 + p * 4);
        glPushMatrix();
        glTranslatef(CIG_X + drift, CIG_Y + 0.02F + rise * (float) p, CIG_END + 0.04F * (float) p);
        glRotatef((float) (k * 37 + p * 60), 0, 1, 0);
        glScalef(1, 0.8F, 1);
        Shapes.box(-s, -s, -s, s, s, s, SMOKE, a);
        glPopMatrix();
    }
}
