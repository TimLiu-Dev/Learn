import java.util.Locale;
import java.util.Random;

public class Qubits {
    // A complex number. Amplitudes need them: the phase i is how gates like S rotate a qubit.
    record C(double re, double im) {
        C plus(C o) { return new C(re + o.re, im + o.im); }
        C times(C o) { return new C(re * o.re - im * o.im, re * o.im + im * o.re); }
        C times(double k) { return new C(re * k, im * k); }
        double abs2() { return re * re + im * im; }           // |z|²: the probability weight
        @Override public String toString() { String i = f(im); return f(re) + (i.startsWith("-") ? "-" : "+") + (i.startsWith("-") ? i.substring(1) : i) + "i"; }
    }
    static String f(double x, int d) { double p = Math.pow(10.0, d); return String.format(Locale.ROOT, "%." + d + "f", Math.round(x * p) / p); }
    static String f(double x) { return f(x, 3); }

    static final C ZERO = new C(0, 0), ONE = new C(1, 0), I = new C(0, 1), R = new C(1 / Math.sqrt(2.0), 0);
    // A gate is a 2x2 matrix, row by row: g00, g01, g10, g11.
    static final C[] X = {ZERO, ONE, ONE, ZERO};
    static final C[] H = {R, R, R, R.times(-1.0)};
    static final C[] Z = {ONE, ZERO, ZERO, new C(-1, 0)};
    static final C[] S = {ONE, ZERO, ZERO, I};

    // n qubits = 2^n complex amplitudes. Qubit k is bit k of the index.
    static final class State {
        final int n;
        final C[] a;
        State(int n) {
            this.n = n;
            a = new C[1 << n];
            for (int i = 0; i < a.length; i++) a[i] = i == 0 ? ONE : ZERO;   // starts in |00…0>
        }
        State apply(C[] g, int k) {
            int bit = 1 << k;
            for (int i = 0; i < a.length; i++) if ((i & bit) == 0) {       // pairs of indices that differ only in bit k
                C x = a[i], y = a[i | bit];
                a[i] = g[0].times(x).plus(g[1].times(y));
                a[i | bit] = g[2].times(x).plus(g[3].times(y));
            }
            return this;
        }
        State cnot(int c, int t) {                                          // flip qubit t where qubit c is 1
            for (int i = 0; i < a.length; i++) if (((i >> c) & 1) == 1 && ((i >> t) & 1) == 0) {
                int j = i | (1 << t);
                C tmp = a[i]; a[i] = a[j]; a[j] = tmp;
            }
            return this;
        }
        double norm() { double s = 0; for (C c : a) s += c.abs2(); return s; }
        int sample(Random rnd) {                                            // one measurement of every qubit (Born rule)
            double r = rnd.nextDouble(), acc = 0;
            for (int i = 0; i < a.length; i++) { acc += a[i].abs2(); if (r < acc) return i; }
            return a.length - 1;
        }
        int measure(int k, Random rnd) {                                    // measure qubit k only; the state collapses
            double p1 = 0;
            for (int i = 0; i < a.length; i++) if (((i >> k) & 1) == 1) p1 += a[i].abs2();
            int out = rnd.nextDouble() < p1 ? 1 : 0;
            double scale = 1 / Math.sqrt(out == 1 ? p1 : 1 - p1);
            for (int i = 0; i < a.length; i++) a[i] = ((i >> k) & 1) == out ? a[i].times(scale) : ZERO;
            return out;
        }
        String ket(int i) {
            String b = Integer.toBinaryString(i);
            return "|" + "0".repeat(n - b.length()) + b + ">";
        }
        @Override public String toString() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length; i++) if (a[i].abs2() > 1e-12) sb.append(sb.length() > 0 ? "  " : "").append(ket(i)).append(" ").append(a[i]);
            return sb.toString();
        }
    }

    static String pad(String s, int w) { return s + " ".repeat(Math.max(0, w - s.length())); }
    static void show(String name, State s) { System.out.println(pad(name, 8) + pad(s.toString(), 36) + "P(1) = " + f(s.a[1].abs2())); }

    public static void main(String[] args) {
        System.out.println("1. One qubit");
        show("|0>", new State(1)); show("X|0>", new State(1).apply(X, 0)); show("H|0>", new State(1).apply(H, 0));
        show("HH|0>", new State(1).apply(H, 0).apply(H, 0));
        double[] coin = {1, 0};                                             // probabilities of heads, tails
        for (int r = 0; r < 2; r++) coin = new double[] {0.5 * coin[0] + 0.5 * coin[1], 0.5 * coin[0] + 0.5 * coin[1]};
        System.out.println(pad("a fair coin flip, done twice:", 44) + "P(1) = " + f(coin[1]));
        show("HZH|0>", new State(1).apply(H, 0).apply(Z, 0).apply(H, 0));
        show("SH|0>", new State(1).apply(H, 0).apply(S, 0));

        System.out.println("2. Measuring H|0> 1000 times (seed 42)");
        Random rnd = new Random(42);
        int[] counts = new int[2];
        State h = new State(1).apply(H, 0);
        for (int r = 0; r < 1000; r++) counts[h.sample(rnd)]++;
        System.out.println("0: " + counts[0] + "  1: " + counts[1]);

        System.out.println("3. A Bell pair: H on qubit 0, then CNOT from qubit 0 to qubit 1");
        State bell = new State(2).apply(H, 0).cnot(0, 1);
        System.out.println(bell);
        int[] pairs = new int[4];
        for (int r = 0; r < 1000; r++) pairs[bell.sample(rnd)]++;
        StringBuilder sb = new StringBuilder("1000 shots: ");
        for (int i = 0; i < 4; i++) sb.append(i > 0 ? "  " : "").append(bell.ket(i)).append(" ").append(pairs[i]);
        System.out.println(sb);
        for (int trial = 1; trial <= 3; trial++) {
            State b = new State(2).apply(H, 0).cnot(0, 1);
            int first = b.measure(0, rnd);
            System.out.println("measure qubit 0 -> " + first + ", state is now " + b);
        }
        System.out.println("norm of the Bell state: " + f(bell.norm(), 12));
    }
}
