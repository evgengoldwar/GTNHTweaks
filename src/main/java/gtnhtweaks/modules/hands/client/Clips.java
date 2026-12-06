package gtnhtweaks.modules.hands.client;

import static gtnhtweaks.modules.hands.client.Clip.key;
import static gtnhtweaks.modules.hands.client.Clip.rest;

/**
 * The key poses of the animations. In the space of the camera: x to the right, y up, z toward the eyes, so a swing
 * forward has a negative z; pitch below zero tips the item forward and down, yaw above zero turns it to the left,
 * roll above zero tilts its top to the left.
 * <p>
 * Made after the look of Punchy!: a strike is quick and goes deep forward, toward the block or the mob, and the hand
 * comes back slowly from below on the right with the item lying on its side; digging winds up near the eyes and
 * strikes far forward.
 */
final class Clips {

    private Clips() {}

    /** Three swings of a combo for every kind of item, in order of {@link ItemKind}. */
    static final Clip[][] ATTACKS = new Clip[ItemKind.values().length][];

    static {
        ATTACKS[ItemKind.EMPTY.ordinal()] = new Clip[] {
            // a straight jab, deep forward
            new Clip(
                9,
                rest(0),
                key(0.15F, 0.05F, -0.02F, 0.12F, 8, -5, 0),
                key(0.32F, -0.25F, 0.05F, -0.75F, -10, 10, 5),
                key(0.6F, -0.08F, 0, -0.20F, -3, 3, 2),
                rest(1)),
            // a hook from the right
            new Clip(
                10,
                rest(0),
                key(0.15F, 0.18F, -0.02F, 0.08F, 0, -25, -18),
                key(0.35F, -0.50F, 0.06F, -0.45F, -6, 45, 25),
                key(0.6F, -0.20F, 0.02F, -0.15F, -2, 15, 8),
                rest(1)),
            // an uppercut
            new Clip(
                10,
                rest(0),
                key(0.15F, 0, -0.20F, 0.08F, 25, -4, 0),
                key(0.35F, -0.18F, 0.30F, -0.45F, -50, 6, 8),
                key(0.6F, -0.06F, 0.10F, -0.15F, -15, 2, 3),
                rest(1)) };

        ATTACKS[ItemKind.SWORD.ordinal()] = new Clip[] {
            // a slash across, from the right to the left low before the eyes; the blade comes back lying
            new Clip(
                14,
                rest(0),
                key(0.10F, 0.06F, 0.03F, 0.03F, 6, -18, -10),
                key(0.25F, -0.45F, -0.28F, -0.40F, -15, 65, 85),
                key(0.38F, -0.75F, -0.50F, -0.25F, -10, 80, 95),
                key(0.52F, 0.20F, -0.55F, 0.05F, 15, -5, 80),
                key(0.78F, 0.05F, -0.12F, 0, 4, 0, 18),
                rest(1)),
            // a slash down to the left
            new Clip(
                14,
                rest(0),
                key(0.12F, 0.10F, 0.15F, 0.08F, 30, -10, -20),
                key(0.28F, -0.40F, -0.45F, -0.45F, -65, 30, 50),
                key(0.42F, -0.55F, -0.70F, -0.25F, -50, 35, 60),
                key(0.58F, 0.18F, -0.50F, 0.05F, 10, 0, 70),
                key(0.80F, 0.04F, -0.10F, 0, 3, 0, 12),
                rest(1)),
            // a thrust, far forward
            new Clip(
                12,
                rest(0),
                key(0.15F, 0.04F, 0, 0.20F, 10, 0, 0),
                key(0.32F, -0.18F, 0.04F, -0.85F, -15, 10, 0),
                key(0.50F, -0.12F, -0.10F, -0.55F, -25, 5, 10),
                key(0.75F, 0.03F, -0.08F, -0.10F, 0, 0, 8),
                rest(1)) };

        ATTACKS[ItemKind.AXE.ordinal()] = new Clip[] {
            // an overhead chop deep into the block; the axe comes back from below, its head to the right
            new Clip(
                16,
                rest(0),
                key(0.15F, 0, 0.22F, 0.25F, 50, 0, -8),
                key(0.32F, -0.15F, -0.25F, -0.90F, -75, 5, 5),
                key(0.48F, 0.25F, -0.50F, -0.10F, -10, -10, 90),
                key(0.75F, 0.06F, -0.12F, 0, 0, 0, 25),
                rest(1)),
            // a chop from the right
            new Clip(
                16,
                rest(0),
                key(0.15F, 0.15F, 0.18F, 0.10F, 30, -20, -35),
                key(0.32F, -0.35F, -0.45F, -0.70F, -60, 30, 40),
                key(0.48F, 0.25F, -0.50F, -0.10F, -10, -10, 85),
                key(0.75F, 0.06F, -0.12F, 0, 0, 0, 22),
                rest(1)),
            // a heavy swing across
            new Clip(
                16,
                rest(0),
                key(0.12F, 0.10F, 0.04F, 0.05F, 8, -25, -15),
                key(0.28F, -0.50F, -0.30F, -0.45F, -15, 70, 85),
                key(0.42F, -0.80F, -0.50F, -0.25F, -10, 85, 95),
                key(0.56F, 0.22F, -0.55F, 0.05F, 15, -5, 85),
                key(0.80F, 0.05F, -0.12F, 0, 4, 0, 18),
                rest(1)) };

        ATTACKS[ItemKind.PICKAXE.ordinal()] = new Clip[] {
            new Clip(
                14,
                rest(0),
                key(0.15F, 0.05F, 0.25F, 0.30F, 55, -10, -5),
                key(0.32F, -0.20F, -0.10F, -0.85F, -60, 5, 5),
                key(0.50F, 0.20F, -0.45F, -0.10F, -10, -10, 80),
                key(0.75F, 0.05F, -0.10F, 0, 0, 0, 20),
                rest(1)),
            new Clip(
                14,
                rest(0),
                key(0.15F, 0.15F, 0.18F, 0.10F, 30, -20, -30),
                key(0.32F, -0.30F, -0.40F, -0.70F, -60, 30, 35),
                key(0.50F, 0.22F, -0.48F, -0.10F, -10, -10, 80),
                key(0.75F, 0.05F, -0.10F, 0, 0, 0, 20),
                rest(1)),
            // a short jab deep forward
            new Clip(
                11,
                rest(0),
                key(0.15F, 0.02F, 0.08F, 0.15F, 20, 0, 0),
                key(0.35F, -0.12F, -0.15F, -0.80F, -50, 4, 4),
                key(0.60F, -0.03F, -0.08F, -0.20F, -15, 2, 6),
                rest(1)) };

        ATTACKS[ItemKind.SHOVEL.ordinal()] = new Clip[] {
            // a dig: down and far forward, then the blade lifts
            new Clip(
                14,
                rest(0),
                key(0.15F, 0, 0.15F, 0.20F, 40, 0, 0),
                key(0.32F, -0.05F, -0.35F, -0.70F, -70, 0, 0),
                key(0.50F, 0, -0.10F, -0.30F, 25, 0, 0),
                key(0.75F, 0, -0.03F, 0, 5, 0, 0),
                rest(1)),
            // a scoop from the side
            new Clip(
                14,
                rest(0),
                key(0.15F, 0.15F, 0.08F, 0.10F, 25, -20, -35),
                key(0.32F, -0.30F, -0.35F, -0.60F, -55, 25, 30),
                key(0.50F, -0.10F, -0.10F, -0.25F, 20, 10, 15),
                key(0.75F, 0, -0.03F, 0, 4, 0, 3),
                rest(1)),
            new Clip(
                12,
                rest(0),
                key(0.15F, 0.04F, 0.04F, 0.20F, 10, 0, 0),
                key(0.35F, -0.10F, -0.08F, -0.80F, -30, 0, 0),
                key(0.60F, -0.04F, -0.03F, -0.20F, -10, 0, 0),
                rest(1)) };

        ATTACKS[ItemKind.HOE.ordinal()] = new Clip[] {
            // the hoe goes forward, lies on its side and drags back along the ground
            new Clip(
                16,
                rest(0),
                key(0.10F, 0, 0.10F, 0.10F, 20, 0, 0),
                key(0.25F, -0.10F, -0.35F, -0.60F, -60, 20, 80),
                key(0.55F, -0.05F, -0.40F, -0.25F, -55, 15, 85),
                key(0.80F, 0.05F, -0.10F, 0, -5, 0, 20),
                rest(1)),
            // a sweep across
            new Clip(
                14,
                rest(0),
                key(0.15F, 0.18F, 0.02F, 0, 0, -30, -40),
                key(0.35F, -0.45F, -0.20F, -0.40F, -20, 55, 70),
                key(0.55F, 0.15F, -0.45F, 0, 10, -5, 75),
                key(0.80F, 0.04F, -0.10F, 0, 3, 0, 15),
                rest(1)),
            new Clip(
                14,
                rest(0),
                key(0.15F, 0, 0.22F, 0.25F, 50, 0, -8),
                key(0.32F, -0.12F, -0.25F, -0.80F, -70, 5, 5),
                key(0.50F, 0.22F, -0.48F, -0.10F, -10, -10, 80),
                key(0.75F, 0.05F, -0.10F, 0, 0, 0, 20),
                rest(1)) };

        ATTACKS[ItemKind.BLOCK.ordinal()] = new Clip[] {
            // a push forward, as setting the block down
            new Clip(
                8,
                rest(0),
                key(0.35F, -0.15F, 0.05F, -0.50F, -25, 10, 0),
                key(0.65F, -0.06F, 0.02F, -0.15F, -8, 4, 0),
                rest(1)),
            new Clip(
                8,
                rest(0),
                key(0.35F, -0.20F, -0.05F, -0.45F, -12, 22, 15),
                key(0.65F, -0.08F, -0.02F, -0.15F, -4, 8, 5),
                rest(1)),
            new Clip(
                8,
                rest(0),
                key(0.35F, -0.10F, 0.10F, -0.55F, -32, 5, -10),
                key(0.65F, -0.04F, 0.04F, -0.18F, -10, 2, -3),
                rest(1)) };

        ATTACKS[ItemKind.OTHER.ordinal()] = new Clip[] {
            new Clip(
                12,
                rest(0),
                key(0.12F, 0.06F, 0.03F, 0.03F, 6, -15, -8),
                key(0.30F, -0.38F, -0.22F, -0.35F, -15, 50, 60),
                key(0.50F, 0.15F, -0.40F, 0.05F, 10, -5, 55),
                key(0.78F, 0.04F, -0.08F, 0, 3, 0, 12),
                rest(1)),
            new Clip(
                12,
                rest(0),
                key(0.12F, 0.08F, 0.12F, 0.06F, 25, -8, -15),
                key(0.30F, -0.30F, -0.35F, -0.40F, -50, 25, 40),
                key(0.50F, 0.15F, -0.40F, 0.05F, 8, 0, 55),
                key(0.78F, 0.03F, -0.08F, 0, 2, 0, 10),
                rest(1)),
            new Clip(
                10,
                rest(0),
                key(0.15F, 0.04F, 0, 0.18F, 8, 0, 0),
                key(0.35F, -0.15F, 0.04F, -0.70F, -12, 8, 0),
                key(0.65F, -0.04F, 0, -0.15F, -3, 2, 2),
                rest(1)) };
    }

