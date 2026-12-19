import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

// SAT -> 3-SAT -> independent set -> vertex cover -> clique, then a clique solver, then every
// answer mapped back through each step and checked against the ORIGINAL formula.
// Literals are +v / -v. Graphs are bitmasks (at most 63 vertices).
public class ReductionChain {
    static boolean satisfies(List<int[]> clauses, boolean[] value) {
        for (int[] c : clauses) {
            boolean ok = false;
            for (int l : c) ok |= (l > 0) == value[Math.abs(l)];
            if (!ok) return false;
        }
        return true;
    }

    static boolean bruteForceSat(List<int[]> clauses, int vars) {
        for (int m = 0; m < (1 << vars); m++) {
            boolean[] value = new boolean[vars + 1];
            for (int v = 1; v <= vars; v++) value[v] = (m >> (v - 1) & 1) == 1;
            if (satisfies(clauses, value)) return true;
        }
        return false;
    }

    // Step 1: SAT -> 3-SAT. Returns the clauses and the new variable count.
    record ThreeSat(List<int[]> clauses, int vars) {}

    static ThreeSat toThreeSat(List<int[]> clauses, int vars) {
        List<int[]> out = new ArrayList<>();
        int next = vars;
        for (int[] c : clauses) {
            switch (c.length) {
                case 1 -> out.add(new int[] {c[0], c[0], c[0]});
                case 2 -> out.add(new int[] {c[0], c[1], c[1]});
                case 3 -> out.add(c);
                default -> {
                    out.add(new int[] {c[0], c[1], ++next});
                    for (int i = 2; i < c.length - 2; i++) { out.add(new int[] {-next, c[i], next + 1}); next++; }
                    out.add(new int[] {-next, c[c.length - 2], c[c.length - 1]});
                }
            }
        }
        return new ThreeSat(out, next);
    }

    static int[] literals(List<int[]> clauses) {
        int[] lits = new int[3 * clauses.size()];
        for (int c = 0; c < clauses.size(); c++) for (int p = 0; p < 3; p++) lits[3 * c + p] = clauses.get(c)[p];
        return lits;
    }

    // Step 2: 3-SAT -> independent set (G, k = #clauses).
    static long[] threeSatToIs(List<int[]> clauses) {
        int[] lits = literals(clauses);
        long[] adj = new long[lits.length];
        for (int a = 0; a < lits.length; a++)
            for (int b = 0; b < lits.length; b++)
                if (a != b && (a / 3 == b / 3 || lits[a] == -lits[b])) adj[a] |= 1L << b;
        return adj;
    }

    // Steps 3 and 4: independent set (G, k) -> vertex cover (G, n - k) -> clique (complement of G, n - (n - k)).
    static long[] complement(long[] adj) {
        long all = (1L << adj.length) - 1;
        long[] c = new long[adj.length];
        for (int v = 0; v < adj.length; v++) c[v] = all & ~adj[v] & ~(1L << v);
        return c;
    }

    // The solver only ever sees the final clique instance. Search with a bound: a clique holds at most one
    // vertex from each independent set, so a greedy split of the candidates into independent sets caps it.
    static int colourBound(long[] adj, long cand) {
        long rest = cand;
        int count = 0;
        while (rest != 0) {
            long others = rest, cls = 0;
            while (others != 0) {
                int u = Long.numberOfTrailingZeros(others);
                cls |= 1L << u;
                others &= ~adj[u] & ~(1L << u);
            }
            rest &= ~cls; count++;
        }
        return count;
    }

    static Long findClique(long[] adj, long cand, long chosen, int need) {
        if (need == 0) return chosen;
        if (colourBound(adj, cand) < need) return null;
        long bit = Long.lowestOneBit(cand);
        int v = Long.numberOfTrailingZeros(cand);
        Long with = findClique(adj, cand & adj[v], chosen | bit, need - 1);
        return with != null ? with : findClique(adj, cand & ~bit, chosen, need);
    }

    public static void main(String[] args) {
        Random rnd = new Random(2034);
        int sat = 0, agree = 0, mappedBack = 0, largest = 0;
        for (int t = 0; t < 200; t++) {
            int vars = 5;
            List<int[]> original = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                int[] c = new int[1 + rnd.nextInt(5)];
                for (int p = 0; p < c.length; p++) c[p] = (1 + rnd.nextInt(vars)) * (rnd.nextBoolean() ? 1 : -1);
                original.add(c);
            }
            ThreeSat three = toThreeSat(original, vars);
            long[] g = threeSatToIs(three.clauses());
            int n = g.length;
            int kIs = three.clauses().size();
            int kVc = n - kIs;                                    // vertex cover instance: (g, kVc)
            long[] h = complement(g);
            int kClique = n - kVc;                                // clique instance: (h, kClique)
            largest = Math.max(largest, n);
            if (t == 0) {
                System.out.println("first formula: " + original.size() + " clauses over " + vars + " variables");
                System.out.println("  -> 3-SAT: " + three.clauses().size() + " clauses over " + three.vars() + " variables");
                System.out.println("  -> independent set: " + n + " vertices, k = " + kIs);
                System.out.println("  -> vertex cover: the same graph, k = " + kVc);
                System.out.println("  -> clique: the complement graph, k = " + kClique);
            }
            boolean truth = bruteForceSat(original, vars);
            long all = (1L << n) - 1;
            Long clique = findClique(h, all, 0L, kClique);
            if (truth) sat++;
            if (truth == (clique != null)) agree++;
            if (clique != null) {
                long cover = all & ~clique;                       // clique in h -> vertex cover of g
                long independent = all & ~cover;                  // vertex cover of g -> independent set of g
                int[] lits = literals(three.clauses());
                boolean[] value = new boolean[three.vars() + 1];  // independent set -> 3-SAT assignment
                for (int a = 0; a < n; a++) if ((independent >> a & 1L) == 1L && lits[a] > 0) value[lits[a]] = true;
                if (satisfies(three.clauses(), value) && satisfies(original, Arrays.copyOf(value, vars + 1))) mappedBack++;   // drop the y's
            }
        }
        System.out.println("200 random formulas (5 variables, 6 clauses of length 1-5):");
        System.out.println("  satisfiable by brute force: " + sat);
        System.out.println("  clique of size k found exactly when satisfiable: " + agree + " of 200");
        System.out.println("  cliques that map back to assignments satisfying the original: " + mappedBack + " of " + sat);
        System.out.println("  largest graph built: " + largest + " vertices");
    }
}
