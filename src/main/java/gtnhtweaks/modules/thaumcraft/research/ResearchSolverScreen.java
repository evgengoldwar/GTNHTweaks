package gtnhtweaks.modules.thaumcraft.research;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;

import gtnhtweaks.client.settings.UI;
import gtnhtweaks.common.render.GTNHTheme;
import gtnhtweaks.modules.thaumcraft.ThaumcraftModule;

/**
 * The settings of the research solver, opened by a right click on its button: a switch per setting and Done, which
 * goes back to the research table. A change is saved at once.
 */
public class ResearchSolverScreen extends GuiScreen {

    private static final int WIDTH = 300;
    private static final int ROW = 34;
    private static final int PADDING = 10;
    private static final int TITLE = 24;
    private static final int DONE_W = 80, DONE_H = 20;

    /** A switch: its key in the config, its name and what it does. */
    private static final class Option {

        final String key, name, info;

        Option(String key, String name, String info) {
            this.key = key;
            this.name = name;
            this.info = info;
        }

        boolean get() {
            switch (key) {
                case "preferAbundant":
                    return ThaumcraftModule.preferAbundant;
                case "createCompounds":
                    return ThaumcraftModule.createCompounds;
                case "useBonusAspects":
                    return ThaumcraftModule.useBonusAspects;
                default:
                    return false;
            }
        }
    }

    private static final List<Option> OPTIONS = Arrays.asList(
        new Option(
            "createCompounds",
            "Make compound aspects",
            "Make the compound aspects you have none of from the ones they are made of. Off: tell what is missing."),
        new Option(
            "preferAbundant",
            "Prefer abundant aspects",
            "Among chains of the same length, take the aspects you have more of."),
        new Option("useBonusAspects", "Use bonus aspects", "Also use the bonus aspects of the research table."));

    private final GuiScreen parent;
    private int left, top, height2;

    public ResearchSolverScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        height2 = TITLE + OPTIONS.size() * ROW + PADDING + DONE_H + PADDING;
        left = (width - WIDTH) / 2;
        top = (height - height2) / 2;
    }

    private int rowY(int i) {
        return top + TITLE + i * ROW;
    }

    private int doneX() {
        return left + (WIDTH - DONE_W) / 2;
    }

    private int doneY() {
        return top + height2 - PADDING - DONE_H;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GTNHTheme theme = UI.theme();
        UI.panel(left, top, WIDTH, height2);
        UI.text("Research solver", left + PADDING, top + 9, theme.logo);
        for (int i = 0; i < OPTIONS.size(); i++) {
            Option option = OPTIONS.get(i);
            int y = rowY(i);
            boolean hovered = UI.inside(mouseX, mouseY, left + 4, y, WIDTH - 8, ROW - 2);
            if (hovered) UI.rect(left + 4, y, WIDTH - 8, ROW - 2, 0x14FFFFFF);
            UI.toggle(left + PADDING, y + 4, option.get() ? 1 : 0, hovered);
            UI.text(option.name, left + PADDING + 30, y + 5, hovered ? theme.hoverText : theme.text);
            List<?> info = fontRendererObj.listFormattedStringToWidth(option.info, WIDTH - PADDING * 2 - 30);
            for (int line = 0; line < Math.min(2, info.size()); line++) {
                UI.text((String) info.get(line), left + PADDING + 30, y + 16 + line * 9, theme.textDim);
            }
        }
        UI.button(doneX(), doneY(), DONE_W, DONE_H, "Done", mouseX, mouseY, true);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        for (int i = 0; i < OPTIONS.size(); i++) {
            if (!UI.inside(mouseX, mouseY, left + 4, rowY(i), WIDTH - 8, ROW - 2)) continue;
            Option option = OPTIONS.get(i);
            UI.playClick();
            ThaumcraftModule.setSolverOption(option.key, !option.get());
            return;
        }
        if (UI.inside(mouseX, mouseY, doneX(), doneY(), DONE_W, DONE_H)) {
            UI.playClick();
            close();
        }
    }

    @Override
    protected void keyTyped(char c, int code) {
        if (code == Keyboard.KEY_ESCAPE || code == mc.gameSettings.keyBindInventory.getKeyCode()) close();
    }

    private void close() {
        mc.displayGuiScreen(parent);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