    /**
     * One stroke of digging, for every kind: from a pose wound up near the eyes far forward and back, again and again.
     */
    static final Clip[] MINING = new Clip[ItemKind.values().length];

    static {
        Clip chop = new Clip(
            9,
            key(0, 0.05F, 0.25F, 0.35F, 55, -10, -5),
            key(0.4F, -0.20F, -0.10F, -0.85F, -60, 5, 5),
            key(0.6F, 0.05F, -0.15F, -0.25F, -15, 0, 20),
            key(1, 0.05F, 0.25F, 0.35F, 55, -10, -5));
        Clip dig = new Clip(
            9,
            key(0, 0, 0.15F, 0.25F, 40, 0, 0),
            key(0.4F, -0.05F, -0.35F, -0.70F, -70, 0, 0),
            key(0.65F, 0, -0.10F, -0.30F, 25, 0, 0),
            key(1, 0, 0.15F, 0.25F, 40, 0, 0));
        Clip punch = new Clip(
            7,
            key(0, 0.05F, 0.05F, 0.25F, 15, -5, -5),
            key(0.45F, -0.20F, 0, -0.60F, -15, 10, 5),
            key(1, 0.05F, 0.05F, 0.25F, 15, -5, -5));
        for (ItemKind kind : ItemKind.values()) MINING[kind.ordinal()] = punch;
        MINING[ItemKind.PICKAXE.ordinal()] = chop;
        MINING[ItemKind.AXE.ordinal()] = chop;
        MINING[ItemKind.HOE.ordinal()] = chop;
        MINING[ItemKind.SHOVEL.ordinal()] = dig;
    }

