import java.util.Arrays;
import java.util.Objects;

public class Practice {
    // An r x c matrix is a double[] of size r * c; entry (i, j) is at i * c + j.

    // (n x m) times (m x p) gives (n x p). Use the i-k-j loop order.
    static double[] matmul(double[] a, int n, int m, double[] b, int p) {
        if (a.length != n * m) throw new IllegalArgumentException("a has " + a.length + " entries, not " + n + " x " + m);
        if (b.length != m * p) throw new IllegalArgumentException("b has " + b.length + " entries, not " + m + " x " + p);
        double[] c = new double[n * p];
        for (int i = 0; i < n; i++)
            for (int k = 0; k < m; k++) {
                double aik = a[i * m + k];
                for (int j = 0; j < p; j++) c[i * p + j] += aik * b[k * p + j];  // rows of b and c: stride 1
            }
        return c;
    }

    // (r x c) becomes (c x r).
    static double[] transpose(double[] a, int r, int c) {
        double[] t = new double[r * c];
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) t[j * r + i] = a[i * c + j];
        return t;
    }

    // CHECKS
    public static void main(String[] args) {
        double[] a = {1, 2, 3, 4}, b = {0, 1, 1, 0};
        check("a 2x2 product matches the hand calculation", "[2.0, 1.0, 4.0, 3.0]", () -> Arrays.toString(matmul(a, 2, 2, b, 2)));
        check("order matters", "[3.0, 4.0, 1.0, 2.0]", () -> Arrays.toString(matmul(b, 2, 2, a, 2)));
        double[] m = {1, 2, 3, 4, 5, 6}, n = {7, 8, 9, 10, 11, 12};
        check("a 2x3 matrix times a 3x2 matrix is 2x2", "[58.0, 64.0, 139.0, 154.0]", () -> Arrays.toString(matmul(m, 2, 3, n, 2)));
        check("transpose turns rows into columns", "[1.0, 4.0, 2.0, 5.0, 3.0, 6.0]", () -> Arrays.toString(transpose(m, 2, 3)));
        check("wrong sizes are rejected", "IllegalArgumentException", () -> {
            try { matmul(a, 2, 2, new double[] {1, 2, 3}, 2); return "no exception"; }
            catch (IllegalArgumentException e) { return "IllegalArgumentException"; } });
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
