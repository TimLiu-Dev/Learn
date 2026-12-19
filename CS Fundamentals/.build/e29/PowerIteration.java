import java.util.Locale;

public class PowerIteration {
    static double[] matVec(double[] a, double[] x) {            // n x n row-major a, times x
        int n = x.length;
        double[] y = new double[n];
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) y[i] += a[i * n + k] * x[k];
        return y;
    }

    static double[] unit(double[] x) {
        double len = 0;
        for (double v : x) len += v * v;
        len = Math.sqrt(len);
        double[] r = new double[x.length];
        for (int i = 0; i < x.length; i++) r[i] = x[i] / len;
        return r;
    }

    static String f4(double v) { return String.format(Locale.ROOT, "%.4f", v + 0.0); }

    public static void main(String[] args) {
        double[] a = {2, 1, 1, 2};                              // eigenvalues 3 and 1; eigenvectors along (1, 1) and (1, -1)
        double[] target = unit(new double[] {1, 1});
        double[] x = {1, 0};
        double prev = Double.NaN;
        for (int step = 1; step <= 8; step++) {
            x = unit(matVec(a, x));                             // multiply, then rescale to length 1
            double[] ax = matVec(a, x);
            double lambda = 0;
            for (int i = 0; i < 2; i++) lambda += ax[i] * x[i]; // x·Ax estimates the eigenvalue
            double err = 0;
            for (int i = 0; i < 2; i++) err += (x[i] - target[i]) * (x[i] - target[i]);
            err = Math.sqrt(err);
            System.out.println("step " + step + "  x = (" + f4(x[0]) + ", " + f4(x[1]) + ")  estimate = " + f4(lambda)
                + "  error = " + String.format(Locale.ROOT, "%.2e", err) + (step > 1 ? "  error/previous = " + f4(err / prev) : ""));
            prev = err;
        }
        double[] y = unit(new double[] {1, -1});                // start exactly on the OTHER eigenvector
        for (int i = 0; i < 8; i++) y = unit(matVec(a, y));
        System.out.println("start on (1, -1): after 8 steps x = (" + f4(y[0]) + ", " + f4(y[1]) + ")  -- stuck, it never sees the dominant direction");
        System.out.println("|x| stays 1: " + (Math.abs(Math.sqrt(x[0] * x[0] + x[1] * x[1]) - 1) < 1e-12));
    }
}
