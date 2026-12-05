package gtnhtweaks.mixins.late.enderio;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import gtnhtweaks.modules.enderio.PanelCounts;

/**
 * The Inventory Panel draws the count of an item, 328k and the like, in full size from the right edge of its slot:
 * four characters are wider than the slot and run over the next ones. Drawn in half size, they fit.
 */
@Pseudo
@Mixin(targets = "crazypants.enderio.machine.invpanel.GuiInventoryPanel", remap = false)
public class MixinGuiInventoryPanel_EnderIO {

    @Redirect(
        method = "drawFakeItemStack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;III)I",
            remap = true))
    private int gtnhtweaks$smallCount(FontRenderer font, String count, int x, int y, int color) {
        return PanelCounts.draw(font, count);
    }
}
