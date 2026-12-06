package gtnhtweaks.modules.hands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import gtnhtweaks.core.TweakModule;
import gtnhtweaks.modules.hands.client.HandsClient;

/**
 * Animations of the hands in first person: a combo of different swings for every kind of tool, digging that winds
 * up, loops and comes back, eating and drinking, the switch of the held item, sway when walking, turning and standing,
 * a fall and a landing, a look at the held item on a key and hanging items that swing. Only drawn: nothing of the play
 * changes, and the server needs nothing.
 */
public final class HandsModule extends TweakModule {

    public static final HandsModule INSTANCE = new HandsModule();

    private static final String CATEGORY_HOLD = "hold";
    private static final String CATEGORY_SWITCHING = "switching";
    private static final String CATEGORY_ACTIONS = "actions";
    private static final String CATEGORY_SWAY = "sway";
    private static final String CATEGORY_EXTRAS = "extras";
    private static final String CATEGORY_LANTERN = "lantern";

    public static boolean upright = true;
    public static float holdPitch = -5, holdYaw = 0, holdRoll = -30;
    public static float holdX = -0.03F, holdY = 0.02F, holdZ = 0;
    public static boolean showArm = true;
    public static float armX = -0.08F, armY = 0.08F, armZ = 0;

    public static boolean itemSwitching = true;
    public static int itemSwitchSpeed = 100;
    public static int itemSwitchStrength = 100;

    public static boolean attackCombos = true;
    public static int attackStrength = 100;
    public static boolean mining = true;
    public static boolean eating = true;

    public static int walkSway = 100;
    public static int cameraSway = 100;
    public static int idleSway = 100;
    public static boolean landing = true;

    public static boolean falling = true;
    public static boolean inspect = true;
    public static boolean pendulum = true;
    /** Parts of the registry names of the items that hang from the hand and swing. */
    public static List<String> pendulumItems = new ArrayList<>();

    public static boolean offhandLantern = true;
    public static float lanternX, lanternY = -0.1F, lanternZ;
    public static float lanternSize = 0.85F;
    public static float lanternSwing = 1F;

    private HandsModule() {
        super(
            "hands",
            "Animations of the hands in first person: combos, digging, eating, switching, sway and more",
            ModuleSide.CLIENT);
    }

    /** On by default: it took over the item switching of Vanilla Tweaks, and it only changes how the hands look. */
    @Override
    public boolean isEnabledByDefault() {
        return true;
    }

