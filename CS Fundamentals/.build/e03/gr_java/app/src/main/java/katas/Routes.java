package katas;

import java.util.*;

public final class Routes {
    private Routes() { }

    public record Edge(int from, int to, int weight) { }

    public record GridRoute(int dist, int expanded) { }

    // Lazy Dijkstra from L49: distances from source, null where there's no route. Weights must be >= 0.
    public static List<Integer> dijkstra(int n, List<Edge> edges, int source) {
        for (Edge e : edges) if (e.weight() < 0) throw new IllegalArgumentException("Dijkstra needs non-negative weights");
        List<List<Edge>> out = new ArrayList<>();
        for (int v = 0; v < n; v++) out.add(new ArrayList<>());
        for (Edge e : edges) out.get(e.from()).add(e);
        Integer[] dist = new Integer[n];
        boolean[] settled = new boolean[n];
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        dist[source] = 0;
        pq.add(new int[] {0, source});
        while (!pq.isEmpty()) {
            int[] top = pq.poll();
            int d = top[0], v = top[1];
            if (settled[v]) continue;
            settled[v] = true;
            for (Edge e : out.get(v))
                if (dist[e.to()] == null || d + e.weight() < dist[e.to()]) {
                    dist[e.to()] = d + e.weight();
                    pq.add(new int[] {d + e.weight(), e.to()});
                }
        }
        return Arrays.asList(dist);
    }

    // Floyd–Warshall: every pair at once. Negative edges are fine; a negative cycle is rejected.
    public static List<List<Integer>> allPairs(int n, List<Edge> edges) {
        Integer[][] d = new Integer[n][n];
        for (int i = 0; i < n; i++) d[i][i] = 0;
        for (Edge e : edges)
            if (d[e.from()][e.to()] == null || e.weight() < d[e.from()][e.to()]) d[e.from()][e.to()] = e.weight();
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++) {
                if (d[i][k] == null) continue;
                for (int j = 0; j < n; j++)
                    if (d[k][j] != null && (d[i][j] == null || d[i][k] + d[k][j] < d[i][j])) d[i][j] = d[i][k] + d[k][j];
            }
        for (int i = 0; i < n; i++)
            if (d[i][i] < 0) throw new IllegalArgumentException("negative cycle: shortest paths are undefined");
        List<List<Integer>> rows = new ArrayList<>();
        for (Integer[] row : d) rows.add(Arrays.asList(row));
        return rows;
    }

    // A* on a grid of '.' and '#', 4-way unit moves. heuristic = false turns it into Dijkstra.
    public static GridRoute gridRoute(String[] grid, int sr, int sc, int gr, int gc, boolean heuristic) {
        int rows = grid.length, cols = grid[0].length();
        int[][] g = new int[rows][cols];
        for (int[] row : g) Arrays.fill(row, Integer.MAX_VALUE);
        boolean[][] done = new boolean[rows][cols];
        int expanded = 0;
        PriorityQueue<int[]> pq = new PriorityQueue<>(
            Comparator.<int[]>comparingInt(e -> e[0]).thenComparingInt(e -> e[1]));   // {f, h, row, col}
        int h0 = heuristic ? Math.abs(sr - gr) + Math.abs(sc - gc) : 0;
        g[sr][sc] = 0;
        pq.add(new int[] {h0, h0, sr, sc});
        while (!pq.isEmpty()) {
            int[] e = pq.poll();
            int r = e[2], c = e[3];
            if (done[r][c]) continue;
            done[r][c] = true;
            expanded++;
            if (r == gr && c == gc) return new GridRoute(g[r][c], expanded);
            for (int[] m : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                int nr = r + m[0], nc = c + m[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || grid[nr].charAt(nc) == '#') continue;
                if (g[r][c] + 1 < g[nr][nc]) {
                    g[nr][nc] = g[r][c] + 1;
                    int h = heuristic ? Math.abs(nr - gr) + Math.abs(nc - gc) : 0;
                    pq.add(new int[] {g[nr][nc] + h, h, nr, nc});
                }
            }
        }
        return null;
    }
}
