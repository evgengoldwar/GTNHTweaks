package gtnhtweaks.modules.thaumcraft.research;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Solves the hex game of a research note: links every aspect of the research by chains of written aspects, each next to
 * one it is made of or that is made of it.
 * <p>
 * Linking several points by the fewest cells is the Steiner tree problem, too slow to solve exactly for every note;
 * this grows a tree from one aspect of the research, adding each time the cheapest chain to another one, and keeps the
 * best tree over all the starting aspects. A chain costs mostly its length, so chains stay short; among chains of the
 * same length the aspects the player has more of cost less, and an aspect the player has none of costs more than a
 * longer chain without it.
 * <p>
 * Plain Java on numbers: aspects are indices, so it is tested without Thaumcraft.
 */
public final class ResearchSolver {

    private static final int[][] NEIGHBOURS = { { 1, 0 }, { 1, -1 }, { 0, -1 }, { -1, 0 }, { -1, 1 }, { 0, 1 } };

    /** One more written aspect costs this, so a shorter chain always wins over a longer one of aspects in stock. */
    static final int STEP = 1000;
    /** Most an aspect in stock adds to its step, for the one last of its kind; the more there are, the less. */
    static final int SCARCE = 400;
    /** An aspect not in stock that can be made from others in stock: worth one more step and a bit. */
    static final int MADE = 1600;
    /** An aspect neither in stock nor made: only used when no chain does without it. */
    static final int MISSING = 6000;

    /** The cells of the note. */
    public static final class Board {

        final int[] q, r;
        /** The aspect written in each cell, -1 for an empty one. */
        final int[] aspects;
        /** The cells of the aspects of the research, which must be linked. */
        final boolean[] research;
        final int[][] neighbours;

        /**
         * @param aspects  the aspect of every cell, -1 for an empty cell
         * @param research which cells hold the aspects of the research
         */
        public Board(int[] q, int[] r, int[] aspects, boolean[] research) {
            this.q = q;
            this.r = r;
            this.aspects = aspects;
            this.research = research;
            int n = q.length;
            neighbours = new int[n][];
            for (int i = 0; i < n; i++) {
                List<Integer> found = new ArrayList<>(6);
                for (int[] d : NEIGHBOURS) {
                    for (int j = 0; j < n; j++) {
                        if (q[j] == q[i] + d[0] && r[j] == r[i] + d[1]) found.add(j);
                    }
                }
                neighbours[i] = found.stream()
                    .mapToInt(Integer::intValue)
                    .toArray();
            }
        }

        int size() {
            return q.length;
        }
    }

    /** What to write, and how much of every aspect it takes. */
    public static final class Solution {

        /** Pairs of a cell and the aspect written in it, in order. */
        public final List<int[]> writes;
        /** How many of every aspect are written. */
        public final int[] used;
        /** False if some aspects of the research cannot be linked at all, for want of room. */
        public final boolean linked;
        final long cost;

        Solution(List<int[]> writes, int[] used, boolean linked, long cost) {
            this.writes = writes;
            this.used = used;
            this.linked = linked;
            this.cost = cost;
        }
    }

    private final Board board;
    private final int aspectCount;
    private final boolean[][] related;
    private final int[][] relatedList;
    private final int[] stock;
    private final boolean[] makeable;
    private final boolean preferAbundant;

    /**
     * @param related        related[a] lists the aspects a may be written next to: those it is made of and those made
     *                       of it, all known to the player
     * @param stock          how many of every aspect the player can write
     * @param makeable       which aspects may be made from others when there are none, null for none
     * @param preferAbundant whether, among chains of the same length, the aspects there are more of are taken
     */
    public ResearchSolver(Board board, int[][] related, int[] stock, boolean[] makeable, boolean preferAbundant) {
        this.board = board;
        this.aspectCount = related.length;
        this.relatedList = related;
        this.related = new boolean[aspectCount][aspectCount];
        for (int a = 0; a < aspectCount; a++) {
            for (int b : related[a]) {
                this.related[a][b] = true;
                this.related[b][a] = true;
            }
        }
        this.stock = stock;
        this.makeable = makeable;
        this.preferAbundant = preferAbundant;
    }

    /** The best solution over all the aspects of the research as the start of the tree. */
    public Solution solve() {
        Solution best = null;
        for (int start = 0; start < board.size(); start++) {
            if (!board.research[start] || board.aspects[start] < 0) continue;
            Solution solution = solveFrom(start);
            if (best == null || better(solution, best)) best = solution;
        }
        return best != null ? best : new Solution(new ArrayList<>(), new int[aspectCount], true, 0);
    }

    private static boolean better(Solution a, Solution b) {
        if (a.linked != b.linked) return a.linked;
        return a.cost < b.cost;
    }

