package gtnhtweaks.modules.extrautilities;

import java.util.Locale;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import gtnhtweaks.core.TweakModule;
import gtnhtweaks.modules.extrautilities.client.HealingAxeRenderer;

/** Client side tweaks of Extra Utilities. Does nothing when it is not installed. */
public final class ExtraUtilitiesModule extends TweakModule {

    public static final ExtraUtilitiesModule INSTANCE = new ExtraUtilitiesModule();

    private static final String CATEGORY_HEALING_AXE = "healingAxe";

    /** What the Healing Axe is drawn as. */
    public enum Companion {
        /** A clay pot with a living plant. */
        PLANT,
        /** A glass tank with a goldfish. */
        AQUARIUM,
        /** A slime in a glass jar. */
        SLIME,
        /** An iron lantern with a fire spirit, hanging from the hand. */
        LANTERN,
        /** A peashooter in the clay pot, shooting peas. */
        PEASHOOTER,
        /** A sunflower in the clay pot, making suns. */
        SUNFLOWER,
        /** The steel hand of a robot from the future with a cigarette, lighting it now and then. */
        TERMINATOR_OLD,
        /** The same hand smoking each cigarette down and loading a new one from the magazine in it. */
        TERMINATOR_NEW
    }

    public static Companion companion = Companion.PLANT;
    public static boolean inHand = true;
    public static boolean holdingArm = true;
    public static boolean moods = true;
    public static boolean breathSmoke = true;
    public static boolean inInventory = true;
    public static boolean onGround = true;

    private ExtraUtilitiesModule() {
        super("extrautilities", "Client side tweaks of Extra Utilities", ModuleSide.CLIENT);
    }

    @Override
    protected void loadConfig(Configuration config) {
        config.addCustomCategoryComment(
            CATEGORY_HEALING_AXE,
            "The Healing Axe drawn as a little living companion that blinks and smiles at you. Works in the off hand of "
                + "Backhand too. Where it is off, the axe is drawn as usual");
        String[] names = new String[Companion.values().length];
        for (Companion c : Companion.values()) names[c.ordinal()] = c.name();
        try {
            String name = config
                .getString(
                    "model",
                    CATEGORY_HEALING_AXE,
                    Companion.PLANT.name(),
                    "PLANT: a clay pot with a plant that sways, its leaves falling and growing again.\n"
                        + "AQUARIUM: a glass tank with a goldfish swimming round, seaweed and bubbles.\n"
                        + "SLIME: a slime in a jar, hopping about and bumping the lid.\n"
                        + "LANTERN: an iron lantern with a fire spirit in it, hanging from the hand and swinging "
                        + "as you turn and walk.\n"
                        + "PEASHOOTER: a peashooter in the clay pot, shooting a pea every few seconds.\n"
                        + "SUNFLOWER: a sunflower in the clay pot, swaying its head and making a sun now and then.\n"
                        + "TERMINATOR_OLD: the steel hand of a robot from the future with a smouldering cigarette, "
                        + "lighting it from a flame in its thumb, taking drags, knocking the ash off; "
                        + "in first person it is drawn in place of the arm of the player.\n"
                        + "TERMINATOR_NEW: the same hand, its cigarette burning down in three drags, the butt flicked "
                        + "away and a new one coming up out of the magazine in its hand; a screen on its wrist",
                    names)
                .trim()
                .toUpperCase(Locale.ROOT);
            // the one Terminator of before
            if (name.equals("TERMINATOR")) name = Companion.TERMINATOR_NEW.name();
            companion = Companion.valueOf(name);
        } catch (IllegalArgumentException e) {
            companion = Companion.PLANT;
        }
        inHand = config.getBoolean(
            "inHand",
            CATEGORY_HEALING_AXE,
            inHand,
            "In place of the axe in the hands, in first and third person, the off hand of Backhand included");
        holdingArm = config.getBoolean(
            "holdingArm",
            CATEGORY_HEALING_AXE,
            holdingArm,
            "In first person the arm of the player holds it, the arm vanilla draws for an empty hand, instead of it "
                + "floating in the air. The left arm in the off hand of Backhand. The lantern hangs from its hand");
        moods = config.getBoolean(
            "moods",
            CATEGORY_HEALING_AXE,
            moods,
            "It feels where it is: it sleeps at night, reacts to the rain falling on it and to hot biomes and the "
                + "Nether");
        breathSmoke = config.getBoolean(
            "breathSmoke",
            CATEGORY_HEALING_AXE,
            breathSmoke,
            "TERMINATOR_OLD and TERMINATOR_NEW: in first person, the puffs of smoke breathed out before your eyes after "
                + "a drag. The thin smoke off the cigarette stays");
        inInventory = config.getBoolean("inInventory", CATEGORY_HEALING_AXE, inInventory, "In the inventory slots");
        onGround = config.getBoolean("onGround", CATEGORY_HEALING_AXE, onGround, "When the axe lies on the ground");
    }

    /** The smoke breathed out is a setting of the Terminator hands only, so it is shown only while one is chosen. */
    @Override
    public boolean showInSettings(String category, String key) {
        return !"breathSmoke".equals(key) || companion == Companion.TERMINATOR_OLD
            || companion == Companion.TERMINATOR_NEW;
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        if (Loader.isModLoaded("ExtraUtilities")) HealingAxeRenderer.register();
    }
}
