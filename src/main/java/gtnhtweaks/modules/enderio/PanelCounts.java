package gtnhtweaks.modules.enderio;

import static org.lwjgl.opengl.GL11.*;

import net.minecraft.client.gui.FontRenderer;

/** The count of an item of the Inventory Panel, drawn in half size in the bottom right corner of its slot. */
public final class PanelCounts {

    private PanelCounts() {}

    /**
     * Draws the count around the bottom right corner of the slot, where the panel translated to.
     *
     * @return what drawStringWithShadow returns, for the panel
     */
    public static int draw(FontRenderer font, String count) {
        glPushMatrix();
        glScalef(0.5F, 0.5F, 1);
        // right aligned to the edge of the slot, its bottom one pixel above the edge
        int end = font.drawStringWithShadow(count, -font.getStringWidth(count), -10, 0xFFFFFF);
        glPopMatrix();
        return end;
    }
}
