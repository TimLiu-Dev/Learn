import java.util.Locale;
import java.util.Random;

public class Shor {
    record C(double re, double im) {
        C plus(C o) { return new C(re + o.re, im + o.im); }
        C times(C o) { return new C(re * o.re - im * o.im, re * o.im + im * o.re); }
        C times(double k) { return new C(re * k, im * k); }
        double abs2() { return re * re + im * im; }
    }
    static String f(double x, int d) { return String.format(Locale.ROOT, "%." + d + "f", Math.round(x * Math.pow(10.0, d)) / Math.pow(10.0, d)); }
    static String f(double x) { return f(x, 4); }
    static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }
    static int powMod(int a, int e, int n) { int r = 1; for (int i = 0; i < e; i++) r = r * a % n; return r; }

    // The denominator of the last continued-fraction convergent of y/q that is below limit.
    static int denominator(int y, int q, int limit) {
        int num = y, den = q, h0 = 1, h1 = 0;                              // h: convergent denominators
        int best = 1;
        while (den != 0) {
            int t = num / den, h2 = t * h1 + h0;
            if (h2 >= limit) break;
            best = h2; h0 = h1; h1 = h2;
            int rem = num - t * den; num = den; den = rem;
        }
        return best;
    }
    static String compare(double coded, double bare) { return coded < bare ? "better" : coded == bare ? "same" : "worse"; }

    static C[] st = new C[8];
    static void swap(int i, int j) { C tmp = st[i]; st[i] = st[j]; st[j] = tmp; }
    static void cnot(int c, int t) { for (int i = 0; i < 8; i++) if (((i >> c) & 1) == 1 && ((i >> t) & 1) == 0) swap(i, i | (1 << t)); }
    static void x(int k) { for (int i = 0; i < 8; i++) if (((i >> k) & 1) == 0) swap(i, i | (1 << k)); }
    static String show() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) if (st[i].abs2() > 1e-12) {
            String b = Integer.toBinaryString(i);
            sb.append(sb.length() > 0 ? "  " : "").append("|").append("0".repeat(3 - b.length())).append(b).append("> ").append(f(st[i].re(), 1));
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        int n = 15, a = 7;
        System.out.println("1. The classical half: factor " + n + " using the period of " + a + "^x mod " + n);
        StringBuilder xs = new StringBuilder(String.format("%-12s", "x:")), ps = new StringBuilder(a + "^x mod " + n + ": ");
        for (int x = 0; x <= 8; x++) { xs.append(x > 0 ? " " : "").append(String.format("%2d", x)); ps.append(x > 0 ? " " : "").append(String.format("%2d", powMod(a, x, n))); }
        System.out.println(xs); System.out.println(ps);
        System.out.println("period r = 4: " + a + "^(r/2) = 49 squares to 1 (mod " + n + ") but isn't +-1, so gcd(48, " + n + ") = " + gcd(48, n) + " and gcd(50, " + n + ") = " + gcd(50, n));

        System.out.println("2. The quantum half, simulated: 8 input qubits (Q = 256) + 4 output qubits");
        int q = 256;
        C[] amp = new C[q * 16];                                             // index = x * 16 + (a^x mod n)
        for (int i = 0; i < amp.length; i++) amp[i] = new C(0, 0);
        for (int x = 0; x < q; x++) amp[x * 16 + powMod(a, x, n)] = new C(1 / 16.0, 0);   // H on the input, then compute f(x)
        Random rnd = new Random(2042);
        double[] pOut = new double[16];
        for (int i = 0; i < amp.length; i++) pOut[i % 16] += amp[i].abs2();
        double r = rnd.nextDouble();
        int v = 0;
        while (r >= pOut[v]) { r -= pOut[v]; v++; }                         // measure the output register
        StringBuilder left = new StringBuilder();
        for (int x = 0, shown = 0; x < q && shown < 4; x++) if (powMod(a, x, n) == v) { left.append(shown++ > 0 ? ", " : "").append(x); }
        System.out.println("measured output register: " + v + ", leaving x = " + left + ", ... (every 4th x)");
        C[] input = new C[q];                                                // the collapsed input register
        for (int x = 0; x < q; x++) input[x] = amp[x * 16 + v].times(1 / Math.sqrt(pOut[v]));
        double[] out = new double[q];                                        // the QFT, done directly as a DFT
        for (int y = 0; y < q; y++) {
            C s = new C(0, 0);
            for (int x = 0; x < q; x++) { double ang = 2 * Math.PI * x * y / q; s = s.plus(input[x].times(new C(Math.cos(ang), Math.sin(ang)))); }
            out[y] = s.times(1 / Math.sqrt(q)).abs2();
        }
        StringBuilder peaks = new StringBuilder();
        for (int y = 0; y < q; y++) if (out[y] > 1e-9) peaks.append(peaks.length() > 0 ? "  " : "").append("y=").append(y).append(": ").append(f(out[y]));
        System.out.println("after the QFT, nonzero probabilities: " + peaks);
        for (int shot = 1; shot <= 5; shot++) {
            double t = rnd.nextDouble();
            int y = 0;
            while (t >= out[y]) { t -= out[y]; y++; }
            int rr = denominator(y, q, n);
            boolean ok = powMod(a, rr, n) == 1 && rr % 2 == 0;
            System.out.println("shot " + shot + ": y = " + y + ", y/Q = " + f(y / (double) q) + " -> r = " + rr + " "
                + (ok ? "-> factors " + gcd(powMod(a, rr / 2, n) - 1, n) + " x " + gcd(powMod(a, rr / 2, n) + 1, n) : "-> no luck, run again"));
        }

        System.out.println("3. A 3-qubit repetition code fixes one bit flip without looking at the data");
        for (int i = 0; i < 8; i++) st[i] = new C(0, 0);
        st[0] = new C(0.6, 0); st[1] = new C(0.8, 0);                       // 0.6|0> + 0.8|1> on qubit 0
        cnot(0, 1); cnot(0, 2); System.out.println("encoded:         " + show());
        x(1); System.out.println("noise flips q1:  " + show());
        int i0 = 0;
        while (st[i0].abs2() <= 1e-12) i0++;                                 // every term has the same parities
        int s1 = (i0 & 1) ^ ((i0 >> 1) & 1), s2 = ((i0 >> 1) & 1) ^ ((i0 >> 2) & 1);
        int bad = s1 == 1 && s2 == 1 ? 1 : s1 == 1 ? 0 : s2 == 1 ? 2 : -1;
        System.out.println("syndrome q0^q1 = " + s1 + ", q1^q2 = " + s2 + " -> flip qubit " + bad);
        if (bad >= 0) x(bad);
        cnot(0, 2); cnot(0, 1); System.out.println("decoded:         " + show());

        System.out.println("4. Logical error rate of the repetition code vs one bare qubit (100000 trials each)");
        for (double p : new double[] {0.01, 0.05, 0.1, 0.3, 0.5, 0.6}) {
            int fails = 0;
            for (int t = 0; t < 100000; t++) { int flips = 0; for (int k = 0; k < 3; k++) if (rnd.nextDouble() < p) flips++; if (flips >= 2) fails++; }
            System.out.println("p = " + f(p, 2) + ": coded " + f(fails / 100000.0) + "  formula 3p^2 - 2p^3 = " + f(3 * p * p - 2 * p * p * p) + "  " + compare(3 * p * p - 2 * p * p * p, p));
        }
    }
}
