import java.util.Locale;

public class Solve {
    static long ops = 0;                                        // multiply-subtracts, counted for the cost table

    // Solves A x = b for an n x n row-major A. Copies its inputs; pivot = true swaps in the largest pivot.
    static double[] solve(double[] aIn, double[] bIn, boolean pivot, boolean trace) {
        int n = bIn.length;
        double[] a = aIn.clone();
        double[] b = bIn.clone();
        for (int col = 0; col < n; col++) {
            if (pivot) {                                        // partial pivoting: biggest |a[r, col]| at or below the diagonal
                int best = col;
                for (int r = col + 1; r < n; r++) if (Math.abs(a[r * n + col]) > Math.abs(a[best * n + col])) best = r;
                if (best != col) {
                    for (int j = 0; j < n; j++) { double t = a[col * n + j]; a[col * n + j] = a[best * n + j]; a[best * n + j] = t; }
                    double t = b[col]; b[col] = b[best]; b[best] = t;
                }
            }
            double p = a[col * n + col];
            if (p == 0.0) throw new IllegalArgumentException("zero pivot in column " + col + ": the matrix is singular (or needs a row swap)");
            for (int r = col + 1; r < n; r++) {                 // clear everything below the pivot
                double m = a[r * n + col] / p;
                for (int j = col; j < n; j++) { a[r * n + j] -= m * a[col * n + j]; ops++; }
                b[r] -= m * b[col];
            }
            if (trace && col < n - 1) {
                StringBuilder sb = new StringBuilder("after column " + col + ": ");
                for (int r = 0; r < n; r++) {
                    if (r > 0) sb.append(" | ");
                    for (int j = 0; j < n; j++) sb.append(j > 0 ? " " : "").append(f2(a[r * n + j]));
                    sb.append(" : ").append(f2(b[r]));
                }
                System.out.println(sb);
            }
        }
        double[] x = new double[n];                             // back substitution, last row first
        for (int r = n - 1; r >= 0; r--) {
            double s = b[r];
            for (int j = r + 1; j < n; j++) s -= a[r * n + j] * x[j];
            x[r] = s / a[r * n + r];
        }
        return x;
    }

    static String f2(double v) { return String.format(Locale.ROOT, "%.2f", v + 0.0); }  // + 0.0 turns -0.0 into 0.0
    static String join(double[] x) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < x.length; i++) sb.append(i > 0 ? ", " : "").append(f2(x[i]));
        return sb.toString();
    }

    public static void main(String[] args) {
        //  2x +  y -  z =   8
        // -3x -  y + 2z = -11
        // -2x +  y + 2z =  -3
        double[] a = {2, 1, -1, -3, -1, 2, -2, 1, 2};
        double[] b = {8, -11, -3};
        System.out.println("x = " + join(solve(a, b, true, true)));

        double[] tiny = {1e-20, 1, 1, 1};                       // 1e-20 x + y = 1,  x + y = 2: the answer is very close to (1, 1)
        double[] rhs = {1, 2};
        System.out.println("no pivoting:   " + join(solve(tiny, rhs, false, false)));
        System.out.println("with pivoting: " + join(solve(tiny, rhs, true, false)));

        for (int n : new int[] {100, 200, 400}) {
            double[] m = new double[n * n];
            for (int i = 0; i < n * n; i++) m[i] = i / n == i % n ? n : 1.0 / (1 + i % 7);
            double[] ones = new double[n];
            java.util.Arrays.fill(ones, 1.0);
            ops = 0;
            solve(m, ones, true, false);
            System.out.println(String.format(Locale.ROOT, "n=%3d  multiply-subtracts %,11d   n^3/3 = %,11d", n, ops, (long) n * n * n / 3));
        }
    }
}
