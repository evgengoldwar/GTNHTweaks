package gtnhtweaks.modules.thaumcraft.research;

import static org.lwjgl.opengl.GL11.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import gtnhtweaks.GTNHTweaks;
import gtnhtweaks.client.settings.UI;
import gtnhtweaks.modules.thaumcraft.ThaumcraftModule;
import thaumcraft.common.tiles.TileResearchTable;

/**
 * The button of the research table that solves the notes, right of the question mark of Thaumcraft Research Tweaks:
 * left click solves, right click opens {@link ResearchSolverScreen}. Added to the screen of the table through the GUI
 * events of Forge, so it works over the table of Thaumcraft Research Tweaks and over the one of Thaumcraft alike. What
 * the solver says is shown under the button for a few seconds and written in the chat.
 */
public final class ResearchSolverButton {

    /** Far from the ids used by Thaumcraft and other mods. */
    private static final int ID = 0x47545253;
    private static final int SIZE = 24;
    private static final String TWEAKS_GUI = "elan.tweaks.common.gui.ComposableContainerGui";
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        GTNHTweaks.MODID,
        "textures/gui/research_solver.png");
    private static final long MESSAGE_MS = 8000;

    private static Field guiLeft, guiTop;

    private final List<String> messages = new ArrayList<>();
    private boolean messageError;
    private long messageUntil;
    private boolean rightWasDown;

    private ResearchSolverButton() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ResearchSolverButton());
    }

    /** The research table of the screen, or null if it is no screen of one. */
    private static TileResearchTable table(GuiScreen gui) {
        if (!(gui instanceof GuiContainer)) return null;
        for (Object slot : ((GuiContainer) gui).inventorySlots.inventorySlots) {
            if (((Slot) slot).inventory instanceof TileResearchTable) return (TileResearchTable) ((Slot) slot).inventory;
        }
        return null;
    }

    private static int[] origin(GuiContainer gui) {
        if (guiLeft == null) {
            guiLeft = ReflectionHelper.findField(GuiContainer.class, "guiLeft", "field_147003_i");
            guiTop = ReflectionHelper.findField(GuiContainer.class, "guiTop", "field_147009_r");
        }
        try {
            return new int[] { guiLeft.getInt(gui), guiTop.getInt(gui) };
        } catch (IllegalAccessException e) {
            return new int[] { 0, 0 };
        }
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!ThaumcraftModule.solveButton || table(event.gui) == null) return;
        int[] origin = origin((GuiContainer) event.gui);
        // right of the question mark of Thaumcraft Research Tweaks; in the top left corner of the table of Thaumcraft
        boolean tweaks = TWEAKS_GUI.equals(
            event.gui.getClass()
                .getName());
        int x = origin[0] + (tweaks ? 137 : 5), y = origin[1] + (tweaks ? 6 : 5);
        @SuppressWarnings("unchecked")
        List<GuiButton> buttons = event.buttonList;
        buttons.add(new SolveButton(x, y));
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.button.id != ID || !(event.button instanceof SolveButton)) return;
        event.setCanceled(true);
        TileResearchTable table = table(event.gui);
        Minecraft mc = Minecraft.getMinecraft();
        if (table == null || mc.thePlayer == null) return;
        ResearchTableSolver.Outcome outcome;
        try {
            outcome = ResearchTableSolver.solve(mc.thePlayer, table);
        } catch (RuntimeException | LinkageError e) {
            GTNHTweaks.LOG.warn("Could not solve the research notes", e);
            outcome = new ResearchTableSolver.Outcome(true, "Could not solve the notes, see the log");
        }
        show(outcome);
    }

    private void show(ResearchTableSolver.Outcome outcome) {
        messages.clear();
        messages.addAll(outcome.lines);
        messageError = outcome.error;
        messageUntil = System.currentTimeMillis() + MESSAGE_MS;
        Minecraft mc = Minecraft.getMinecraft();
        EnumChatFormatting color = outcome.error ? EnumChatFormatting.RED : EnumChatFormatting.GREEN;
        for (String line : outcome.lines) {
            mc.thePlayer.addChatMessage(new ChatComponentText(color + "[Research] " + line));
        }
    }

    /** Right click is not a button click in GuiScreen: it is watched here, on the button only. */
    @SubscribeEvent
    public void onDrawPre(GuiScreenEvent.DrawScreenEvent.Pre event) {
        boolean down = Mouse.isButtonDown(1);
        boolean pressed = down && !rightWasDown;
        rightWasDown = down;
        if (!pressed) return;
        SolveButton button = solveButton(event.gui);
        if (button != null && button.isOver(event.mouseX, event.mouseY)) {
            UI.playClick();
            Minecraft.getMinecraft()
                .displayGuiScreen(new ResearchSolverScreen(event.gui));
        }
    }

    @SubscribeEvent
    public void onDrawPost(GuiScreenEvent.DrawScreenEvent.Post event) {
        SolveButton button = solveButton(event.gui);
        if (button == null) return;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        if (System.currentTimeMillis() < messageUntil && !messages.isEmpty()) {
            List<String> lines = wrap(font, messages, 220);
            drawBox(font, lines, button.xPosition, button.yPosition + SIZE + 2, messageError ? 0xFFFF7060 : 0xFF80E070);
        }
        if (button.isOver(event.mouseX, event.mouseY)) {
            List<String> tip = new ArrayList<>();
            tip.add("Solve the research notes");
            tip.add(EnumChatFormatting.GRAY + "Left click: write the aspects");
            tip.add(EnumChatFormatting.GRAY + "Right click: settings");
            drawBox(font, tip, event.mouseX + 10, event.mouseY - 10, 0xFFFFFFFF);
        }
    }

    private static SolveButton solveButton(GuiScreen gui) {
        if (gui == null) return null;
        for (Object button : buttonList(gui)) if (button instanceof SolveButton) return (SolveButton) button;
        return null;
    }

    private static Field buttonListField;

    private static List<?> buttonList(GuiScreen gui) {
        try {
            if (buttonListField == null) buttonListField = ReflectionHelper.findField(
                GuiScreen.class,
                "buttonList",
                "field_146292_n");
            return (List<?>) buttonListField.get(gui);
        } catch (IllegalAccessException | RuntimeException e) {
            return new ArrayList<>();
        }
    }

    private static List<String> wrap(FontRenderer font, List<String> lines, int width) {
        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            for (Object part : font.listFormattedStringToWidth(line, width)) wrapped.add((String) part);
        }
        return wrapped;
    }

    /** A dark box with the lines, above everything else of the screen. */
    private static void drawBox(FontRenderer font, List<String> lines, int x, int y, int color) {
        int width = 0;
        for (String line : lines) width = Math.max(width, font.getStringWidth(line));
        int height = lines.size() * 10;
        glPushMatrix();
        glTranslatef(0, 0, 400);
        glDisable(GL_LIGHTING);
        glDisable(GL_DEPTH_TEST);
        Gui.drawRect(x - 3, y - 3, x + width + 3, y + height + 1, 0xE0100010);
        Gui.drawRect(x - 3, y - 3, x + width + 3, y - 2, 0xFF5028A0);
        for (int i = 0; i < lines.size(); i++) font.drawStringWithShadow(lines.get(i), x, y + i * 10, color);
        glEnable(GL_DEPTH_TEST);
        glPopMatrix();
    }

    /** The button, drawn as the buttons of the table: a purple tile with three linked aspects in gold. */
    static final class SolveButton extends GuiButton {

        SolveButton(int x, int y) {
            super(ID, x, y, 19, 19, "");
        }

        boolean isOver(int mouseX, int mouseY) {
            return visible && mouseX >= xPosition + 2
                && mouseY >= yPosition + 2
                && mouseX < xPosition + 21
                && mouseY < yPosition + 21;
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            return enabled && isOver(mouseX, mouseY);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            mc.getTextureManager()
                .bindTexture(TEXTURE);
            glColor4f(1, 1, 1, 1);
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            // the texture holds the tile and, right of it, the tile when hovered
            float u = isOver(mouseX, mouseY) ? 0.5F : 0;
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.addVertexWithUV(xPosition, yPosition + SIZE, zLevel, u, 1);
            t.addVertexWithUV(xPosition + SIZE, yPosition + SIZE, zLevel, u + 0.5F, 1);
            t.addVertexWithUV(xPosition + SIZE, yPosition, zLevel, u + 0.5F, 0);
            t.addVertexWithUV(xPosition, yPosition, zLevel, u, 0);
            t.draw();
        }
    }
}
