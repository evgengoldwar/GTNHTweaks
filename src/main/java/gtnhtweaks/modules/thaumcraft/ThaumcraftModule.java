package gtnhtweaks.modules.thaumcraft;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import gtnhtweaks.core.TweakModule;
import gtnhtweaks.modules.thaumcraft.client.ThaumonomiconSize;

/** Tweaks of Thaumcraft 4: a Thaumonomicon as big as the screen allows, wider as well as taller. */
public final class ThaumcraftModule extends TweakModule {

    public static final ThaumcraftModule INSTANCE = new ThaumcraftModule();

    public static final String MOD_ID = "Thaumcraft";
    private static final String CATEGORY_THAUMONOMICON = "thaumonomicon";

    public static boolean biggerBook = true;
    public static int margin = 8;
    public static int searchAreaWidth = 110;
    public static int maxWidth = 1000;
    public static int maxHeight = 700;
    public static boolean smoothBackground = true;

    private ThaumcraftModule() {
        super("thaumcraft", "Tweaks of Thaumcraft: a bigger Thaumonomicon", ModuleSide.CLIENT);
    }

    @Override
    protected void loadConfig(Configuration config) {
        config.addCustomCategoryComment(
            CATEGORY_THAUMONOMICON,
            "The research book of Thaumcraft. The size needs TC4 Tweaks, which is in GTNH. Changes take effect the next "
                + "time the book is opened");
        biggerBook = config.getBoolean(
            "biggerBook",
            CATEGORY_THAUMONOMICON,
            biggerBook,
            "Make the book as big as the screen allows, wider as well as taller, so more of the research tree is seen "
                + "at once. TC4 Tweaks alone keeps its shape and only makes it as tall as the screen");
        margin = config
            .getInt("margin", CATEGORY_THAUMONOMICON, margin, 0, 64, "Room left around the book, in GUI pixels");
        searchAreaWidth = config.getInt(
            "searchAreaWidth",
            CATEGORY_THAUMONOMICON,
            searchAreaWidth,
            0,
            224,
            "Room left on each side of the book for the search results of TC4 Tweaks, in GUI pixels");
        maxWidth = config.getInt(
            "maxWidth",
            CATEGORY_THAUMONOMICON,
            maxWidth,
            256,
            4000,
            "Widest the book gets, in GUI pixels");
        maxHeight = config.getInt(
            "maxHeight",
            CATEGORY_THAUMONOMICON,
            maxHeight,
            230,
            4000,
            "Tallest the book gets, in GUI pixels");
        smoothBackground = config.getBoolean(
            "smoothBackground",
            CATEGORY_THAUMONOMICON,
            smoothBackground,
            "Draw the enlarged pictures behind the research tree smooth instead of in big blocky pixels");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Loader.isModLoaded(MOD_ID)) ThaumonomiconSize.register();
    }
}