    @Override
    protected void loadConfig(Configuration config) {
        config.addCustomCategoryComment(
            CATEGORY_HOLD,
            "How the hand holds the item. Offsets are in hundredths of a block, turns in degrees, around the grip");
        upright = config.getBoolean(
            "upright",
            CATEGORY_HOLD,
            upright,
            "Hold tools, weapons and other items upright in the fist instead of the slanted hold of vanilla");
        holdPitch = config.getInt("pitch", CATEGORY_HOLD, -5, -90, 90, "Tip of the upright item forward (-) or back");
        holdYaw = config.getInt("yaw", CATEGORY_HOLD, 0, -90, 90, "Turn of the upright item to the left (+) or right");
        holdRoll = config
            .getInt("roll", CATEGORY_HOLD, -30, -90, 90, "Tilt of the upright item to the left (+) or right");
        holdX = config.getInt("x", CATEGORY_HOLD, -3, -50, 50, "Shift of the upright item to the right (+)") / 100F;
        holdY = config.getInt("y", CATEGORY_HOLD, 2, -50, 50, "Shift of the upright item up (+)") / 100F;
        holdZ = config.getInt("z", CATEGORY_HOLD, 0, -50, 50, "Shift of the upright item toward the eyes (+)") / 100F;
        showArm = config.getBoolean(
            "showArm",
            CATEGORY_HOLD,
            showArm,
            "Draw the arm under a held item too, as with an empty hand, so the item is held in a visible fist");
        armX = config.getInt("armX", CATEGORY_HOLD, -8, -50, 50, "Shift of the arm under an item to the right (+)")
            / 100F;
        armY = config.getInt("armY", CATEGORY_HOLD, 8, -50, 50, "Shift of the arm under an item up (+)") / 100F;
        armZ = config.getInt("armZ", CATEGORY_HOLD, 0, -50, 50, "Shift of the arm under an item toward the eyes (+)")
            / 100F;

        config.addCustomCategoryComment(
            CATEGORY_SWITCHING,
            "Switching the held item: the old one goes down and away, the next one comes up with a small overshoot");
        itemSwitching = config.getBoolean("enabled", CATEGORY_SWITCHING, itemSwitching, "Animate switching items");
        itemSwitchSpeed = config.getInt(
            "speed",
            CATEGORY_SWITCHING,
            itemSwitchSpeed,
            50,
            200,
            "Speed of the switch in percent. 100 keeps the timing of vanilla, about 0.3 seconds");
        itemSwitchStrength = config.getInt(
            "strength",
            CATEGORY_SWITCHING,
            itemSwitchStrength,
            0,
            200,
            "How far the hand moves and turns when switching, in percent. 0 brings back the switch of vanilla");

        config.addCustomCategoryComment(CATEGORY_ACTIONS, "Hitting, digging, eating and drinking");
        attackCombos = config.getBoolean(
            "attackCombos",
            CATEGORY_ACTIONS,
            attackCombos,
            "Hits one after the other make a combo of three different swings, its own for swords, axes, pickaxes, "
                + "shovels, hoes, blocks, other items and the empty hand");
        attackStrength = config
            .getInt("attackStrength", CATEGORY_ACTIONS, attackStrength, 25, 200, "How big the swings are, in percent");
        mining = config.getBoolean(
            "mining",
            CATEGORY_ACTIONS,
            mining,
            "Digging a block winds up, swings in a loop as long as the block is dug and comes back after");
        eating = config.getBoolean(
            "eating",
            CATEGORY_ACTIONS,
            eating,
            "Eating and drinking bring the item to the mouth, chew or tilt it, and take it back");

        config.addCustomCategoryComment(CATEGORY_SWAY, "The hands move with the body, in percent; 0 turns one off");
        walkSway = config
            .getInt("walk", CATEGORY_SWAY, walkSway, 0, 200, "The hand swings with the steps, more when sprinting");
        cameraSway = config.getInt(
            "camera",
            CATEGORY_SWAY,
            cameraSway,
            0,
            200,
            "The hand lags behind a turn of the view and catches up");
        idleSway = config.getInt("idle", CATEGORY_SWAY, idleSway, 0, 200, "The hand breathes a little when standing");
        landing = config
            .getBoolean("landing", CATEGORY_SWAY, landing, "The hand dips when landing after a fall, more the deeper");

        config.addCustomCategoryComment(CATEGORY_EXTRAS, "Falling, looking at the item and hanging items");
        falling = config.getBoolean(
            "falling",
            CATEGORY_EXTRAS,
            falling,
            "The hand goes up while falling, and forward as for a dive when water is below");
        inspect = config.getBoolean(
            "inspect",
            CATEGORY_EXTRAS,
            inspect,
            "A key, I by default and changed in the controls, turns the held item before the eyes to look at it, "
                + "lowers it and brings it back");
        pendulum = config.getBoolean(
            "pendulum",
            CATEGORY_EXTRAS,
            pendulum,
            "Items that hang from the hand, such as lanterns and buckets, swing with the moves of the player");
        pendulumItems.clear();
        for (String name : config.getStringList(
            "pendulumItems",
            CATEGORY_EXTRAS,
            new String[] { "lantern", "lamp", "bucket", "cage", "jar" },
            "Parts of the registry names of the items that swing, such as lantern for minecraft:lantern")) {
            String trimmed = name.trim()
                .toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) pendulumItems.add(trimmed);
        }

        config.addCustomCategoryComment(
            CATEGORY_LANTERN,
            "The lantern of Et Futurum Requiem in the off hand of Backhand, as in Punchy!");
        offhandLantern = config.getBoolean(
            "enabled",
            CATEGORY_LANTERN,
            true,
            "The left arm comes in from the bottom left corner and the lantern hangs from the fist, swinging");
        lanternX = config.getInt("x", CATEGORY_LANTERN, 0, -50, 50, "Shift of the arm toward the left edge (+)") / 100F;
        lanternY = config.getInt("y", CATEGORY_LANTERN, -10, -50, 50, "Shift of the arm up (+)") / 100F;
        lanternZ = config.getInt("z", CATEGORY_LANTERN, 0, -50, 50, "Shift of the arm toward the eyes (+)") / 100F;
        lanternSize = config.getInt("size", CATEGORY_LANTERN, 85, 25, 200, "Size of the lantern, in percent") / 100F;
        lanternSwing = config
            .getInt("swing", CATEGORY_LANTERN, 100, 0, 300, "How far the lantern swings, in percent; 0 hangs it still")
            / 100F;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        HandsClient.register();
    }
}
