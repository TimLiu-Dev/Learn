public class LoopOrder {
    public static void main(String[] args) {
        int INF = 1_000_000, n = 4;
        int[][] d = new int[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) d[i][j] = i == j ? 0 : INF;
        d[0][1] = 1; d[1][3] = 1; d[3][2] = 1;          // the only route: 0 -> 1 -> 3 -> 2
        for (int i = 0; i < n; i++)                      // k moved to the innermost loop
            for (int j = 0; j < n; j++)
                for (int k = 0; k < n; k++)
                    if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j];
        System.out.println(d[0][2] >= INF ? "none" : String.valueOf(d[0][2]));
    }
}
