package katas;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import katas.Routes.Edge;
import katas.Routes.GridRoute;
import org.junit.jupiter.api.Test;

class ToolkitTest {
    private final Random rnd = new Random(3);             // seeded: every run sees the same cases

    @Test void floydWarshallAgreesWithDijkstraFromEveryVertex() {
        for (int t = 0; t < 200; t++) {
            int n = 1 + rnd.nextInt(8);
            List<Edge> edges = new ArrayList<>();
            int m = rnd.nextInt(20);
            for (int i = 0; i < m; i++) edges.add(new Edge(rnd.nextInt(n), rnd.nextInt(n), rnd.nextInt(10)));
            List<List<Integer>> all = Routes.allPairs(n, edges);
            for (int s = 0; s < n; s++) assertEquals(Routes.dijkstra(n, edges, s), all.get(s), "graph " + t + " from " + s + ": " + edges);
        }
    }

    @Test void negativeEdgesAreFine() {
        List<Edge> roads = List.of(new Edge(0, 1, 4), new Edge(0, 2, 1), new Edge(2, 1, 2), new Edge(1, 2, -1),
            new Edge(1, 3, 1), new Edge(2, 3, 5), new Edge(3, 0, 2), new Edge(4, 0, 7));
        assertEquals(List.of(7, 10, 8, 11, 0), Routes.allPairs(5, roads).get(4));
        assertEquals(Arrays.asList(3, 0, -1, 1, null), Routes.allPairs(5, roads).get(1));
    }

    @Test void aNegativeCycleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Routes.allPairs(2, List.of(new Edge(0, 1, 1), new Edge(1, 0, -2))));
    }

    @Test void aStarMatchesDijkstraOnRandomGridsAndExpandsNoMore() {
        for (int t = 0; t < 200; t++) {
            String[] grid = new String[8];
            for (int r = 0; r < 8; r++) {
                char[] row = new char[12];
                for (int c = 0; c < 12; c++) row[c] = rnd.nextInt(10) < 3 ? '#' : '.';
                grid[r] = new String(row);
            }
            int sr = rnd.nextInt(8), sc = rnd.nextInt(12), gr = rnd.nextInt(8), gc = rnd.nextInt(12);
            if (grid[sr].charAt(sc) == '#' || grid[gr].charAt(gc) == '#') continue;
            GridRoute a = Routes.gridRoute(grid, sr, sc, gr, gc, true);
            GridRoute d = Routes.gridRoute(grid, sr, sc, gr, gc, false);
            assertEquals(d == null ? null : d.dist(), a == null ? null : a.dist(), "grid " + t + " " + String.join("/", grid));
            if (a != null) assertTrue(a.expanded() <= d.expanded(), "grid " + t + ": a-star " + a.expanded() + " > dijkstra " + d.expanded());
        }
    }

    @Test void tinyFnCarries4() {
        FlowNetwork net = new FlowNetwork(6);
        int[][] pipes = {{0, 1, 2}, {0, 2, 3}, {1, 3, 3}, {1, 4, 1}, {2, 3, 1}, {2, 4, 1}, {3, 5, 2}, {4, 5, 3}};
        for (int[] p : pipes) net.add(p[0], p[1], p[2]);
        assertEquals(4, net.maxFlow(0, 5));
        assertEquals(Set.of(0, 2), net.sourceSide(0));
    }

    static int cut(int[][] cap, int n, int mask) {         // capacity leaving the set of vertices in mask
        int total = 0;
        for (int u = 0; u < n; u++)
            for (int v = 0; v < n; v++)
                if (((mask >> u) & 1) == 1 && ((mask >> v) & 1) == 0) total += cap[u][v];
        return total;
    }

    @Test void maxFlowEqualsTheBruteForceMinCut() {
        for (int t = 0; t < 200; t++) {
            int n = 2 + rnd.nextInt(5);
            int[][] cap = new int[n][n];
            FlowNetwork net = new FlowNetwork(n);
            int m = rnd.nextInt(12);
            for (int i = 0; i < m; i++) {
                int u = rnd.nextInt(n), v = rnd.nextInt(n), c = 1 + rnd.nextInt(5);
                if (u != v) { cap[u][v] += c; net.add(u, v, c); }
            }
            int best = Integer.MAX_VALUE;                     // every set holding the source (0) and not the sink is a cut
            for (int mask = 0; mask < (1 << n); mask++)
                if ((mask & 1) == 1 && ((mask >> (n - 1)) & 1) == 0) best = Math.min(best, cut(cap, n, mask));
            int flow = net.maxFlow(0, n - 1);
            assertEquals(best, flow, "network " + t);
            int side = 0;
            for (int v : net.sourceSide(0)) side |= 1 << v;
            assertEquals(flow, cut(cap, n, side), "network " + t + ": the residual cut");
        }
    }

    @Test void bensOnlyJobForcesAReshuffle() {
        Map<String, List<String>> canDo = new LinkedHashMap<>();
        canDo.put("Ana", List.of("backend", "mobile"));
        canDo.put("Ben", List.of("backend"));
        canDo.put("Chen", List.of("mobile", "data"));
        canDo.put("Dee", List.of("data", "ops"));
        assertEquals(Map.of("Ana", "mobile", "Ben", "backend", "Chen", "data", "Dee", "ops"), Assign.assign(canDo));
    }

    static int brute(List<String> people, Map<String, List<String>> canDo, Set<String> used) {
        if (people.isEmpty()) return 0;
        List<String> rest = people.subList(1, people.size());
        int best = brute(rest, canDo, used);
        for (String j : canDo.get(people.get(0)))
            if (!used.contains(j)) {
                Set<String> more = new HashSet<>(used);
                more.add(j);
                best = Math.max(best, 1 + brute(rest, canDo, more));
            }
        return best;
    }

    @Test void assignmentsAreAsBigAsBruteForceAllows() {
        for (int t = 0; t < 200; t++) {
            Map<String, List<String>> canDo = new LinkedHashMap<>();
            int people = 1 + rnd.nextInt(5);
            for (int p = 0; p < people; p++) {
                Set<String> jobs = new LinkedHashSet<>();
                int k = rnd.nextInt(3);
                for (int i = 0; i < k; i++) jobs.add("j" + rnd.nextInt(4));
                canDo.put("p" + p, List.copyOf(jobs));
            }
            Map<String, String> got = Assign.assign(canDo);
            for (var e : got.entrySet()) assertTrue(canDo.get(e.getKey()).contains(e.getValue()), "case " + t + ": " + got);
            assertEquals(got.size(), new HashSet<>(got.values()).size(), "case " + t + ": a job given twice");
            assertEquals(brute(List.copyOf(canDo.keySet()), canDo, Set.of()), got.size(), "case " + t + ": " + canDo);
        }
    }
}
