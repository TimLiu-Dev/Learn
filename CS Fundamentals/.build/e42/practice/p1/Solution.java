import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    record C(double re, double im) {
        C plus(C o) { return new C(re + o.re, im + o.im); }
        C times(C o) { return new C(re * o.re - im * o.im, re * o.im + im * o.re); }
        double abs2() { return re * re + im * im; }
    }

    // g = g00, g01, g10, g11. Qubit k is bit k of the index.
    static C[] applyGate(C[] state, C[] g, int k) {
        C[] out = state.clone();
        int bit = 1 << k;
        for (int i = 0; i < state.length; i++) if ((i & bit) == 0) {
            C x = state[i], y = state[i | bit];             // read both before writing either
            out[i] = g[0].times(x).plus(g[1].times(y));
            out[i | bit] = g[2].times(x).plus(g[3].times(y));
        }
        return out;
    }

    static double[] probabilities(C[] state) {
        double[] p = new double[state.length];
        for (int i = 0; i < state.length; i++) p[i] = state[i].abs2();
        return p;
    }

    // CHECKS
    static final double R = 1 / Math.sqrt(2.0);
    static final C O = new C(0, 0), L = new C(1, 0);
    static final C[] X = {O, L, L, O}, H = {new C(R, 0), new C(R, 0), new C(R, 0), new C(-R, 0)}, S = {L, O, O, new C(0, 1)};
    static C[] zero(int n) { C[] a = new C[1 << n]; Arrays.fill(a, O); a[0] = L; return a; }
    static String c(C z) { return String.format(Locale.ROOT, "%.3f%+.3fi", z.re(), z.im()); }
    static String p(double[] ps) { StringBuilder sb = new StringBuilder(); for (double x : ps) sb.append(String.format(Locale.ROOT, "%.3f ", x)); return sb.toString().trim(); }

    public static void main(String[] args) {
        check("complex multiplication", "5.000+5.000i -1.000+0.000i", () -> c(new C(1, 2).times(new C(3, -1))) + " " + c(new C(0, 1).times(new C(0, 1))));
        check("X on qubit 1 turns 00 into 10", "0.000 0.000 1.000 0.000", () -> p(probabilities(applyGate(zero(2), X, 1))));
        check("H on both qubits gives every outcome a quarter", "0.250 0.250 0.250 0.250", () -> p(probabilities(applyGate(applyGate(zero(2), H, 0), H, 1))));
        check("H twice interferes back to 0", "1.000 0.000", () -> p(probabilities(applyGate(applyGate(zero(1), H, 0), H, 0))));
        check("S puts the phase i on the 1 part", "0.707+0.000i 0.000+0.707i", () -> { C[] s = applyGate(applyGate(zero(1), H, 0), S, 0); return c(s[0]) + " " + c(s[1]); });
        check("the input state is not changed", "1.000+0.000i", () -> { C[] start = zero(1); applyGate(start, X, 0); return c(start[0]); });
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
