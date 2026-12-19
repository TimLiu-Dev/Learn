import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.IntPredicate;

public class Reductions {
    // A graph on n ≤ 30 vertices as bitmasks: adj[v] has bit u set when u–v is an edge.
    static int[] randomGraph(int n, int percent, Random rnd) {
        int[] adj = new int[n];
        for (int u = 0; u < n; u++)
            for (int v = u + 1; v < n; v++)
                if (rnd.nextInt(100) < percent) { adj[u] |= 1 << v; adj[v] |= 1 << u; }
        return adj;
    }

    static int[] complement(int[] adj) {
        int all = (1 << adj.length) - 1;
        int[] c = new int[adj.length];
        for (int v = 0; v < adj.length; v++) c[v] = all & ~adj[v] & ~(1 << v);          // no self-loops
        return c;
    }

    static List<Integer> members(int s, int n) {
        List<Integer> out = new ArrayList<>();
        for (int v = 0; v < n; v++) if ((s >> v & 1) == 1) out.add(v);
        return out;
    }

    static boolean isIndependent(int[] adj, int s) {
        for (int v : members(s, adj.length)) if ((adj[v] & s) != 0) return false;
        return true;
    }

    static boolean isClique(int[] adj, int s) {
        for (int v : members(s, adj.length)) if (((s & ~(1 << v)) & ~adj[v]) != 0) return false;
        return true;
    }

    static boolean isCover(int[] adj, int s) {
        for (int v = 0; v < adj.length; v++) if ((s >> v & 1) == 0 && (adj[v] & ~s) != 0) return false;
        return true;
    }

    // Brute force over all 2^n subsets: the slow, obviously correct oracle.
    static int best(int n, IntPredicate ok, boolean largest) {
        int b = -1;
        for (int s = 0; s < (1 << n); s++) {
            if (!ok.test(s)) continue;
            if (b == -1 || (largest ? Integer.bitCount(s) > Integer.bitCount(b) : Integer.bitCount(s) < Integer.bitCount(b))) b = s;
        }
        return b;
    }

    public static void main(String[] args) {
        int[] cycle = new int[5];
        for (int v = 0; v < 5; v++) cycle[v] = (1 << ((v + 1) % 5)) | (1 << ((v + 4) % 5));
        int i5 = best(5, s -> isIndependent(cycle, s), true);
        int c5 = best(5, s -> isCover(cycle, s), false);
        int k5 = best(5, s -> isClique(complement(cycle), s), true);
        System.out.println("5-cycle: independent " + members(i5, 5) + ", cover " + members(c5, 5) + ", clique of complement " + members(k5, 5));

        Random rnd = new Random(34);
        int sumRule = 0, cliqueRule = 0, mapsBack = 0;
        for (int t = 0; t < 200; t++) {
            int n = 9;
            int[] g = randomGraph(n, 40, rnd);
            int ind = best(n, s -> isIndependent(g, s), true);
            int vc = best(n, s -> isCover(g, s), false);
            int cq = best(n, s -> isClique(complement(g), s), true);
            if (Integer.bitCount(ind) + Integer.bitCount(vc) == n) sumRule++;
            if (Integer.bitCount(ind) == Integer.bitCount(cq)) cliqueRule++;
            int all = (1 << n) - 1;
            if (isIndependent(g, all & ~vc) && isCover(g, all & ~ind)) mapsBack++;
        }
        System.out.println("200 random graphs on 9 vertices:");
        System.out.println("  largest independent set + smallest cover = n:   " + sumRule + " of 200");
        System.out.println("  largest independent set = largest clique of G': " + cliqueRule + " of 200");
        System.out.println("  complements of solutions are solutions:         " + mapsBack + " of 200");
    }
}
