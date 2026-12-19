import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

// Literals: +v is x_v, -v is "not x_v". Vertex 3c + p is literal p of clause c.
public class Practice {
    static boolean[][] reduce(List<int[]> clauses) {
        int n = 3 * clauses.size();
        boolean[][] adj = new boolean[n][n];
        for (int a = 0; a < n; a++)
            for (int b = 0; b < n; b++) {
                int la = clauses.get(a / 3)[a % 3], lb = clauses.get(b / 3)[b % 3];
                adj[a][b] = a != b && (a / 3 == b / 3 || la == -lb);
            }
        return adj;
    }

    // An independent set never holds both x_v and -x_v (they're joined), so this is consistent.
    static boolean[] assignmentFrom(List<int[]> clauses, Set<Integer> chosen, int vars) {
        boolean[] value = new boolean[vars + 1];
        for (int a : chosen) {
            int lit = clauses.get(a / 3)[a % 3];
            if (lit > 0) value[lit] = true;
        }
        return value;
    }

    // CHECKS
    static boolean satisfies(List<int[]> clauses, boolean[] value) {
        for (int[] c : clauses) { boolean ok = false; for (int l : c) ok |= (l > 0) == value[Math.abs(l)]; if (!ok) return false; }
        return true;
    }

    static boolean sat(List<int[]> clauses, int vars) {
        for (int m = 0; m < (1 << vars); m++) {
            boolean[] value = new boolean[vars + 1];
            for (int v = 1; v <= vars; v++) value[v] = (m >> (v - 1) & 1) == 1;
            if (satisfies(clauses, value)) return true;
        }
        return false;
    }

    static Set<Integer> independentSetOfSize(boolean[][] adj, int k) {
        for (int m = 0; m < (1 << adj.length); m++) {
            if (Integer.bitCount(m) != k) continue;
            Set<Integer> s = new HashSet<>();
            for (int v = 0; v < adj.length; v++) if ((m >> v & 1) == 1) s.add(v);
            boolean ok = true;
            for (int u : s) for (int v : s) ok &= !adj[u][v];
            if (ok) return s;
        }
        return null;
    }

    static int edges(boolean[][] g) { int e = 0; for (boolean[] row : g) for (boolean b : row) if (b) e++; return e / 2; }

    public static void main(String[] args) {
        check("one clause is a triangle", 3, () -> edges(reduce(List.of(new int[] {1, -2, 3}))));
        check("opposite literals are joined across clauses", "true true false 8", () -> {
            boolean[][] g = reduce(List.of(new int[] {1, 2, 3}, new int[] {-1, -2, 4}));
            return (g[0][3] && g[3][0]) + " " + g[1][4] + " " + g[2][5] + " " + edges(g);
        });
        check("an unsatisfiable formula has no independent set of size m", "none", () -> {
            List<int[]> f = List.of(new int[] {1, 2, 2}, new int[] {-1, -1, -1}, new int[] {-2, -2, -2});
            return independentSetOfSize(reduce(f), 3) == null ? "none" : "found one";
        });
        check("yes and no agree with brute force, and solutions map back", "ok", () -> {
            Random rnd = new Random(4);
            for (int t = 0; t < 150; t++) {
                List<int[]> f = new ArrayList<>();
                for (int c = 0; c < 4; c++) { int[] cl = new int[3]; for (int p = 0; p < 3; p++) cl[p] = (1 + rnd.nextInt(3)) * (rnd.nextBoolean() ? 1 : -1); f.add(cl); }
                Set<Integer> found = independentSetOfSize(reduce(f), f.size());
                if (sat(f, 3) != (found != null)) return "formula " + t + ": answers differ";
                if (found != null && !satisfies(f, assignmentFrom(f, found, 3))) return "formula " + t + ": map back fails";
            }
            return "ok";
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
