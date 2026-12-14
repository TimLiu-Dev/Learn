import java.util.*;

public class Practice {
    static List<List<Integer>> out, rev;
    static boolean[] seen;
    static List<Integer> finished;
    static int[] id;
    static int count;

    static void dfs1(int v) {                    // pass 1, on the reverse graph
        seen[v] = true;
        for (int w : rev.get(v)) if (!seen[w]) dfs1(w);
        finished.add(v);                         // postorder
    }

    static void dfs2(int v) {                    // pass 2, on the original graph
        id[v] = count;
        for (int w : out.get(v)) if (id[w] == -1) dfs2(w);
    }

    // A component id for each vertex 0..n-1, numbered sinks first: an edge u -> v has id[u] >= id[v].
    static int[] strongComponents(int n, int[][] edges) {
        out = new ArrayList<>();
        rev = new ArrayList<>();
        for (int v = 0; v < n; v++) { out.add(new ArrayList<>()); rev.add(new ArrayList<>()); }
        for (int[] e : edges) { out.get(e[0]).add(e[1]); rev.get(e[1]).add(e[0]); }
        seen = new boolean[n];
        finished = new ArrayList<>();
        for (int v = 0; v < n; v++) if (!seen[v]) dfs1(v);
        id = new int[n];
        Arrays.fill(id, -1);
        count = 0;
        for (int i = finished.size() - 1; i >= 0; i--) {
            int v = finished.get(i);
            if (id[v] == -1) { dfs2(v); count++; }
        }
        return id;
    }

    // CHECKS
    static boolean[][] reaches(int n, int[][] edges) {   // the oracle: who reaches whom
        boolean[][] r = new boolean[n][n];
        for (int s = 0; s < n; s++) {
            ArrayDeque<Integer> stack = new ArrayDeque<>(List.of(s));
            r[s][s] = true;
            while (!stack.isEmpty()) {
                int u = stack.pop();
                for (int[] e : edges) if (e[0] == u && !r[s][e[1]]) { r[s][e[1]] = true; stack.push(e[1]); }
            }
        }
        return r;
    }

    public static void main(String[] args) {
        check("a three-cycle is one component", "[0, 0, 0]", () -> Arrays.toString(strongComponents(3, new int[][] {{0, 1}, {1, 2}, {2, 0}})));
        check("a chain is all singletons, numbered sinks first", "[2, 1, 0]", () -> Arrays.toString(strongComponents(3, new int[][] {{0, 1}, {1, 2}})));
        check("two cycles joined by one edge", "[1, 1, 0, 0]", () -> Arrays.toString(strongComponents(4, new int[][] {{0, 1}, {1, 0}, {2, 3}, {3, 2}, {1, 2}})));
        check("a vertex with no edges is its own component", "[1, 1, 0]", () -> Arrays.toString(strongComponents(3, new int[][] {{0, 1}, {1, 0}})));
        check("agrees with the reachability oracle on 200 random graphs", "all 200 agree", () -> {
            Random rnd = new Random(3);
            for (int t = 0; t < 200; t++) {
                int n = 1 + rnd.nextInt(7);
                int[][] edges = new int[rnd.nextInt(12)][];
                for (int i = 0; i < edges.length; i++) edges[i] = new int[] {rnd.nextInt(n), rnd.nextInt(n)};
                int[] id = strongComponents(n, edges);
                boolean[][] r = reaches(n, edges);
                for (int u = 0; u < n; u++)
                    for (int v = 0; v < n; v++)
                        if ((r[u][v] && r[v][u]) != (id[u] == id[v])) return "graph " + t + ": " + u + " and " + v;
                for (int[] e : edges) if (id[e[0]] < id[e[1]]) return "graph " + t + ": edge " + e[0] + " -> " + e[1] + " but ids " + Arrays.toString(id);
                int max = Arrays.stream(id).max().orElse(-1);
                if (Arrays.stream(id).distinct().count() != max + 1) return "graph " + t + ": ids must be 0..k-1";
            }
            return "all 200 agree";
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
