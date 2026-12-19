import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Grover {
    record C(double re, double im) {
        C plus(C o) { return new C(re + o.re, im + o.im); }
        C times(C o) { return new C(re * o.re - im * o.im, re * o.im + im * o.re); }
        C times(double k) { return new C(re * k, im * k); }
        double abs2() { return re * re + im * im; }
    }
    static final C ZERO = new C(0, 0), ONE = new C(1, 0), R = new C(1 / Math.sqrt(2.0), 0);
    static final C[] H = {R, R, R, R.times(-1.0)}, X = {ZERO, ONE, ONE, ZERO};
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", Math.round(x * Math.pow(10.0, 4)) / Math.pow(10.0, 4)); }

    // A state-vector simulator that only knows gates. Every gate checks that the norm stays 1.
    static final class QSim {
        final int n;
        final C[] a;
        int gates = 0;
        double worstNorm = 0;
        QSim(int n) { this.n = n; a = new C[1 << n]; for (int i = 0; i < a.length; i++) a[i] = i == 0 ? ONE : ZERO; }
        private void done() {
            gates++;
            double s = 0;
            for (C c : a) s += c.abs2();
            worstNorm = Math.max(worstNorm, Math.abs(s - 1));
        }
        void gate(C[] g, int k) {
            int bit = 1 << k;
            for (int i = 0; i < a.length; i++) if ((i & bit) == 0) {
                C x = a[i], y = a[i | bit];
                a[i] = g[0].times(x).plus(g[1].times(y));
                a[i | bit] = g[2].times(x).plus(g[3].times(y));
            }
            done();
        }
        void mcz() { a[a.length - 1] = a[a.length - 1].times(-1.0); done(); }   // Z controlled by all other qubits: flips |11…1>
        int sample(Random rnd) {
            double r = rnd.nextDouble(), acc = 0;
            for (int i = 0; i < a.length; i++) { acc += a[i].abs2(); if (r < acc) return i; }
            return a.length - 1;
        }
    }

    static QSim grover(int n, int marked, int k) {
        QSim q = new QSim(n);
        for (int j = 0; j < n; j++) q.gate(H, j);
        for (int it = 0; it < k; it++) {
            // oracle: X on the qubits where marked has a 0 turns |marked> into |11…1>, MCZ flips it, X undoes
            for (int j = 0; j < n; j++) if (((marked >> j) & 1) == 0) q.gate(X, j);
            q.mcz();
            for (int j = 0; j < n; j++) if (((marked >> j) & 1) == 0) q.gate(X, j);
            // diffusion: H, X, MCZ, X, H on every qubit = -(2|s><s| - I)
            for (int j = 0; j < n; j++) q.gate(H, j);
            for (int j = 0; j < n; j++) q.gate(X, j);
            q.mcz();
            for (int j = 0; j < n; j++) q.gate(X, j);
            for (int j = 0; j < n; j++) q.gate(H, j);
        }
        return q;
    }

    // The same algorithm written with amplitudes directly (Part 2), to check the gate version against.
    static double[] direct(int n, int marked, int k) {
        int size = 1 << n;
        double[] amp = new double[size];
        for (int i = 0; i < size; i++) amp[i] = 1 / Math.sqrt(size);
        for (int it = 0; it < k; it++) {
            amp[marked] = -amp[marked];
            double sum = 0;
            for (double v : amp) sum += v;
            double mean = sum / size;
            for (int i = 0; i < size; i++) amp[i] = 2 * mean - amp[i];      // inversion about the mean
        }
        double[] p = new double[size];
        for (int i = 0; i < size; i++) p[i] = amp[i] * amp[i];
        return p;
    }

    static String bits(int i, int n) { String b = Integer.toBinaryString(i); return "0".repeat(n - b.length()) + b; }

    public static void main(String[] args) {
        Random rnd = new Random(2042);
        int[][] runs = {{3, 5}, {4, 11}};
        for (int[] run : runs) {
            int n = run[0], marked = run[1], size = 1 << n, k = (int) Math.floor(Math.PI / 4 * Math.sqrt(size));
            QSim q = grover(n, marked, k);
            double[] check = direct(n, marked, k);
            double diff = 0;
            for (int i = 0; i < size; i++) diff = Math.max(diff, Math.abs(q.a[i].abs2() - check[i]));
            System.out.println("n = " + n + " (N = " + size + "), marked |" + bits(marked, n) + ">, " + k + " iterations, " + q.gates + " gates");
            System.out.println("  P(marked) = " + f(q.a[marked].abs2()) + ", theory sin^2((2k+1)theta) = " + f(Math.pow(Math.sin((2 * k + 1) * Math.asin(1 / Math.sqrt(size))), 2)));
            System.out.println("  worst norm drift " + String.format(Locale.ROOT, "%.1e", q.worstNorm) + ", max difference from the direct version " + String.format(Locale.ROOT, "%.1e", diff));
            int[] counts = new int[size];
            for (int s = 0; s < 1000; s++) counts[q.sample(rnd)]++;
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < size; i++) order.add(i);
            order.sort(Comparator.comparingInt((Integer i) -> counts[i]).reversed());   // a stable sort: ties keep index order
            StringBuilder sb = new StringBuilder("  1000 shots: ");
            int shown = 0;
            for (int t = 0; t < 3; t++) { int i = order.get(t); sb.append(t > 0 ? "  " : "").append("|").append(bits(i, n)).append("> ").append(counts[i]); shown += counts[i]; }
            System.out.println(sb + "  (others " + (1000 - shown) + ")");
        }
    }
}