    private Solution solveFrom(int start) {
        int n = board.size();
        int[] aspects = board.aspects.clone();
        int[] used = new int[aspectCount];
        List<int[]> writes = new ArrayList<>();
        long cost = 0;
        while (true) {
            int[] group = groups(aspects);
            if (linkedAll(group)) return new Solution(writes, used, true, cost);
            int[] chain = cheapestChain(aspects, group, group[start], used);
            if (chain == null) return new Solution(writes, used, false, cost);
            // the chain, from the tree outward: pairs of cell and aspect
            for (int i = 0; i < chain.length; i += 2) {
                int cell = chain[i], aspect = chain[i + 1];
                cost += weight(aspect, used);
                aspects[cell] = aspect;
                used[aspect]++;
                writes.add(new int[] { cell, aspect });
            }
            if (writes.size() > n) return new Solution(writes, used, false, cost);
        }
    }

    /** The groups of written cells linked to each other: the group of every cell, -1 for an empty one. */
    private int[] groups(int[] aspects) {
        int n = board.size();
        int[] group = new int[n];
        Arrays.fill(group, -1);
        int next = 0;
        int[] stack = new int[n];
        for (int i = 0; i < n; i++) {
            if (aspects[i] < 0 || group[i] >= 0) continue;
            int top = 0;
            stack[top++] = i;
            group[i] = next;
            while (top > 0) {
                int cell = stack[--top];
                for (int other : board.neighbours[cell]) {
                    if (aspects[other] < 0 || group[other] >= 0 || !related[aspects[cell]][aspects[other]]) continue;
                    group[other] = next;
                    stack[top++] = other;
                }
            }
            next++;
        }
        return group;
    }

    private boolean linkedAll(int[] group) {
        int first = -1;
        for (int i = 0; i < board.size(); i++) {
            if (!board.research[i]) continue;
            if (first < 0) first = group[i];
            else if (group[i] != first) return false;
        }
        return true;
    }

    /** Whether the group holds an aspect of the research. */
    private boolean hasResearch(int[] group, int id) {
        for (int i = 0; i < board.size(); i++) if (board.research[i] && group[i] == id) return true;
        return false;
    }

    /**
     * The cheapest chain of empty cells from the tree to another group with an aspect of the research, by Dijkstra
     * over pairs of a cell and the aspect it would hold; null if there is none.
     *
     * @return pairs of cell and aspect, from the tree outward
     */
    private int[] cheapestChain(int[] aspects, int[] group, int tree, int[] used) {
        int n = board.size();
        int states = n * aspectCount;
        long[] dist = new long[states];
        int[] parent = new int[states];
        Arrays.fill(dist, Long.MAX_VALUE);
        Arrays.fill(parent, -1);
        PriorityQueue<long[]> queue = new PriorityQueue<>((x, y) -> Long.compare(x[0], y[0]));
        boolean[] target = new boolean[n];
        for (int i = 0; i < n; i++) {
            target[i] = aspects[i] >= 0 && group[i] != tree && hasResearch(group, group[i]);
        }

        for (int cell = 0; cell < n; cell++) {
            if (aspects[cell] < 0 || group[cell] != tree) continue;
            for (int next : board.neighbours[cell]) {
                if (aspects[next] >= 0) continue;
                for (int aspect : relatedList[aspects[cell]]) {
                    relax(queue, dist, parent, next * aspectCount + aspect, weight(aspect, used), -1);
                }
            }
        }

        while (!queue.isEmpty()) {
            long[] top = queue.poll();
            int state = (int) top[1];
            if (top[0] != dist[state]) continue;
            int cell = state / aspectCount, aspect = state % aspectCount;
            for (int next : board.neighbours[cell]) {
                if (target[next] && related[aspect][aspects[next]]) return chain(parent, state);
            }
            for (int next : board.neighbours[cell]) {
                if (aspects[next] >= 0 || onChain(parent, state, next)) continue;
                for (int nextAspect : relatedList[aspect]) {
                    relax(
                        queue,
                        dist,
                        parent,
                        next * aspectCount + nextAspect,
                        top[0] + weight(nextAspect, used),
                        state);
                }
            }
        }
        return null;
    }

    private static void relax(PriorityQueue<long[]> queue, long[] dist, int[] parent, int state, long cost, int from) {
        if (cost >= dist[state]) return;
        dist[state] = cost;
        parent[state] = from;
        queue.add(new long[] { cost, state });
    }

    /** Whether the chain that ends in the state already passes the cell: a chain never crosses itself. */
    private boolean onChain(int[] parent, int state, int cell) {
        for (int s = state; s >= 0; s = parent[s]) if (s / aspectCount == cell) return true;
        return false;
    }

    private int[] chain(int[] parent, int end) {
        List<Integer> states = new ArrayList<>();
        for (int s = end; s >= 0; s = parent[s]) states.add(s);
        int[] chain = new int[states.size() * 2];
        for (int i = 0; i < states.size(); i++) {
            int state = states.get(states.size() - 1 - i);
            chain[2 * i] = state / aspectCount;
            chain[2 * i + 1] = state % aspectCount;
        }
        return chain;
    }

    /** The cost of writing one more of the aspect, after the ones the solution already writes. */
    private long weight(int aspect, int[] used) {
        int left = stock[aspect] - used[aspect];
        if (left > 0) return STEP + (preferAbundant ? Math.round(SCARCE / Math.sqrt(left)) : 0);
        if (makeable != null && makeable[aspect]) return STEP + MADE;
        return STEP + MISSING;
    }
}
