package katas;

import java.util.*;

// Edmonds–Karp max flow on a capacity matrix.
public class FlowNetwork {
    private final int n;
    private final int[][] cap, original;                 // residual and original capacities

    public FlowNetwork(int n) {
        this.n = n;
        cap = new int[n][n];
        original = new int[n][n];
    }

    public void add(int u, int v, int c) { cap[u][v] += c; original[u][v] += c; }

    public int flowOn(int u, int v) { return Math.max(0, original[u][v] - cap[u][v]); }

    public int maxFlow(int s, int t) {
        int flow = 0;
        while (true) {
            int[] parent = new int[n];
            Arrays.fill(parent, -1);
            parent[s] = s;
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty() && parent[t] == -1) {
                int u = queue.removeFirst();
                for (int v = 0; v < n; v++) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v); }
            }
            if (parent[t] == -1) return flow;
            int push = Integer.MAX_VALUE;
            for (int v = t; v != s; v = parent[v]) push = Math.min(push, cap[parent[v]][v]);
            for (int v = t; v != s; v = parent[v]) { cap[parent[v]][v] -= push; cap[v][parent[v]] += push; }
            flow += push;
        }
    }

    // After maxFlow: what s can still reach. Edges leaving this set form a minimum cut.
    public Set<Integer> sourceSide(int s) {
        Set<Integer> seen = new TreeSet<>(List.of(s));
        ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
        while (!queue.isEmpty()) {
            int u = queue.removeFirst();
            for (int v = 0; v < n; v++) if (cap[u][v] > 0 && seen.add(v)) queue.addLast(v);
        }
        return seen;
    }
}