    /** The item at the mouth while eating and while drinking. */
    static final Pose EAT_HOLD = new Pose().set(-0.40F, 0.10F, 0.12F, -15, 50, 20);
    static final Pose DRINK_HOLD = new Pose().set(-0.38F, 0.16F, 0.15F, 35, 40, 25);

    /** Arms up while falling, and forward as for a dive when water is below. */
    static final Pose FALL = new Pose().set(-0.05F, 0.22F, 0.05F, 30, 0, -12);
    static final Pose DIVE = new Pose().set(-0.15F, 0.18F, -0.25F, -35, 10, 5);

    /**
     * Looking at the held item: it comes up turned across before the eyes, flips to show its other side, goes down out
     * of sight and comes back up as after a switch.
     */
    static final Clip INSPECT = new Clip(
        50,
        rest(0),
        key(0.12F, -0.25F, 0.12F, 0.15F, 10, 35, 70),
        key(0.30F, -0.30F, 0.10F, 0.20F, -10, 150, 80),
        key(0.50F, -0.25F, 0.05F, 0.15F, 20, 60, 95),
        key(0.68F, -0.10F, -0.15F, 0.05F, 0, 20, 90),
        key(0.82F, 0.10F, -1.00F, 0, 30, 0, 40),
        key(0.92F, 0.05F, -0.20F, 0, -10, 0, -5),
        rest(1));
}
