import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Linalg {
    // ---------- the library ----------
    static double dot(double[] a, double[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("sizes differ: " + a.length + " vs " + b.length);
        double s = 0;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }
    static double norm(double[] a) { return Math.sqrt(dot(a, a)); }
    static double[] normalize(double[] a) {
        double n = norm(a);
        double[] r = new double[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[i] / n;
        return r;
    }
    static double maxDiff(double[] a, double[] b) {
        double m = 0;
        for (int i = 0; i < a.length; i++) m = Math.max(m, Math.abs(a[i] - b[i]));
        return m;
    }

    record Matrix(int rows, int cols, double[] a) {
        Matrix(int rows, int cols) { this(rows, cols, new double[rows * cols]); }
        double get(int i, int j) { return a[i * cols + j]; }
        void set(int i, int j, double v) { a[i * cols + j] = v; }

        double[] times(double[] x) {
            if (cols != x.length) throw new IllegalArgumentException(rows + "x" + cols + " times a vector of " + x.length);
            double[] y = new double[rows];
            for (int i = 0; i < rows; i++) { double s = 0; for (int k = 0; k < cols; k++) s += get(i, k) * x[k]; y[i] = s; }
            return y;
        }

        Matrix times(Matrix b) {                                // i-k-j: the inner loop walks rows, stride 1
            if (cols != b.rows) throw new IllegalArgumentException(rows + "x" + cols + " times " + b.rows + "x" + b.cols);
            Matrix c = new Matrix(rows, b.cols);
            for (int i = 0; i < rows; i++)
                for (int k = 0; k < cols; k++) {
                    double aik = get(i, k);
                    for (int j = 0; j < b.cols; j++) c.a[i * b.cols + j] += aik * b.a[k * b.cols + j];
                }
            return c;
        }

        Matrix transpose() {
            Matrix t = new Matrix(cols, rows);
            for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) t.set(j, i, get(i, j));
            return t;
        }
        double maxDiff(Matrix o) { return Linalg.maxDiff(a, o.a); }

        static Matrix identity(int n) {
            Matrix m = new Matrix(n, n);
            for (int i = 0; i < n; i++) m.set(i, i, 1);
            return m;
        }
        static Matrix random(int r, int c, Random rnd) {
            Matrix m = new Matrix(r, c);
            for (int i = 0; i < r * c; i++) m.a[i] = rnd.nextDouble() * 2 - 1;
            return m;
        }
    }

    // Gaussian elimination with partial pivoting; leaves a and b untouched.
    static double[] solve(Matrix m, double[] bIn) {
        int n = m.rows();
        if (m.cols() != n || bIn.length != n) throw new IllegalArgumentException();
        double[] a = m.a().clone();
        double[] b = bIn.clone();
        for (int col = 0; col < n; col++) {
            int best = col;
            for (int r = col + 1; r < n; r++) if (Math.abs(a[r * n + col]) > Math.abs(a[best * n + col])) best = r;
            if (a[best * n + col] == 0.0) throw new IllegalArgumentException("singular matrix");
            if (best != col) {
                for (int j = 0; j < n; j++) { double t = a[col * n + j]; a[col * n + j] = a[best * n + j]; a[best * n + j] = t; }
                double t = b[col]; b[col] = b[best]; b[best] = t;
            }
            for (int r = col + 1; r < n; r++) {
                double f = a[r * n + col] / a[col * n + col];
                for (int j = col; j < n; j++) a[r * n + j] -= f * a[col * n + j];
                b[r] -= f * b[col];
            }
        }
        double[] x = new double[n];
        for (int r = n - 1; r >= 0; r--) {
            double s = b[r];
            for (int j = r + 1; j < n; j++) s -= a[r * n + j] * x[j];
            x[r] = s / a[r * n + r];
        }
        return x;
    }

    record Eigen(double[] vector, double value, int steps) {}

    // Power iteration: multiply and rescale until the direction stops changing.
    static Eigen powerIteration(Matrix m, double[] start, double tol, int maxSteps) {
        double[] x = normalize(start);
        for (int step = 1; step <= maxSteps; step++) {
            double[] next = normalize(m.times(x));
            if (maxDiff(next, x) < tol) return new Eigen(next, dot(next, m.times(next)), step);
            x = next;
        }
        throw new IllegalStateException("no convergence in " + maxSteps + " steps");
    }

    // ---------- property tests ----------
    static String e(double v) { return String.format(Locale.ROOT, "%.1e", v); }
    static String verdict(boolean ok) { return ok ? "PASS" : "FAIL"; }
    static double[] filled(int n, double v) { double[] r = new double[n]; java.util.Arrays.fill(r, v); return r; }

    public static void main(String[] args) {
        Random rnd = new Random(2029);
        double assoc = 0, ident = 0, trans = 0, solved = 0, resid = 0;
        for (int t = 0; t < 200; t++) {
            int p = rnd.nextInt(8) + 1, q = rnd.nextInt(8) + 1, r = rnd.nextInt(8) + 1, s = rnd.nextInt(8) + 1;
            Matrix a = Matrix.random(p, q, rnd), b = Matrix.random(q, r, rnd), c = Matrix.random(r, s, rnd);
            assoc = Math.max(assoc, a.times(b).times(c).maxDiff(a.times(b.times(c))));
            ident = Math.max(ident, a.times(Matrix.identity(q)).maxDiff(a));
            trans = Math.max(trans, a.times(b).transpose().maxDiff(b.transpose().times(a.transpose())));
            Matrix sq = Matrix.random(p, p, rnd);
            double[] x = new double[p];
            for (int i = 0; i < p; i++) x[i] = rnd.nextDouble() * 2 - 1;
            solved = Math.max(solved, maxDiff(solve(sq, sq.times(x)), x));
            Matrix pos = new Matrix(p, p);
            for (int i = 0; i < p * p; i++) pos.a()[i] = rnd.nextDouble() + 0.01;   // all entries positive
            Eigen eig = powerIteration(pos, filled(p, 1.0), 1e-12, 10_000);
            double[] lv = new double[p];
            for (int i = 0; i < p; i++) lv[i] = eig.value() * eig.vector()[i];
            resid = Math.max(resid, maxDiff(pos.times(eig.vector()), lv));
        }
        System.out.println("200 random cases, worst error seen:");
        System.out.println("  (AB)C vs A(BC)      " + e(assoc) + "  " + verdict(assoc < 1e-12));
        System.out.println("  A*I vs A            " + e(ident) + "  " + verdict(ident == 0.0));
        System.out.println("  (AB)^T vs B^T A^T   " + e(trans) + "  " + verdict(trans < 1e-12));
        System.out.println("  solve(A, A*x) vs x  " + e(solved) + "  " + verdict(solved < 1e-9));
        System.out.println("  A*v vs lambda*v     " + e(resid) + "  " + verdict(resid < 1e-9));

        // ---------- PageRank ----------
        String[] names = {"A", "B", "C", "D", "E", "F"};
        Map<Integer, List<Integer>> links = Map.of(0, List.of(1, 2), 1, List.of(2), 2, List.of(0), 3, List.of(2), 4, List.of(2, 3), 5, List.of(0, 4));
        int n = names.length;
        double d = 0.85;
        Matrix g = new Matrix(n, n);                            // g[to, from] = d / outdegree(from) + (1 - d) / n
        for (int from = 0; from < n; from++) for (int to = 0; to < n; to++) g.set(to, from, (1 - d) / n);
        for (int from = 0; from < n; from++) for (int to : links.get(from)) g.set(to, from, g.get(to, from) + d / links.get(from).size());
        Eigen pr = powerIteration(g, filled(n, 1.0), 1e-12, 10_000);
        double sum = 0;
        for (double v : pr.vector()) sum += v;
        double[] rank = new double[n];
        for (int i = 0; i < n; i++) rank[i] = pr.vector()[i] / sum;                 // rescale so the ranks sum to 1
        System.out.println("PageRank by power iteration: " + pr.steps() + " steps, eigenvalue " + String.format(Locale.ROOT, "%.6f", pr.value()));
        // The same ranks as a linear system: (I - dM) r = (1 - d)/n * 1
        Matrix sys = Matrix.identity(n);
        for (int from = 0; from < n; from++) for (int to : links.get(from)) sys.set(to, from, sys.get(to, from) - d / links.get(from).size());
        double[] direct = solve(sys, filled(n, (1 - d) / n));
        List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        order.sort(Comparator.comparingDouble((Integer i) -> rank[i]).reversed());
        for (int i : order) {
            int in = 0;
            for (List<Integer> outs : links.values()) if (outs.contains(i)) in++;
            System.out.println(String.format(Locale.ROOT, "  %s  %.4f   in-links %d   solve() gives %.4f", names[i], rank[i], in, direct[i]));
        }
        double total = 0;
        for (double v : rank) total += v;
        System.out.println("ranks sum to " + String.format(Locale.ROOT, "%.4f", total) + ", methods agree within " + e(maxDiff(rank, direct)));
    }
}
