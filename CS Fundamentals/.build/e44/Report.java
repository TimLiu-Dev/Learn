import java.util.Locale;

public class Report {
    // A 64-bit mixer (the finaliser of SplitMix64): turns String.hashCode plus a seed into a well-spread hash.
    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    static int bucket(String key, long seed, int n) { return Math.floorMod(mix(key.hashCode() + seed * 0x9E3779B97F4A7C15L), n); }

    record Trial(int longest, double missCost) {}

    // Insert n keys into n chained buckets, with one hash function or with two (join the shorter chain).
    static Trial trial(int n, boolean twoChoices, long seed) {
        int[] chain = new int[n];
        for (int i = 0; i < n; i++) {
            String key = "key" + i;
            int a = bucket(key, 2 * seed, n), b = twoChoices ? bucket(key, 2 * seed + 1, n) : a;
            chain[chain[b] < chain[a] ? b : a]++;
        }
        // an unsuccessful lookup reads every entry in the chains it must search: one chain, or two
        double cost = 0;
        for (int i = 0; i < n; i++) {
            String key = "absent" + i;
            cost += chain[bucket(key, 2 * seed, n)] + (twoChoices ? chain[bucket(key, 2 * seed + 1, n)] : 0);
        }
        int max = 0;
        for (int c : chain) max = Math.max(max, c);
        return new Trial(max, cost / n);
    }

    static String ci(double[] xs) {
        double m = 0, ss = 0;
        for (double x : xs) m += x;
        m /= xs.length;
        for (double x : xs) ss += (x - m) * (x - m);
        double half = 1.96 * Math.sqrt(ss / (xs.length - 1)) / Math.sqrt(xs.length);
        return String.format(Locale.ROOT, "%.2f [%.2f, %.2f]", m, m - half, m + half);
    }

    public static void main(String[] args) {
        int n = 1_000_000, runs = 20;
        System.out.println("CLAIM   Two hash functions + insert into the shorter chain: longest chain about ln ln n / ln 2 + O(1),");
        System.out.println("        against about ln n / ln ln n for one hash function (Azar, Broder, Karlin and Upfal; survey by Mitzenmacher et al.).");
        System.out.println("SETUP   n = 1,000,000 keys \"key0\".. into 1,000,000 buckets; String.hashCode mixed with SplitMix64; " + runs + " seeds per row.");
        for (boolean two : new boolean[] {false, true}) {
            double[] longest = new double[runs], miss = new double[runs];
            int lo = Integer.MAX_VALUE, hi = 0;
            for (int r = 0; r < runs; r++) {
                Trial t = trial(n, two, r);
                longest[r] = t.longest(); miss[r] = t.missCost();
                lo = Math.min(lo, t.longest()); hi = Math.max(hi, t.longest());
            }
            System.out.println(String.format(Locale.ROOT, "RESULT  %-12s longest chain %s, range %d..%d; entries read per miss %s",
                two ? "two hashes" : "one hash", ci(longest), lo, hi, ci(miss)));
        }
    }
}
