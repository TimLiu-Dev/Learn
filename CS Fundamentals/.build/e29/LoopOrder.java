import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

public class LoopOrder {
    // C = A * B for n x n row-major matrices, two loop orders. Same arithmetic, different memory walk.
    static double[] ijk(double[] a, double[] b, int n) {
        double[] c = new double[n * n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                double sum = 0;
                for (int k = 0; k < n; k++) sum += a[i * n + k] * b[k * n + j];  // walks DOWN a column of b: stride n
                c[i * n + j] = sum;
            }
        return c;
    }

    static double[] ikj(double[] a, double[] b, int n) {
        double[] c = new double[n * n];
        for (int i = 0; i < n; i++)
            for (int k = 0; k < n; k++) {
                double aik = a[i * n + k];
                for (int j = 0; j < n; j++) c[i * n + j] += aik * b[k * n + j];  // walks ALONG rows of b and c: stride 1
            }
        return c;
    }

    static double[] bestMs(int runs, Supplier<double[]> work) {
        long best = Long.MAX_VALUE;
        double check = 0;
        for (int r = 0; r < runs; r++) {
            long t = System.nanoTime();
            double[] c = work.get();
            best = Math.min(best, System.nanoTime() - t);
            check = 0;
            for (double v : c) check += v;                      // use the result so the JIT can't drop it
        }
        return new double[] {best / 1e6, check};
    }

    public static void main(String[] args) {
        Random rnd = new Random(29);
        for (int n : new int[] {256, 512, 1024}) {
            double[] a = new double[n * n], b = new double[n * n];
            for (int i = 0; i < n * n; i++) a[i] = rnd.nextDouble();
            for (int i = 0; i < n * n; i++) b[i] = rnd.nextDouble();
            final int m = n;
            double[] r1 = bestMs(3, () -> ijk(a, b, m));
            double[] r2 = bestMs(3, () -> ikj(a, b, m));
            System.out.println(String.format(Locale.ROOT, "n=%4d  i-j-k %7.1f ms   i-k-j %6.1f ms   %4.1fx faster   same sum: %b",
                n, r1[0], r2[0], r1[0] / r2[0], Math.abs(r1[1] - r2[1]) < 1e-6 * r1[1]));
        }
    }
}
