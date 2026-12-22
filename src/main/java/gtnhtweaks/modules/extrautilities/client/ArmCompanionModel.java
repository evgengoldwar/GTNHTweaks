package gtnhtweaks.modules.extrautilities.client;

/** A companion that in first person is drawn in place of the arm of the player, as the hands of the Terminator are. */
public interface ArmCompanionModel extends CompanionModel {

    /**
     * Draws it in the space of the right arm of the player model after its postRender, where +y goes from the shoulder
     * down to the fist, at the size of that arm.
     */
    void renderAsArm(double time, int seed, Mood mood);
}
