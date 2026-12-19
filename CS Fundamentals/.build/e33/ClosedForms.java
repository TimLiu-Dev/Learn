import java.util.ArrayList;
import java.util.List;
import java.util.function.LongUnaryOperator;

public class ClosedForms {
    // T(n) = a·T(n/b) + f(n), with T(1) = 1, for n a power of b (as in Recurrences.java).
    static long t(int a, int b, LongUnaryOperator f, long n) {
        return n == 1 ? 1 : a * t(a, b, f, n / b) + f.applyAsLong(n);
    }

    static long lg(long n) { return 63 - Long.numberOfLeadingZeros(n); }
    static long pow(long x, long e) { long r = 1; for (long i = 0; i < e; i++) r *= x; return r; }

    record Claim(String rec, int a, LongUnaryOperator f, String formula, LongUnaryOperator closed, String theta) {}

    public static void main(String[] args) {
        List<Claim> claims = List.of(
            // r = 7/4 > 1: n^2 · ((7/4)^(L+1) - 1) / (3/4), and n^2 · (7/4)^L = 7^L
            new Claim("7T(n/2) + n^2", 7, n -> n * n, "(7·7^L - 4n^2) / 3", n -> (7 * pow(7, lg(n)) - 4 * n * n) / 3, "n^lg 7"),
            // r = 1/2 < 1: n · (2 - 2^-L) = 2n - 1
            new Claim("T(n/2) + n", 1, n -> n, "2n - 1", n -> 2 * n - 1, "n"),
            // r = 1: L + 1 equal levels of n^2
            new Claim("4T(n/2) + n^2", 4, n -> n * n, "n^2 (L + 1)", n -> n * n * (lg(n) + 1), "n^2 log n"),
            // not master form: level j costs n(L - j), plus n leaves
            new Claim("2T(n/2) + n lg n", 2, n -> n * lg(n), "n L(L + 1)/2 + n", n -> n * lg(n) * (lg(n) + 1) / 2 + n, "n log^2 n"));
        for (Claim c : claims) {
            List<Long> bad = new ArrayList<>();
            for (int k = 0; k <= 20; k++) {
                long n = 1L << k;
                if (t(c.a(), 2, c.f(), n) != c.closed().applyAsLong(n)) bad.add(n);
            }
            String verdict = bad.isEmpty() ? "exact for n = 1 .. 2^20" : "WRONG at n = " + bad;
            System.out.println(String.format("%-17s = %-19s %-13s %s", c.rec(), c.formula(), "Θ(" + c.theta() + ")", verdict));
        }
    }
}
