// 2-D difference array: add v to every cell of many rectangles in O(1) each,
// then one 2-D prefix-sum pass reads out the whole grid.
import java.util.*;

public class Diff2D {
    // Each add is {r1, c1, r2, c2, v}: rows r1 until r2, columns c1 until c2.
    static long[][] paint(int rows, int cols, List<int[]> adds) {
        long[][] d = new long[rows + 1][cols + 1];
        for (int[] a : adds) {                               // four corners, inclusion-exclusion in reverse
            d[a[0]][a[1]] += a[4]; d[a[0]][a[3]] -= a[4];
            d[a[2]][a[1]] -= a[4]; d[a[2]][a[3]] += a[4];
        }
        long[][] g = new long[rows][cols];
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)                   // 2-D running sum, as in RectSum
                g[r][c] = d[r][c] + (r > 0 ? g[r - 1][c] : 0) + (c > 0 ? g[r][c - 1] : 0)
                        - (r > 0 && c > 0 ? g[r - 1][c - 1] : 0);
        return g;
    }

    public static void main(String[] args) {
        long[][] g = paint(4, 5, List.of(new int[]{0, 0, 2, 3, 1}, new int[]{1, 2, 4, 5, 10}));
        for (long[] row : g) {
            StringJoiner j = new StringJoiner(" ");
            for (long x : row) j.add(String.format("%2d", x));
            System.out.println(j);
        }
        Random rnd = new Random(9);
        for (int t = 0; t < 500; t++) {
            int rows = rnd.nextInt(1, 9), cols = rnd.nextInt(1, 9);
            List<int[]> adds = new ArrayList<>();
            for (int k = rnd.nextInt(0, 6); k > 0; k--) {
                int r1 = rnd.nextInt(0, rows), c1 = rnd.nextInt(0, cols);
                adds.add(new int[]{r1, c1, rnd.nextInt(r1, rows) + 1, rnd.nextInt(c1, cols) + 1, rnd.nextInt(-5, 6)});
            }
            long[][] brute = new long[rows][cols];
            for (int[] a : adds) for (int r = a[0]; r < a[2]; r++) for (int c = a[1]; c < a[3]; c++) brute[r][c] += a[4];
            if (!Arrays.deepEquals(paint(rows, cols, adds), brute)) throw new AssertionError("mismatch");
        }
        System.out.println("500 random paint jobs agree with painting cell by cell");
    }
}
