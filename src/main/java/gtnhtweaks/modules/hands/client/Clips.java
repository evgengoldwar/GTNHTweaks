package gtnhtweaks.modules.hands.client;

import static gtnhtweaks.modules.hands.client.Clip.key;
import static gtnhtweaks.modules.hands.client.Clip.rest;

/**
 * The key poses of the animations. In the space of the camera: x to the right, y up, z toward the eyes, so a swing
 * forward has a negative z; pitch below zero tips the item forward and down, yaw above zero turns it to the left,
 * roll above zero tilts its top to the left.
 */
final class Clips {

    private Clips() {}

    /** Three swings of a combo for every kind of item, in order of {@link ItemKind}. */
    static final Clip[][] ATTACKS = new Clip[ItemKind.values().length][];

    static {
        ATTACKS[ItemKind.EMPTY.ordinal()] = new Clip[] {
            // a straight jab
            new Clip(
                6,
                rest(0),
                key(0.2F, 0.04F, -0.02F, 0.10F, 6, -4, 0),
                key(0.45F, -0.20F, 0.05F, -0.50F, -10, 8, 4),
                key(0.7F, -0.10F, 0.02F, -0.22F, -4, 4, 2),
                rest(1)),
            // a hook from the right
            new Clip(
                7,
                rest(0),
                key(0.25F, 0.16F, -0.02F, 0.06F, 0, -22, -16),
                key(0.55F, -0.40F, 0.06F, -0.34F, -6, 40, 22),
                key(0.75F, -0.24F, 0.03F, -0.18F, -3, 24, 12),
                rest(1)),
            // an uppercut
            new Clip(
                7,
                rest(0),
                key(0.25F, 0.02F, -0.16F, 0.06F, 22, -4, 0),
                key(0.55F, -0.16F, 0.24F, -0.34F, -46, 6, 8),
                key(0.75F, -0.08F, 0.12F, -0.16F, -22, 3, 4),
                rest(1)) };

        ATTACKS[ItemKind.SWORD.ordinal()] = new Clip[] {
            // a slash from the upper right down to the left
            new Clip(
                7,
                rest(0),
                key(0.25F, 0.10F, 0.12F, 0.05F, 25, -10, -25),
                key(0.55F, -0.40F, -0.18F, -0.25F, -55, 35, 40),
                key(0.75F, -0.30F, -0.22F, -0.15F, -40, 25, 30),
                rest(1)),
            // the slash back, from the lower left up to the right
            new Clip(
                7,
                rest(0),
                key(0.25F, -0.20F, -0.12F, 0, -20, 25, 35),
                key(0.55F, 0.22F, 0.16F, -0.25F, 10, -40, -45),
                key(0.75F, 0.15F, 0.10F, -0.12F, 5, -25, -30),
                rest(1)),
            // a thrust
            new Clip(
                8,
                rest(0),
                key(0.3F, 0.05F, 0.02F, 0.22F, 12, 5, 0),
                key(0.55F, -0.12F, 0.06F, -0.55F, -20, 8, 5),
                key(0.8F, -0.06F, 0.03F, -0.25F, -10, 4, 2),
                rest(1)) };

        ATTACKS[ItemKind.AXE.ordinal()] = new Clip[] {
            // an overhead chop
            new Clip(
                9,
                rest(0),
                key(0.35F, 0, 0.25F, 0.08F, 45, 0, -10),
                key(0.6F, -0.10F, -0.30F, -0.25F, -70, 0, 10),
                key(0.8F, -0.06F, -0.20F, -0.15F, -45, 0, 6),
                rest(1)),
            // a heavy chop from the right
            new Clip(
                9,
                rest(0),
                key(0.3F, 0.15F, 0.18F, 0, 30, -20, -35),
                key(0.6F, -0.35F, -0.28F, -0.20F, -60, 30, 30),
                key(0.8F, -0.20F, -0.16F, -0.10F, -35, 18, 18),
                rest(1)),
            // a wide swing across
            new Clip(
                10,
                rest(0),
                key(0.3F, 0.20F, 0.02F, 0.05F, 0, -40, -60),
                key(0.6F, -0.45F, -0.05F, -0.25F, -15, 55, -60),
                key(0.8F, -0.25F, -0.03F, -0.12F, -8, 30, -30),
                rest(1)) };

        ATTACKS[ItemKind.PICKAXE.ordinal()] = new Clip[] {
            new Clip(
                8,
                rest(0),
                key(0.35F, 0, 0.20F, 0.06F, 40, 0, -8),
                key(0.6F, -0.08F, -0.24F, -0.22F, -60, 0, 8),
                key(0.8F, -0.05F, -0.15F, -0.12F, -35, 0, 5),
                rest(1)),
            new Clip(
                8,
                rest(0),
                key(0.3F, 0.12F, 0.15F, 0, 28, -18, -28),
                key(0.6F, -0.28F, -0.22F, -0.18F, -52, 26, 24),
                key(0.8F, -0.16F, -0.12F, -0.08F, -30, 15, 14),
                rest(1)),
            // a short jab down and forward
            new Clip(
                7,
                rest(0),
                key(0.3F, 0.02F, 0.08F, 0.12F, 18, 0, 0),
                key(0.55F, -0.06F, -0.18F, -0.40F, -42, 4, 4),
                key(0.8F, -0.03F, -0.08F, -0.18F, -20, 2, 2),
                rest(1)) };

        ATTACKS[ItemKind.SHOVEL.ordinal()] = new Clip[] {
            // a scoop: down and forward, then the blade lifts
            new Clip(
                8,
                rest(0),
                key(0.35F, 0, 0.10F, 0.10F, 30, 0, 0),
                key(0.6F, -0.05F, -0.25F, -0.35F, -45, 0, 0),
                key(0.8F, -0.03F, -0.05F, -0.20F, 20, 0, 0),
                rest(1)),
            // a scoop from the side
            new Clip(
                8,
                rest(0),
                key(0.3F, 0.14F, 0.06F, 0.05F, 20, -15, -30),
                key(0.6F, -0.25F, -0.20F, -0.30F, -40, 20, 25),
                key(0.8F, -0.12F, -0.04F, -0.15F, 15, 10, 12),
                rest(1)),
            new Clip(
                7,
                rest(0),
                key(0.3F, 0.04F, 0.04F, 0.20F, 10, 0, 0),
                key(0.55F, -0.08F, -0.06F, -0.50F, -30, 0, 0),
                key(0.8F, -0.04F, -0.03F, -0.22F, -14, 0, 0),
                rest(1)) };

        ATTACKS[ItemKind.HOE.ordinal()] = new Clip[] {
            // a pull toward the player
            new Clip(
                8,
                rest(0),
                key(0.3F, 0, 0.15F, -0.20F, -30, 0, 0),
                key(0.6F, 0, -0.20F, 0.15F, 35, 0, 0),
                key(0.8F, 0, -0.10F, 0.08F, 18, 0, 0),
                rest(1)),
            // a sweep across
            new Clip(
                8,
                rest(0),
                key(0.3F, 0.18F, 0.02F, 0, 0, -30, -40),
                key(0.6F, -0.38F, -0.08F, -0.20F, -20, 45, 30),
                key(0.8F, -0.20F, -0.04F, -0.10F, -10, 25, 15),
                rest(1)),
            new Clip(
                8,
                rest(0),
                key(0.35F, 0, 0.20F, 0.05F, 40, 0, -6),
                key(0.6F, -0.06F, -0.24F, -0.20F, -55, 0, 6),
                key(0.8F, -0.03F, -0.14F, -0.10F, -30, 0, 3),
                rest(1)) };

        ATTACKS[ItemKind.BLOCK.ordinal()] = new Clip[] {
            // a push forward, as setting the block down
            new Clip(
                6,
                rest(0),
                key(0.4F, -0.12F, 0.04F, -0.30F, -20, 10, 0),
                key(0.7F, -0.06F, 0.02F, -0.14F, -10, 5, 0),
                rest(1)),
            new Clip(
                6,
                rest(0),
                key(0.4F, -0.16F, -0.04F, -0.26F, -10, 18, 12),
                key(0.7F, -0.08F, -0.02F, -0.12F, -5, 9, 6),
                rest(1)),
            new Clip(
                6,
                rest(0),
                key(0.4F, -0.08F, 0.08F, -0.32F, -28, 4, -8),
                key(0.7F, -0.04F, 0.04F, -0.15F, -14, 2, -4),
                rest(1)) };

        ATTACKS[ItemKind.OTHER.ordinal()] = new Clip[] {
            new Clip(
                7,
                rest(0),
                key(0.25F, 0.07F, 0.08F, 0.04F, 18, -7, -18),
                key(0.55F, -0.30F, -0.12F, -0.20F, -40, 25, 28),
                key(0.75F, -0.20F, -0.14F, -0.10F, -28, 18, 20),
                rest(1)),
            new Clip(
                7,
                rest(0),
                key(0.25F, -0.14F, -0.08F, 0, -14, 18, 24),
                key(0.55F, 0.16F, 0.12F, -0.20F, 8, -28, -32),
                key(0.75F, 0.10F, 0.07F, -0.10F, 4, -18, -20),
                rest(1)),
            new Clip(
                7,
                rest(0),
                key(0.3F, 0.04F, 0.02F, 0.16F, 8, 4, 0),
                key(0.55F, -0.10F, 0.04F, -0.42F, -16, 6, 4),
                key(0.8F, -0.05F, 0.02F, -0.18F, -8, 3, 2),
                rest(1)) };
    }

