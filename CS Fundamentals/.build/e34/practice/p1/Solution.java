import java.util.HashSet;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

// Graphs are adjacency matrices: adj[u][v] is true when u–v is an edge.
public class Practice {
    // S is independent exactly when V - S touches every edge, so sizes k and n - k go together.
    static int isToVertexCover(int n, int k) { return n - k; }

    // Independent in G = pairwise non-adjacent in G = pairwise adjacent in the complement.
    static boolean[][] complement(boolean[][] adj) {
        int n = adj.length;
        boolean[][] c = new boolean[n][n];
        for (int u = 0; u < n; u++) for (int v = 0; v < n; v++) c[u][v] = u != v && !adj[u][v];
        return c;
    }

    // Every edge has an end in the cover, so no edge has both ends outside it.
    static Set<Integer> independentFromCover(int n, Set<Integer> cover) {
        Set<Integer> s = new HashSet<>();
        for (int v = 0; v < n; v++) if (!cover.contains(v)) s.add(v);
        return s;
    }

    // CHECKS
    static boolean[][] graph(int n, Random rnd) {
        boolean[][] adj = new boolean[n][n];
        for (int u = 0; u < n; u++) for (int v = u + 1; v < n; v++) if (rnd.nextInt(10) < 4) { adj[u][v] = true; adj[v][u] = true; }
        return adj;
    }

    static Set<Integer> members(int m, int n) {
        Set<Integer> s = new HashSet<>();
        for (int v = 0; v < n; v++) if ((m >> v & 1) == 1) s.add(v);
        return s;
    }

    static boolean independent(boolean[][] adj, Set<Integer> s) {
        for (int u : s) for (int v : s) if (adj[u][v]) return false;
        return true;
    }

    static boolean clique(boolean[][] adj, Set<Integer> s) {
        for (int u : s) for (int v : s) if (u != v && !adj[u][v]) return false;
        return true;
    }

    static boolean cover(boolean[][] adj, Set<Integer> s) {
        for (int u = 0; u < adj.length; u++) for (int v = 0; v < adj.length; v++) if (adj[u][v] && !s.contains(u) && !s.contains(v)) return false;
        return true;
    }

    public static void main(String[] args) {
        check("the complement is a simple graph", "ok", () -> {
            boolean[][] g = graph(6, new Random(1)), c = complement(g);
            for (int u = 0; u < 6; u++) {
                if (c[u][u]) return "vertex " + u + " is its own neighbour";
                for (int v = 0; v < 6; v++) if (u != v && (c[u][v] == g[u][v] || c[u][v] != c[v][u])) return "edge " + u + "-" + v + " is wrong";
            }
            return "ok";
        });
        check("yes stays yes and no stays no, for every k", "ok", () -> {
            Random rnd = new Random(2);
            for (int t = 0; t < 100; t++) {
                int n = 7;
                boolean[][] g = graph(n, rnd), c = complement(g);
                for (int k = 0; k <= n; k++) {
                    boolean hasIs = false, hasVc = false, hasClique = false;
                    for (int m = 0; m < (1 << n); m++) {
                        Set<Integer> s = members(m, n);
                        hasIs |= s.size() >= k && independent(g, s);
                        hasVc |= s.size() <= isToVertexCover(n, k) && cover(g, s);
                        hasClique |= s.size() >= k && clique(c, s);
                    }
                    if (hasIs != hasVc || hasIs != hasClique) return "graph " + t + ", k = " + k + ": answers differ";
                }
            }
            return "ok";
        });
        check("a cover maps back to an independent set", "ok", () -> {
            Random rnd = new Random(3);
            for (int t = 0; t < 100; t++) {
                boolean[][] g = graph(7, rnd);
                Set<Integer> smallest = null;
                for (int m = 0; m < 128; m++) { Set<Integer> s = members(m, 7); if (cover(g, s) && (smallest == null || s.size() < smallest.size())) smallest = s; }
                Set<Integer> s = independentFromCover(7, smallest);
                if (!independent(g, s) || s.size() != 7 - smallest.size()) return s + " from cover " + smallest;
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
