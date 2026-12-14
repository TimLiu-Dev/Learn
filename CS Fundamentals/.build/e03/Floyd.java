import java.util.*;

// Floyd–Warshall: shortest distances between every pair, negative edges allowed.
public class Floyd {
    static final int INF = Integer.MAX_VALUE;

    static int[][] floydWarshall(int n, List<int[]> edges) {
        int[][] d = new int[n][n];
        for (int i = 0; i < n; i++) { Arrays.fill(d[i], INF); d[i][i] = 0; }
        for (int[] e : edges) d[e[0]][e[1]] = Math.min(d[e[0]][e[1]], e[2]);
        for (int k = 0; k < n; k++)              // allow k as a stop-over, on top of 0..k-1
            for (int i = 0; i < n; i++) {
                if (d[i][k] == INF) continue;        // no route i -> k: nothing to improve (and no overflow)
                for (int j = 0; j < n; j++)
                    if (d[k][j] != INF && d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j];
            }
        return d;
    }

    static void show(int[][] d) {
        StringBuilder head = new StringBuilder("     ");
        for (int j = 0; j < d.length; j++) head.append(String.format("%4d", j));
        System.out.println(head);
        for (int i = 0; i < d.length; i++) {
            StringBuilder row = new StringBuilder(String.format("%4d ", i));
            for (int x : d[i]) row.append(x == INF ? "   ." : String.format("%4d", x));
            System.out.println(row);
        }
    }

    static boolean negativeCycle(int[][] d) {
        for (int i = 0; i < d.length; i++) if (d[i][i] < 0) return true;
        return false;
    }

    public static void main(String[] args) {
        List<int[]> edges = new ArrayList<>(List.of(
            new int[] {0, 1, 4}, new int[] {0, 2, 1}, new int[] {2, 1, 2}, new int[] {1, 2, -1},
            new int[] {1, 3, 1}, new int[] {2, 3, 5}, new int[] {3, 0, 2}, new int[] {4, 0, 7}));
        int[][] d = floydWarshall(5, edges);
        show(d);
        System.out.println("negative cycle: " + negativeCycle(d));

        edges.add(new int[] {3, 1, -4});          // 1 -> 3 -> 1 now costs 1 - 4 = -3
        int[][] d2 = floydWarshall(5, edges);
        System.out.println("after adding 3 -> 1 (-4):");
        List<Integer> diag = new ArrayList<>();
        for (int i = 0; i < 5; i++) diag.add(d2[i][i]);
        System.out.println("diagonal: " + diag);
        System.out.println("negative cycle: " + negativeCycle(d2));
    }
}