    /** One stroke of digging, for every kind: from a raised pose down and back up to it, again and again. */
    static final Clip[] MINING = new Clip[ItemKind.values().length];

    static {
        Clip chop = new Clip(
            6,
            key(0, 0, 0.15F, 0.05F, 35, 0, -6),
            key(0.45F, -0.06F, -0.20F, -0.25F, -50, 0, 6),
            key(0.6F, -0.05F, -0.15F, -0.20F, -40, 0, 5),
            key(1, 0, 0.15F, 0.05F, 35, 0, -6));
        Clip dig = new Clip(
            6,
            key(0, 0, 0.08F, 0.12F, 25, 0, 0),
            key(0.45F, -0.04F, -0.20F, -0.30F, -38, 0, 0),
            key(0.65F, -0.03F, -0.08F, -0.20F, 15, 0, 0),
            key(1, 0, 0.08F, 0.12F, 25, 0, 0));
        Clip scrape = new Clip(
            5,
            key(0, 0.04F, 0.04F, 0.06F, 10, -4, -6),
            key(0.5F, -0.14F, -0.06F, -0.30F, -22, 10, 10),
            key(1, 0.04F, 0.04F, 0.06F, 10, -4, -6));
        for (ItemKind kind : ItemKind.values()) MINING[kind.ordinal()] = scrape;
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

    /** Looking at the held item: it comes before the eyes and turns one way, the other and up. */
    static final Clip INSPECT = new Clip(
        40,
        rest(0),
        key(0.15F, -0.30F, 0.12F, 0.12F, 10, 40, 15),
        key(0.4F, -0.32F, 0.14F, 0.10F, 5, -40, -10),
        key(0.65F, -0.28F, 0.16F, 0.10F, 35, 20, 30),
        key(0.85F, -0.25F, 0.10F, 0.10F, 10, 30, 10),
        rest(1));
}
