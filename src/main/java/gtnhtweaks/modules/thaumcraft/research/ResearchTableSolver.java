package gtnhtweaks.modules.thaumcraft.research;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import gtnhtweaks.modules.thaumcraft.ThaumcraftModule;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.playerdata.PacketAspectCombinationToServer;
import thaumcraft.common.lib.network.playerdata.PacketAspectPlaceToServer;
import thaumcraft.common.lib.research.PlayerKnowledge;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.research.ResearchNoteData;
import thaumcraft.common.lib.utils.HexUtils;
import thaumcraft.common.tiles.TileResearchTable;

/**
 * Solves the research notes on a research table from the client: reads the note, the aspects of the player and the
 * ink, finds the aspects to write with {@link ResearchSolver}, and sends the same packets as writing them by hand. The
 * server checks and writes them as it does for a player; nothing of GTNHTweaks is needed there.
 */
public final class ResearchTableSolver {

    private static final int SCRIBE_TOOLS_SLOT = 0;
    private static final int NOTES_SLOT = 1;
    /** The damage of finished notes. */
    private static final int COMPLETE_NOTES = 64;

    /** The outcome, shown to the player: a line or a few, an error or not. */
    public static final class Outcome {

        public final List<String> lines = new ArrayList<>();
        public final boolean error;

        Outcome(boolean error, String... lines) {
            this.error = error;
            for (String line : lines) this.lines.add(line);
        }
    }

    private ResearchTableSolver() {}

