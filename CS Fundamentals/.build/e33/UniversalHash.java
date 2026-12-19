import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

public class UniversalHash {
    static final int P = 1031;                              // a prime, and the table size

    // The dot-product family (MIT 6.046 L8): key digits k_i, random a_i in [0, P), h(k) = sum a_i k_i mod P.
    // Here the digits are the chars, which are all below P.
    static class DotHash {
        final int[] a;
        DotHash(int len, Random rnd) { a = new int[len]; for (int i = 0; i < len; i++) a[i] = rnd.nextInt(P); }
        int hash(String s) {
            long h = 0;
            for (int i = 0; i < s.length(); i++) h = (h + (long) a[i] * s.charAt(i)) % P;
            return (int) h;
        }
    }

    static void report(String name, List<String> keys, ToIntFunction<String> h) {
        int[] buckets = new int[P];
        for (String k : keys) buckets[h.applyAsInt(k)]++;
        long pairs = 0; int used = 0, longest = 0;
        for (int b : buckets) { pairs += (long) b * (b - 1) / 2; if (b > 0) used++; longest = Math.max(longest, b); }
        System.out.println(String.format("  %-24s %4d slots used, longest chain %4d, colliding pairs %6d", name, used, longest, pairs));
    }

    public static void main(String[] args) {
        // L19's flood: every string glued from "Aa" and "BB" has the same String.hashCode.
        List<String> keys = new ArrayList<>();
        for (int m = 0; m < 1024; m++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 10; i++) sb.append((m >> i & 1) == 1 ? "BB" : "Aa");
            keys.add(sb.toString());
        }
        System.out.println(keys.size() + " keys like " + keys.get(1) + ", table of " + P + " slots");
        report("String.hashCode mod P", keys, s -> Math.floorMod(s.hashCode(), P));
        Random rnd = new Random(34);
        for (int seed = 1; seed <= 3; seed++) {
            DotHash h = new DotHash(20, rnd);
            report("dot-product, draw " + seed, keys, h::hash);
        }
        System.out.println(String.format("  universal bound on colliding pairs: C(1024, 2) / %d = %.1f", P, 1024.0 * 1023 / 2 / P));
        String x = keys.get(0), y = keys.get(1023);
        int tries = 100_000, hits = 0;
        for (int t = 0; t < tries; t++) { DotHash h = new DotHash(20, rnd); if (h.hash(x) == h.hash(y)) hits++; }
        System.out.println(String.format("one fixed pair, %d random draws: collided %d times; 1/P predicts %.1f", tries, hits, (double) tries / P));
    }
}
