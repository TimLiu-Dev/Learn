import java.util.*;

// Floyd–Warshall that also remembers routes: next[i][j] = the first hop on a best route i -> j.
public class FloydPaths {
    static final int INF = Integer.MAX_VALUE;

    public static void main(String[] args) {
        int n = 5;
        int[][] edges = {{0, 1, 4}, {0, 2, 1}, {2, 1, 2}, {1, 2, -1}, {1, 3, 1}, {2, 3, 5}, {3, 0, 2}, {4, 0, 7}};
        int[][] d = new int[n][n], next = new int[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(d[i], INF);
            Arrays.fill(next[i], -1);
            d[i][i] = 0;
            next[i][i] = i;
        }
        for (int[] e : edges) if (e[2] < d[e[0]][e[1]]) { d[e[0]][e[1]] = e[2]; next[e[0]][e[1]] = e[1]; }
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++) {
                if (d[i][k] == INF) continue;
                for (int j = 0; j < n; j++)
                    if (d[k][j] != INF && d[i][k] + d[k][j] < d[i][j]) {
                        d[i][j] = d[i][k] + d[k][j];
                        next[i][j] = next[i][k];     // going via k: start the way you'd start towards k
                    }
            }
        int[][] asks = {{4, 3}, {0, 3}, {2, 0}, {3, 4}};
        for (int[] a : asks) {
            int i = a[0], j = a[1];
            if (next[i][j] == -1) { System.out.println(i + " -> " + j + ": no route"); continue; }
            StringJoiner route = new StringJoiner(" -> ");
            for (int v = i; ; v = next[v][j]) { route.add(String.valueOf(v)); if (v == j) break; }
            System.out.println(i + " -> " + j + ": " + route + "  (cost " + d[i][j] + ")");
        }
    }
}
