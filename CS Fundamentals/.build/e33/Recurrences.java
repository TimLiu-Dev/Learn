import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongUnaryOperator;

public class Recurrences {
    // T(n) = a·T(n/b) + f(n), with T(1) = 1, for n a power of b.
    static long t(int a, int b, LongUnaryOperator f, long n) {
        return n == 1 ? 1 : a * t(a, b, f, n / b) + f.applyAsLong(n);
    }

    // The same cost, read off the recursion tree one level at a time:
    // level j has a^j nodes of size n / b^j; the last entry is the a^L leaves, costing T(1) = 1 each.
    static List<Long> levels(int a, int b, LongUnaryOperator f, long n) {
        List<Long> out = new ArrayList<>();
        long nodes = 1, size = n;
        while (size > 1) {
            out.add(nodes * f.applyAsLong(size));
            nodes *= a;
            size /= b;
        }
        out.add(nodes);
        return out;
    }

    static long lg(long n) { return 63 - Long.numberOfLeadingZeros(n); }
    static long pow(long x, long e) { long r = 1; for (long i = 0; i < e; i++) r *= x; return r; }

    record Rec(String name, int a, LongUnaryOperator f, String guessName, LongUnaryOperator guess) {}

    public static void main(String[] args) {
        List<Rec> recs = List.of(
            new Rec("2T(n/2) + n^2", 2, n -> n * n, "n^2", n -> n * n),
            new Rec("2T(n/2) + n", 2, n -> n, "n lg n", n -> n * lg(n)),
            new Rec("3T(n/2) + n", 3, n -> n, "n^lg 3", n -> pow(3, lg(n))),     // n^(lg 3) = 3^(lg n)
            new Rec("2T(n/2) + n lg n", 2, n -> n * lg(n), "n lg^2 n", n -> n * lg(n) * lg(n)));
        System.out.println("level costs for n = 1024, root first, leaves last");
        for (Rec r : recs) {
            List<Long> lv = levels(r.a(), 2, r.f(), 1024);
            long sum = lv.stream().mapToLong(Long::longValue).sum();
            if (sum != t(r.a(), 2, r.f(), 1024)) throw new IllegalStateException("the levels must add up to T(n)");
            int k = lv.size();
            System.out.println(String.format(Locale.ROOT, "  %-17s %d %d %d ... %d %d  (sum %d)", r.name(),
                lv.get(0), lv.get(1), lv.get(2), lv.get(k - 2), lv.get(k - 1), sum));
        }
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "  %-17s %-9s %8s %8s %8s", "T(n) / guess", "guess", "n=2^10", "n=2^15", "n=2^20"));
        for (Rec r : recs) {
            StringBuilder ratios = new StringBuilder();
            for (int k : new int[] {10, 15, 20}) {
                long n = 1L << k;
                if (ratios.length() > 0) ratios.append(' ');
                ratios.append(String.format(Locale.ROOT, "%8.4f", (double) t(r.a(), 2, r.f(), n) / r.guess().applyAsLong(n)));
            }
            System.out.println(String.format(Locale.ROOT, "  %-17s %-9s %s", r.name(), r.guessName(), ratios));
        }
    }
}
