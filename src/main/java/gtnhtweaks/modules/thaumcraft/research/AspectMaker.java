package gtnhtweaks.modules.thaumcraft.research;

import java.util.ArrayList;
import java.util.List;

/**
 * What a solution takes that the player does not have: made from the aspects it is made of, when that is allowed and
 * they are there, else missing. Plain Java on numbers, as {@link ResearchSolver}.
 */
public final class AspectMaker {

    /** The aspects to combine, in order: each entry makes one aspect from two, {component, component, result}. */
    public final List<int[]> combinations = new ArrayList<>();
    /** How many of every aspect are missing in the end. */
    public final int[] missing;

    private final int[][] components;
    private final int[] stock;
    private final boolean make;

    /**
     * @param components the two aspects every aspect is made of, null for a primal one
     * @param stock      how many of every aspect the player has
     * @param make       whether missing aspects are made from their components
     */
    public AspectMaker(int[][] components, int[] stock, boolean make) {
        this.components = components;
        this.stock = stock.clone();
        this.make = make;
        missing = new int[stock.length];
    }

    /** Takes what the solution writes from the stock, making or counting as missing what is not there. */
    public AspectMaker take(int[] used) {
        for (int aspect = 0; aspect < used.length; aspect++) {
            if (used[aspect] > 0) take(aspect, used[aspect]);
        }
        return this;
    }

    public boolean hasMissing() {
        for (int count : missing) if (count > 0) return true;
        return false;
    }

    private void take(int aspect, int count) {
        int taken = Math.min(stock[aspect], count);
        stock[aspect] -= taken;
        int rest = count - taken;
        if (rest == 0) return;
        if (!make || components[aspect] == null) {
            missing[aspect] += rest;
            return;
        }
        // the components first, then the aspect from them, one combination for every one made
        take(components[aspect][0], rest);
        take(components[aspect][1], rest);
        for (int i = 0; i < rest; i++) {
            combinations.add(new int[] { components[aspect][0], components[aspect][1], aspect });
        }
    }

    /**
     * Which aspects could be made at least once from what the player has, for {@link ResearchSolver} to prefer them to
     * the ones that cannot.
     */
    public static boolean[] makeable(int[][] components, int[] stock) {
        boolean[] makeable = new boolean[stock.length];
        for (int aspect = 0; aspect < stock.length; aspect++) {
            AspectMaker maker = new AspectMaker(components, stock, true);
            int[] one = new int[stock.length];
            one[aspect] = stock[aspect] + 1;
            makeable[aspect] = components[aspect] != null && !maker.take(one)
                .hasMissing();
        }
        return makeable;
    }
}
