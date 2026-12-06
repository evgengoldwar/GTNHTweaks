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

    private static final String CATEGORY_SWITCHING = "switching";
    private static final String CATEGORY_ACTIONS = "actions";
    private static final String CATEGORY_SWAY = "sway";
    private static final String CATEGORY_EXTRAS = "extras";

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
        walkSway = config.getInt(
            "walk",
            CATEGORY_SWAY,
            walkSway,
            0,
            200,
            "The hand swings with the steps, more when sprinting");
        cameraSway = config
            .getInt("camera", CATEGORY_SWAY, cameraSway, 0, 200, "The hand lags behind a turn of the view and catches up");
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
            "A key, I by default and changed in the controls, turns the held item before the eyes to look at it");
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
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        HandsClient.register();
    }
}
