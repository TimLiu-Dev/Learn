import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class ApproxLab {
    // ---------- vertex cover: take both ends of any uncovered edge (a maximal matching) ----------
    static Set<Integer> approxCover(List<int[]> edges) {
        Set<Integer> cover = new LinkedHashSet<>();
        for (int[] e : edges) if (!cover.contains(e[0]) && !cover.contains(e[1])) { cover.add(e[0]); cover.add(e[1]); }
        return cover;
    }

    static boolean covers(List<int[]> edges, int mask) {
        for (int[] e : edges) if ((mask >> e[0] & 1) == 0 && (mask >> e[1] & 1) == 0) return false;
        return true;
    }

    static int optimalCover(int n, List<int[]> edges) {
        int best = Integer.MAX_VALUE;
        for (int m = 0; m < (1 << n); m++) if (covers(edges, m)) best = Math.min(best, Integer.bitCount(m));
        return best;
    }

    // ---------- metric TSP: walk a minimum spanning tree in preorder ----------
    static double tourLength(double[][] d, List<Integer> order) {
        double sum = 0;
        for (int i = 0; i < order.size(); i++) sum += d[order.get(i)][order.get((i + 1) % order.size())];
        return sum;
    }

    static int[] parent;

    static double mst(double[][] d) {                            // Prim, O(n^2); fills parent[]
        int n = d.length;
        boolean[] inTree = new boolean[n];
        double[] best = new double[n];
        parent = new int[n];
        java.util.Arrays.fill(best, Double.MAX_VALUE);
        java.util.Arrays.fill(parent, -1);
        best[0] = 0;
        double weight = 0;
        for (int step = 0; step < n; step++) {
            int u = -1;
            for (int v = 0; v < n; v++) if (!inTree[v] && (u == -1 || best[v] < best[u])) u = v;
            inTree[u] = true; weight += best[u];
            for (int v = 0; v < n; v++) if (!inTree[v] && d[u][v] < best[v]) { best[v] = d[u][v]; parent[v] = u; }
        }
        return weight;
    }

    static void preorder(int u, List<Integer> order) {
        order.add(u);
        for (int v = 0; v < parent.length; v++) if (parent[v] == u) preorder(v, order);
    }

    static double best;

    static double optimalTour(double[][] d) {
        best = Double.MAX_VALUE;
        boolean[] used = new boolean[d.length];
        used[0] = true;
        List<Integer> path = new ArrayList<>(List.of(0));
        extend(d, path, used);
        return best;
    }

    static void extend(double[][] d, List<Integer> path, boolean[] used) {
        if (path.size() == d.length) { best = Math.min(best, tourLength(d, path)); return; }
        for (int v = 1; v < d.length; v++) if (!used[v]) {
            used[v] = true; path.add(v); extend(d, path, used); path.remove(path.size() - 1); used[v] = false;
        }
    }

    // ---------- set cover: repeatedly take the set covering the most uncovered elements ----------
    static int greedyCover(int universe, List<Set<Integer>> sets) {
        Set<Integer> left = new HashSet<>();
        for (int e = 0; e < universe; e++) left.add(e);
        int picked = 0;
        while (!left.isEmpty()) {
            Set<Integer> pick = null;
            int most = -1;
            for (Set<Integer> s : sets) {                            // first of the largest, on ties
                int count = 0;
                for (int e : s) if (left.contains(e)) count++;
                if (count > most) { most = count; pick = s; }
            }
            left.removeAll(pick); picked++;
        }
        return picked;
    }

    static int optimalSetCover(int universe, List<Set<Integer>> sets) {
        int best = Integer.MAX_VALUE;
        for (int m = 1; m < (1 << sets.size()); m++) {
            Set<Integer> union = new HashSet<>();
            for (int i = 0; i < sets.size(); i++) if ((m >> i & 1) == 1) union.addAll(sets.get(i));
            if (union.size() == universe) best = Math.min(best, Integer.bitCount(m));
        }
        return best;
    }

    // Two rows of 2^k - 1 columns; block i holds 2^(i-1) whole columns. Optimum: the 2 rows. Greedy: all k blocks.
    static List<Set<Integer>> trap(int k) {
        int cols = (1 << k) - 1;
        List<Set<Integer>> sets = new ArrayList<>();
        Set<Integer> top = new HashSet<>(), bottom = new HashSet<>();
        for (int c = 0; c < cols; c++) { top.add(c); bottom.add(cols + c); }
        sets.add(top); sets.add(bottom);
        for (int i = 1; i <= k; i++) {
            Set<Integer> block = new HashSet<>();
            for (int c = (1 << (i - 1)) - 1; c < (1 << i) - 1; c++) { block.add(c); block.add(cols + c); }
            sets.add(block);
        }
        return sets;
    }

    public static void main(String[] args) {
        Random rnd = new Random(2033);
        double worst = 0, sum = 0;
        for (int t = 0; t < 200; t++) {
            List<int[]> edges = new ArrayList<>();
            for (int u = 0; u < 10; u++) for (int v = u + 1; v < 10; v++) if (rnd.nextInt(10) < 3) edges.add(new int[] {u, v});
            Set<Integer> c = approxCover(edges);
            int mask = 0;
            for (int v : c) mask |= 1 << v;
            if (!covers(edges, mask)) throw new IllegalStateException("not a cover");
            double ratio = (double) c.size() / Math.max(1, optimalCover(10, edges));
            if (ratio > 2.0) throw new IllegalStateException("ratio " + ratio + " breaks the proof");
            worst = Math.max(worst, ratio); sum += ratio;
        }
        System.out.println(String.format("vertex cover, 200 random graphs on 10 vertices: worst ratio %.3f, mean %.3f, proven bound 2", worst, sum / 200));
        List<int[]> matching = new ArrayList<>();
        for (int i = 0; i < 5; i++) matching.add(new int[] {2 * i, 2 * i + 1});
        System.out.println("  tight case, 5 separate edges: approx " + approxCover(matching).size() + ", optimum " + optimalCover(10, matching));

        worst = 0; sum = 0;
        for (int t = 0; t < 200; t++) {
            int[][] pts = new int[8][];
            for (int i = 0; i < 8; i++) pts[i] = new int[] {rnd.nextInt(100), rnd.nextInt(100)};
            double[][] d = new double[8][8];
            for (int i = 0; i < 8; i++) for (int j = 0; j < 8; j++) d[i][j] = Math.hypot(pts[i][0] - pts[j][0], pts[i][1] - pts[j][1]);
            double tree = mst(d);
            List<Integer> order = new ArrayList<>();
            preorder(0, order);
            double opt = optimalTour(d);
            if (tree > opt + 1e-9) throw new IllegalStateException("MST longer than the optimal tour");
            double ratio = tourLength(d, order) / opt;
            if (ratio > 2.0 + 1e-9) throw new IllegalStateException("ratio " + ratio + " breaks the proof");
            worst = Math.max(worst, ratio); sum += ratio;
        }
        System.out.println(String.format("metric TSP, 200 random 8-city maps: worst ratio %.3f, mean %.3f, proven bound 2", worst, sum / 200));

        worst = 0; sum = 0;
        double bound = Math.log(12) + 1;
        for (int t = 0; t < 200; t++) {
            List<Set<Integer>> sets = new ArrayList<>();
            for (int s = 0; s < 8; s++) {
                Set<Integer> set = new LinkedHashSet<>();
                for (int e = 0; e < 12; e++) if (rnd.nextInt(10) < 3) set.add(e);
                sets.add(set);
            }
            for (int e = 0; e < 12; e++) {
                boolean covered = false;
                for (Set<Integer> s : sets) covered |= s.contains(e);
                if (!covered) sets.get(rnd.nextInt(8)).add(e);
            }
            double ratio = (double) greedyCover(12, sets) / optimalSetCover(12, sets);
            if (ratio > bound) throw new IllegalStateException("ratio " + ratio + " breaks the proof");
            worst = Math.max(worst, ratio); sum += ratio;
        }
        System.out.println(String.format("set cover, 200 random instances (12 elements, 8 sets): worst ratio %.3f, mean %.3f, proven bound ln 12 + 1 = %.3f", worst, sum / 200, bound));
        for (int k : new int[] {4, 10}) {
            List<Set<Integer>> sets = trap(k);
            int u = 2 * ((1 << k) - 1);
            System.out.println("  greedy's trap, k = " + k + " (" + u + " elements): greedy " + greedyCover(u, sets) + " sets, optimum " + optimalSetCover(u, sets));
        }
    }
}
