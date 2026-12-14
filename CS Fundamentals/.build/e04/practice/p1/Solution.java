import java.util.*;

public class Practice {
    static final class RectSum {
        private final long[][] p;                            // p[r][c] = sum of rows 0 until r, cols 0 until c
        RectSum(int[][] grid) {
            int rows = grid.length, cols = rows == 0 ? 0 : grid[0].length;
            p = new long[rows + 1][cols + 1];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    p[r + 1][c + 1] = grid[r][c] + p[r][c + 1] + p[r + 1][c] - p[r][c];   // the overlap was added twice
        }
        long sum(int r1, int c1, int r2, int c2) { return p[r2][c2] - p[r1][c2] - p[r2][c1] + p[r1][c1]; }
    }

    // CHECKS
    public static void main(String[] args) {
        int[][] g = {{3, 0, 1, 4}, {5, 6, 3, 2}, {1, 2, 0, 1}};
        check("a middle rectangle", 11L, () -> new RectSum(g).sum(1, 1, 3, 3));
        check("the whole grid", 28L, () -> new RectSum(g).sum(0, 0, 3, 4));
        check("a single cell", 3L, () -> new RectSum(g).sum(1, 2, 2, 3));
        check("an empty rectangle is 0", 0L, () -> new RectSum(g).sum(2, 1, 2, 4));
        check("big values don't overflow", 9L * Integer.MAX_VALUE, () -> {
            int[][] big = new int[3][3];
            for (int[] row : big) Arrays.fill(row, Integer.MAX_VALUE);
            return new RectSum(big).sum(0, 0, 3, 3);
        });
        check("agrees with a double loop on random grids", true, () -> {
            Random rnd = new Random(4);
            for (int t = 0; t < 300; t++) {
                int rows = 1 + rnd.nextInt(6), cols = 1 + rnd.nextInt(6);
                int[][] grid = new int[rows][cols];
                for (int[] row : grid) for (int c = 0; c < cols; c++) row[c] = rnd.nextInt(19) - 9;
                int r1 = rnd.nextInt(rows + 1), r2 = r1 + rnd.nextInt(rows + 1 - r1);
                int c1 = rnd.nextInt(cols + 1), c2 = c1 + rnd.nextInt(cols + 1 - c1);
                long expected = 0;
                for (int r = r1; r < r2; r++) for (int c = c1; c < c2; c++) expected += grid[r][c];
                if (new RectSum(grid).sum(r1, c1, r2, c2) != expected) return "rows [" + r1 + ", " + r2 + ") x cols [" + c1 + ", " + c2 + ")";
            }
            return true;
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
