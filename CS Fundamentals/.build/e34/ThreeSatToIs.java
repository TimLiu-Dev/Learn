import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;

public class ThreeSatToIs {
    // A 3-CNF formula is a list of clauses; a literal is +v for x_v and -v for "not x_v" (v from 1).
    // The reduction: one vertex per literal occurrence (vertex 3c + p is literal p of clause c),
    // a triangle per clause, and an edge between every x_v and every -x_v. Ask for k = #clauses.
    static int[] literals(List<int[]> clauses) {
        int[] lits = new int[3 * clauses.size()];
        for (int c = 0; c < clauses.size(); c++) for (int p = 0; p < 3; p++) lits[3 * c + p] = clauses.get(c)[p];
        return lits;
    }

    static long[] reduce(List<int[]> clauses) {
        int[] lits = literals(clauses);
        long[] adj = new long[lits.length];
        for (int a = 0; a < lits.length; a++)
            for (int b = 0; b < lits.length; b++)
                if (a != b && (a / 3 == b / 3 || lits[a] == -lits[b])) adj[a] |= 1L << b;
        return adj;
    }

    // Mapping back: the chosen literals are all true (no x and -x both chosen); unmentioned variables are false.
    static boolean[] assignmentFrom(List<int[]> clauses, long set, int vars) {
        int[] lits = literals(clauses);
        boolean[] value = new boolean[vars + 1];
        for (int a = 0; a < lits.length; a++) if ((set >> a & 1L) == 1L && lits[a] > 0) value[lits[a]] = true;
        return value;
    }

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

    // Generic search for an independent set of size `need`. The bound: an independent set holds at most one
    // vertex of any clique, so a greedy split of the candidates into cliques caps what's still possible.
    static int cliqueBound(long[] adj, long cand) {
        long rest = cand;
        int count = 0;
        while (rest != 0) {
            int v = Long.numberOfTrailingZeros(rest);
            long clique = 1L << v, others = rest & adj[v];
            while (others != 0) {
                int u = Long.numberOfTrailingZeros(others);
                clique |= 1L << u;
                others &= adj[u];
            }
            rest &= ~clique; count++;
        }
        return count;
    }

    static Long findIndependent(long[] adj, long cand, long chosen, int need) {
        if (need == 0) return chosen;
        if (cliqueBound(adj, cand) < need) return null;
        int v = Long.numberOfTrailingZeros(cand);
        long bit = 1L << v;
        Long with = findIndependent(adj, cand & ~adj[v] & ~bit, chosen | bit, need - 1);
        return with != null ? with : findIndependent(adj, cand & ~bit, chosen, need);
    }

    static String show(int[] c) {
        StringJoiner j = new StringJoiner(" ∨ ", "(", ")");
        for (int l : c) j.add(l > 0 ? "x" + l : "¬x" + -l);
        return j.toString();
    }

    public static void main(String[] args) {
        List<int[]> small = List.of(new int[] {1, 2, -3}, new int[] {-1, 3, 4}, new int[] {-2, -3, -4});
        long[] g = reduce(small);
        StringJoiner f = new StringJoiner(" ∧ ");
        for (int[] c : small) f.add(show(c));
        System.out.println(f);
        int edges = 0;
        for (long m : g) edges += Long.bitCount(m);
        System.out.println("  graph: " + g.length + " vertices, " + edges / 2 + " edges, k = " + small.size());
        long set = findIndependent(g, (1L << g.length) - 1, 0L, small.size());
        int[] lits = literals(small);
        List<Integer> chosen = new ArrayList<>();
        for (int a = 0; a < g.length; a++) if ((set >> a & 1L) == 1L) chosen.add(lits[a]);
        boolean[] value = assignmentFrom(small, set, 4);
        List<Integer> bits = new ArrayList<>();
        for (int v = 1; v <= 4; v++) bits.add(value[v] ? 1 : 0);
        System.out.println("  independent set picks literals " + chosen + " -> x1..x4 = " + bits + ", satisfies: " + satisfies(small, value));

        Random rnd = new Random(36);
        int sat = 0, agree = 0, mapped = 0;
        for (int t = 0; t < 200; t++) {
            List<int[]> clauses = new ArrayList<>();
            for (int c = 0; c < 16; c++) {
                List<Integer> vs = new ArrayList<>(List.of(1, 2, 3, 4));
                Collections.shuffle(vs, rnd);
                int[] clause = new int[3];
                for (int p = 0; p < 3; p++) clause[p] = rnd.nextBoolean() ? vs.get(p) : -vs.get(p);
                clauses.add(clause);
            }
            boolean truth = bruteForceSat(clauses, 4);
            long[] adj = reduce(clauses);
            Long found = findIndependent(adj, (1L << adj.length) - 1, 0L, clauses.size());
            if (truth) sat++;
            if (truth == (found != null)) agree++;
            if (found != null && satisfies(clauses, assignmentFrom(clauses, found, 4))) mapped++;
        }
        System.out.println("200 random formulas, 4 variables, 16 clauses (48 vertices each):");
        System.out.println("  satisfiable by brute force: " + sat + ", unsatisfiable: " + (200 - sat));
        System.out.println("  independent set of size 16 exists exactly when satisfiable: " + agree + " of 200");
        System.out.println("  found sets that map back to satisfying assignments: " + mapped + " of " + sat);
    }
}