    public static Outcome solve(EntityPlayer player, TileResearchTable table) {
        ItemStack notes = table.getStackInSlot(NOTES_SLOT);
        ResearchNoteData note = notes == null ? null : ResearchManager.getData(notes);
        if (note == null) return new Outcome(true, "Put research notes on the table");
        if (note.isComplete() || notes.getItemDamage() >= COMPLETE_NOTES) {
            return new Outcome(true, "This research is already complete");
        }
        ItemStack tools = table.getStackInSlot(SCRIBE_TOOLS_SLOT);
        int ink = tools == null ? 0 : tools.getMaxDamage() - tools.getItemDamage();
        if (ink <= 0) return new Outcome(true, "The scribing tools have no ink");

        String name = player.getCommandSenderName();
        PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
        AspectList pool = knowledge.getAspectsDiscovered(name);
        if (pool == null || pool.size() == 0) return new Outcome(true, "You know no aspects yet");

        // the aspects the player knows, as numbers for the solver
        List<Aspect> aspects = new ArrayList<>();
        Map<Aspect, Integer> index = new HashMap<>();
        for (Aspect aspect : pool.getAspects()) {
            if (aspect == null || index.containsKey(aspect)) continue;
            index.put(aspect, aspects.size());
            aspects.add(aspect);
        }
        int count = aspects.size();
        int[] stock = new int[count];
        int[][] components = new int[count][];
        List<List<Integer>> related = new ArrayList<>();
        for (int i = 0; i < count; i++) related.add(new ArrayList<>());
        for (int i = 0; i < count; i++) {
            Aspect aspect = aspects.get(i);
            stock[i] = Math.max(0, pool.getAmount(aspect));
            if (ThaumcraftModule.useBonusAspects) stock[i] += Math.max(0, table.bonusAspects.getAmount(aspect));
            Aspect[] parts = aspect.isPrimal() ? null : aspect.getComponents();
            if (parts == null || parts.length < 2) continue;
            Integer first = index.get(parts[0]), second = index.get(parts[1]);
            // linked only when both are known, as Thaumcraft checks
            if (first != null) link(related, i, first);
            if (second != null) link(related, i, second);
            if (first != null && second != null) components[i] = new int[] { first, second };
        }
        int[][] relatedArray = new int[count][];
        for (int i = 0; i < count; i++) {
            relatedArray[i] = related.get(i)
                .stream()
                .mapToInt(Integer::intValue)
                .toArray();
        }

        // the cells of the note; a written aspect the player does not know links nothing and is left out
        List<HexUtils.Hex> hexes = new ArrayList<>();
        List<Integer> written = new ArrayList<>();
        List<Boolean> research = new ArrayList<>();
        for (Map.Entry<String, HexUtils.Hex> entry : note.hexes.entrySet()) {
            ResearchManager.HexEntry hex = note.hexEntries.get(entry.getKey());
            if (hex == null) continue;
            Integer aspect = hex.aspect == null ? null : index.get(hex.aspect);
            if (hex.type == 1 && aspect == null) {
                return new Outcome(
                    true,
                    "You do not know the aspect " + (hex.aspect == null ? "?" : hex.aspect.getName())
                        + " of this research");
            }
            if (hex.type != 0 && aspect == null) continue;
            hexes.add(entry.getValue());
            written.add(hex.type == 0 ? -1 : aspect);
            research.add(hex.type == 1);
        }
        int n = hexes.size();
        int[] q = new int[n], r = new int[n], cells = new int[n];
        boolean[] researchCells = new boolean[n];
        for (int i = 0; i < n; i++) {
            q[i] = hexes.get(i).q;
            r[i] = hexes.get(i).r;
            cells[i] = written.get(i);
            researchCells[i] = research.get(i);
        }

        boolean make = ThaumcraftModule.createCompounds;
        boolean[] makeable = make ? AspectMaker.makeable(components, stock) : null;
        ResearchSolver.Solution solution = new ResearchSolver(
            new ResearchSolver.Board(q, r, cells, researchCells),
            relatedArray,
            stock,
            makeable,
            ThaumcraftModule.preferAbundant).solve();
        if (!solution.linked) return new Outcome(true, "The aspects cannot be linked: there is no room on the notes");
        if (solution.writes.isEmpty()) return new Outcome(false, "Nothing to write: the aspects are already linked");

        AspectMaker maker = new AspectMaker(components, stock, make).take(solution.used);
        if (maker.hasMissing()) {
            List<String> missing = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                if (maker.missing[i] > 0) missing.add(
                    aspects.get(i)
                        .getName() + " x"
                        + maker.missing[i]);
            }
            return new Outcome(true, "Not enough aspects. Missing: " + String.join(", ", missing));
        }
        if (solution.writes.size() > ink) {
            return new Outcome(true, "Not enough ink: " + solution.writes.size() + " aspects to write, ink for " + ink);
        }

        // the same packets as by hand: the combinations first, then the writes, the server handles them in order
        for (int[] combination : maker.combinations) {
            Aspect first = aspects.get(combination[0]), second = aspects.get(combination[1]);
            PacketHandler.INSTANCE.sendToServer(
                new PacketAspectCombinationToServer(
                    player,
                    table.xCoord,
                    table.yCoord,
                    table.zCoord,
                    first,
                    second,
                    ThaumcraftModule.useBonusAspects && table.bonusAspects.getAmount(first) > 0,
                    ThaumcraftModule.useBonusAspects && table.bonusAspects.getAmount(second) > 0,
                    true));
        }
        for (int[] write : solution.writes) {
            PacketHandler.INSTANCE.sendToServer(
                new PacketAspectPlaceToServer(
                    player,
                    (byte) q[write[0]],
                    (byte) r[write[0]],
                    table.xCoord,
                    table.yCoord,
                    table.zCoord,
                    aspects.get(write[1])));
        }
        String made = maker.combinations.isEmpty() ? "" : ", made " + maker.combinations.size();
        return new Outcome(false, "Solved: wrote " + solution.writes.size() + " aspects" + made);
    }

    private static void link(List<List<Integer>> related, int a, int b) {
        if (a == b) return;
        if (!related.get(a)
            .contains(b))
            related.get(a)
                .add(b);
        if (!related.get(b)
            .contains(a))
            related.get(b)
                .add(a);
    }
}
