package gtnhtweaks.modules.enderio;

import net.minecraftforge.common.config.Configuration;

import gtnhtweaks.core.TweakModule;

/** Tweaks of EnderIO: counts of the Inventory Panel that fit their slots. */
public final class EnderIOModule extends TweakModule {

    public static final EnderIOModule INSTANCE = new EnderIOModule();

    private static final String CATEGORY_INVENTORY_PANEL = "inventoryPanel";

    public static boolean smallCounts = true;

    private EnderIOModule() {
        super("enderio", "Tweaks of EnderIO: counts of the Inventory Panel that fit their slots", ModuleSide.CLIENT);
    }

    @Override
    protected void loadConfig(Configuration config) {
        config.addCustomCategoryComment(CATEGORY_INVENTORY_PANEL, "The Inventory Panel of EnderIO");
        smallCounts = config.getBoolean(
            "smallCounts",
            CATEGORY_INVENTORY_PANEL,
            smallCounts,
            "Draw the counts of the items in half size in the corner of their slot, as Applied Energistics does, "
                + "instead of over the next slots. Changes require a game restart");
    }
}
