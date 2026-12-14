// 2-D prefix sums (any rectangle's sum in O(1)) and difference arrays (any range add in O(1)).
import java.util.*;

public class Grid {
    static final class RectSum {
        private final long[][] p;                            // p[r][c] = sum of rows 0 until r, cols 0 until c
        RectSum(int[][] grid) {
            int rows = grid.length, cols = rows == 0 ? 0 : grid[0].length;
            p = new long[rows + 1][cols + 1];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    p[r + 1][c + 1] = grid[r][c] + p[r][c + 1] + p[r + 1][c] - p[r][c];   // the overlap was added twice
        }
        // Sum of rows r1 until r2 and columns c1 until c2: half-open, like L50's pre[to] - pre[from].
        long sum(int r1, int c1, int r2, int c2) { return p[r2][c2] - p[r1][c2] - p[r2][c1] + p[r1][c1]; }
    }

    // Add v to every a[i] with i in [from, to), for many {from, to, v}, then read the array once.
    static long[] rangeAdds(int n, List<int[]> adds) {
        long[] d = new long[n + 1];                          // d[i] = a[i] - a[i - 1]
        for (int[] add : adds) { d[add[0]] += add[2]; d[add[1]] -= add[2]; }   // O(1) per range
        long[] a = new long[n];
        long run = 0;
        for (int i = 0; i < n; i++) { run += d[i]; a[i] = run; }   // a prefix sum undoes the differences
        return a;
    }

    static long bruteSum(int[][] g, int r1, int c1, int r2, int c2) {
        long s = 0;
        for (int r = r1; r < r2; r++) for (int c = c1; c < c2; c++) s += g[r][c];
        return s;
    }

    public static void main(String[] args) {
        int[][] g = {{3, 0, 1, 4}, {5, 6, 3, 2}, {1, 2, 0, 1}};
        RectSum rs = new RectSum(g);
        System.out.println("rows [1, 3) x cols [1, 3): " + rs.sum(1, 1, 3, 3));   // 6 + 3 + 2 + 0
        System.out.println("whole grid: " + rs.sum(0, 0, 3, 4));

        Random rnd = new Random(4);
        for (int t = 0; t < 2000; t++) {
            int rows = rnd.nextInt(1, 8), cols = rnd.nextInt(1, 8);
            int[][] grid = new int[rows][cols];
            for (int[] row : grid) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(-9, 10);
            RectSum r = new RectSum(grid);
            int r1 = rnd.nextInt(0, rows + 1), r2 = rnd.nextInt(r1, rows + 1);
            int c1 = rnd.nextInt(0, cols + 1), c2 = rnd.nextInt(c1, cols + 1);
            if (r.sum(r1, c1, r2, c2) != bruteSum(grid, r1, c1, r2, c2)) throw new AssertionError("mismatch");
        }
        System.out.println("2,000 random rectangles agree with the brute-force sum");

        int n = 1000;                                        // deliveries per block on a 1000 x 1000 city grid
        int[][] city = new int[n][n];
        for (int[] row : city) for (int c = 0; c < n; c++) row[c] = rnd.nextInt(0, 5);
        int[][] qs = new int[1000][];
        for (int i = 0; i < qs.length; i++) {
            int a = rnd.nextInt(0, n), b = rnd.nextInt(0, n);
            qs[i] = new int[]{a, b, rnd.nextInt(a, n) + 1, rnd.nextInt(b, n) + 1};
        }
        long t0 = System.nanoTime(), s1 = 0;
        for (int[] q : qs) s1 += bruteSum(city, q[0], q[1], q[2], q[3]);
        double brute = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime();
        RectSum city2 = new RectSum(city);
        double build = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime();
        long s2 = 0;
        for (int[] q : qs) s2 += city2.sum(q[0], q[1], q[2], q[3]);
        double fast = (System.nanoTime() - t0) / 1e6;
        if (s1 != s2) throw new AssertionError();
        System.out.printf("1,000 rectangle queries on 1000 x 1000: brute %.0f ms; prefix build %.1f ms + queries %.3f ms%n", brute, build, fast);

        List<int[]> bookings = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) { int in = rnd.nextInt(0, 360); bookings.add(new int[]{in, in + rnd.nextInt(1, 6), 1}); }
        long[] occupied = rangeAdds(365, bookings);          // guests per night, check-out night excluded
        long[] naive = new long[365];
        for (int[] b : bookings) for (int d = b[0]; d < b[1]; d++) naive[d] += b[2];
        if (!Arrays.equals(occupied, naive)) throw new AssertionError();
        int busiest = 0;
        for (int d = 1; d < 365; d++) if (occupied[d] > occupied[busiest]) busiest = d;
        System.out.println("10,000 bookings: busiest night " + busiest + " with " + occupied[busiest] + " rooms (difference array == loop)");
    }
}
