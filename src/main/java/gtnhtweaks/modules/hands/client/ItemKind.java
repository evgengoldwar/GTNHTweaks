package gtnhtweaks.modules.hands.client;

import java.util.Set;

import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

/**
 * What the hand holds, for its swings: by the class of the item and by the tool classes of Forge, so the tools of
 * GregTech and other mods count as the tools they are.
 */
public enum ItemKind {

    EMPTY,
    SWORD,
    AXE,
    PICKAXE,
    SHOVEL,
    HOE,
    BLOCK,
    OTHER;

    public static ItemKind of(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return EMPTY;
        Set<String> classes;
        try {
            classes = stack.getItem()
                .getToolClasses(stack);
        } catch (RuntimeException e) {
            classes = null;
        }
        if (stack.getItem() instanceof ItemSword || has(classes, "sword")) return SWORD;
        if (stack.getItem() instanceof ItemPickaxe || has(classes, "pickaxe")) return PICKAXE;
        if (stack.getItem() instanceof ItemAxe || has(classes, "axe")) return AXE;
        if (stack.getItem() instanceof ItemSpade || has(classes, "shovel")) return SHOVEL;
        if (stack.getItem() instanceof ItemHoe || has(classes, "hoe")) return HOE;
        if (stack.getItem() instanceof ItemBlock) return BLOCK;
        return OTHER;
    }

    private static boolean has(Set<String> classes, String name) {
        return classes != null && classes.contains(name);
    }
}
