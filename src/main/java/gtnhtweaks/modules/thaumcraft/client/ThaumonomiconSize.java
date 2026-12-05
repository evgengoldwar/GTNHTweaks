package gtnhtweaks.modules.thaumcraft.client;

import static org.lwjgl.opengl.GL11.*;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gtnhtweaks.GTNHTweaks;
import gtnhtweaks.modules.thaumcraft.ThaumcraftModule;

/**
 * Sizes the Thaumonomicon, GuiResearchBrowser, to the screen in both directions.
 * <p>
 * TC4 Tweaks already turns every fixed size of the book into its own width and height, but makes them from one scale,
 * so the book keeps the shape of 256 by 230 and fills only the height of a wide screen. Before the book is laid out,
 * after TC4 Tweaks guessed its scale, the width and the height are set here apart. The scale is still used for the
 * picture behind the tree: it is made big enough for the picture to cover the book, so the picture keeps its shape and
 * never runs out. Everything goes through reflection: neither Thaumcraft nor TC4 Tweaks is needed to build.
 */
public final class ThaumonomiconSize {

    private static final String BROWSER = "thaumcraft.client.gui.GuiResearchBrowser";
    private static final String TC4_TWEAKS = "tc4tweak";
    private static final String TC4_TWEAKS_CONFIG = "net.glease.tc4tweak.ConfigurationHandler";
    private static final String CATEGORIES = "thaumcraft.api.research.ResearchCategories";

    /** The frame of the book and the tabs of the categories, as TC4 Tweaks draws them. */
    private static final int BORDER_WIDTH = 16, BORDER_HEIGHT = 17, TAB = 24;
    /** The part of the picture Thaumcraft shows in the original book. */
    private static final int INNER_WIDTH = 224, INNER_HEIGHT = 196;

    private Object config;
    private Field scale, width, height;
    private boolean looked;
    /** The pictures of the categories made smooth, to make blocky again when the setting is turned off. */
    private final Set<ResourceLocation> smoothed = new HashSet<>();
    private Set<ResourceLocation> pictures;

    private ThaumonomiconSize() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ThaumonomiconSize());
    }

    private static Class<?> browser;

    /** The book, or a screen of another mod made from it. */
    private static boolean isBook(GuiScreen gui) {
        if (gui == null) return false;
        if (browser == null) {
            try {
                browser = Class.forName(BROWSER, false, ThaumonomiconSize.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                browser = Void.class;
            }
        }
        return browser.isInstance(gui);
    }

    private boolean findTc4Tweaks() {
        if (!looked) {
            looked = true;
            if (Loader.isModLoaded(TC4_TWEAKS)) {
                try {
                    Class<?> handler = Class.forName(TC4_TWEAKS_CONFIG);
                    config = handler.getField("INSTANCE")
                        .get(null);
                    scale = field(handler, "browserScale");
                    width = field(handler, "browserWidth");
                    height = field(handler, "browserHeight");
                } catch (ReflectiveOperationException | RuntimeException e) {
                    GTNHTweaks.LOG
                        .warn("TC4 Tweaks is loaded but its book size was not found: the book keeps its size", e);
                    config = null;
                }
            }
        }
        return config != null;
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    /** After TC4 Tweaks, which guesses its scale first, and before it places its buttons by the size. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Pre event) {
        if (!ThaumcraftModule.biggerBook || !isBook(event.gui) || !findTc4Tweaks()) return;
        int margin = ThaumcraftModule.margin;
        // the tabs of the categories stand out on both sides, the search results of TC4 Tweaks on the right
        int bookWidth = event.gui.width - 2 * margin - 2 * TAB - 2 * ThaumcraftModule.searchAreaWidth;
        int bookHeight = event.gui.height - 2 * margin;
        bookWidth = Math.max(256, Math.min(ThaumcraftModule.maxWidth, bookWidth));
        bookHeight = Math.max(230, Math.min(ThaumcraftModule.maxHeight, bookHeight));
        float pictureScale = Math.max(
            1F,
            Math.max(
                (bookWidth - 2 * BORDER_WIDTH) / (float) INNER_WIDTH,
                (bookHeight - 2 * BORDER_HEIGHT) / (float) INNER_HEIGHT));
        try {
            scale.setFloat(config, pictureScale);
            width.setInt(config, bookWidth);
            height.setInt(config, bookHeight);
        } catch (ReflectiveOperationException | RuntimeException e) {
            GTNHTweaks.LOG.warn("Could not size the Thaumonomicon", e);
            config = null;
        }
    }

    /** The pictures of the categories are drawn enlarged: smooth, they look like a picture and not like a mosaic. */
    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (!isBook(event.gui)) return;
        if (ThaumcraftModule.smoothBackground) {
            if (pictures == null) pictures = findPictures();
            for (ResourceLocation picture : pictures) {
                if (smoothed.add(picture)) setFilter(picture, GL_LINEAR);
            }
        } else if (!smoothed.isEmpty()) {
            for (ResourceLocation picture : smoothed) setFilter(picture, GL_NEAREST);
            smoothed.clear();
        }
    }

    private static void setFilter(ResourceLocation picture, int filter) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(picture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
    }

    /** The pictures of all the categories, listed once: the categories are all there when the book is first opened. */
    private static Set<ResourceLocation> findPictures() {
        Set<ResourceLocation> pictures = new HashSet<>();
        try {
            Map<?, ?> categories = (Map<?, ?>) Class.forName(CATEGORIES)
                .getField("researchCategories")
                .get(null);
            for (Object category : categories.values()) {
                Object background = category.getClass()
                    .getField("background")
                    .get(category);
                if (background instanceof ResourceLocation) pictures.add((ResourceLocation) background);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            GTNHTweaks.LOG.debug("Could not list the pictures of the Thaumonomicon", e);
        }
        return pictures;
    }
}
