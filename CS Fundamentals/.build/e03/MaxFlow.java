import java.util.*;

// Edmonds–Karp: Ford–Fulkerson where each augmenting path is a shortest one (BFS).
// The network is algs4's tinyFN.txt: 6 vertices, 8 edges, source 0, sink 5.
public class MaxFlow {
    static final int[][] pipes = {{0, 1, 2}, {0, 2, 3}, {1, 3, 3}, {1, 4, 1}, {2, 3, 1}, {2, 4, 1}, {3, 5, 2}, {4, 5, 3}};

    static class Network {
        final int n;
        final int[][] residual;                        // capacity still usable, u -> v
        final List<Set<Integer>> adj = new ArrayList<>();   // neighbours in both directions

        Network(int n) {
            this.n = n;
            residual = new int[n][n];
            for (int i = 0; i < n; i++) adj.add(new LinkedHashSet<>());
        }

        void add(int u, int v, int cap) {
            residual[u][v] += cap;
            adj.get(u).add(v);
            adj.get(v).add(u);                         // v -> u starts at 0: room to undo later
        }

        // BFS in the residual graph; parent[v] = the vertex before v on a shortest path.
        int[] bfs(int s, int t) {
            int[] parent = new int[n];
            Arrays.fill(parent, -1);
            parent[s] = s;
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty()) {
                int u = queue.removeFirst();
                for (int v : adj.get(u))
                    if (parent[v] == -1 && residual[u][v] > 0) {
                        parent[v] = u;
                        if (v == t) return parent;
                        queue.addLast(v);
                    }
            }
            return null;                               // t unreachable: the flow is maximum
        }

        int maxFlow(int s, int t, boolean log) {
            int flow = 0;
            while (true) {
                int[] parent = bfs(s, t);
                if (parent == null) return flow;
                List<Integer> path = new ArrayList<>();
                for (int v = t; v != s; v = parent[v]) path.add(v);
                path.add(s);
                Collections.reverse(path);
                int push = Integer.MAX_VALUE;          // the bottleneck
                for (int i = 0; i + 1 < path.size(); i++) push = Math.min(push, residual[path.get(i)][path.get(i + 1)]);
                for (int i = 0; i + 1 < path.size(); i++) {
                    int u = path.get(i), v = path.get(i + 1);
                    residual[u][v] -= push;
                    residual[v][u] += push;            // allow a later path to cancel this flow
                }
                flow += push;
                if (log) {
                    StringJoiner j = new StringJoiner("->");
                    for (int v : path) j.add(String.valueOf(v));
                    System.out.println("augment " + j + "  by " + push + "  (flow " + flow + ")");
                }
            }
        }

        // After maxFlow: the vertices still reachable from s in the residual graph.
        Set<Integer> sourceSide(int s) {
            Set<Integer> seen = new LinkedHashSet<>(List.of(s));
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty()) {
                int u = queue.removeFirst();
                for (int v : adj.get(u)) if (residual[u][v] > 0 && seen.add(v)) queue.addLast(v);
            }
            return seen;
        }
    }

    public static void main(String[] args) {
        Network net = new Network(6);
        for (int[] p : pipes) net.add(p[0], p[1], p[2]);
        int flow = net.maxFlow(0, 5, true);
        Set<Integer> side = net.sourceSide(0);
        List<String> cut = new ArrayList<>();
        int capacity = 0;
        for (int[] p : pipes)
            if (side.contains(p[0]) && !side.contains(p[1])) { cut.add(p[0] + "->" + p[1] + " (" + p[2] + ")"); capacity += p[2]; }
        System.out.println("max flow: " + flow);
        System.out.println("source side of the min cut: " + new TreeSet<>(side));
        System.out.println("cut edges: " + cut + ", capacity " + capacity);
    }
}
