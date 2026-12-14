import java.util.Locale;
import java.util.Random;
import java.util.function.IntSupplier;

public class Skips {
    // A sorted postings list with a skip pointer at the start of every block of `block` entries.
    static final class SkipList {
        final int[] ids;
        final int block;
        long comparisons = 0;
        SkipList(int[] ids, int block) { this.ids = ids; this.block = block; }

        // First index i >= from with ids[i] >= target, jumping whole blocks while their first id is still small.
        int advance(int from, int target) {
            int i = from;
            while (true) {
                int nextBlock = (i / block + 1) * block;
                if (nextBlock >= ids.length) break;
                comparisons++;
                if (ids[nextBlock] <= target) i = nextBlock; else break;
            }
            while (i < ids.length) { comparisons++; if (ids[i] >= target) break; i++; }
            return i;
        }
    }

    static long lastComparisons;

    static int intersectLinear(int[] a, int[] b) {
        int i = 0, j = 0, found = 0;
        long cmp = 0;
        while (i < a.length && j < b.length) {
            cmp++;
            if (a[i] < b[j]) i++;
            else if (a[i] > b[j]) j++;
            else { found++; i++; j++; }
        }
        lastComparisons = cmp;
        return found;
    }

    // Walk the SHORT list; for each id, advance in the long one using its skips.
    static int intersectSkipping(int[] shortList, SkipList longList) {
        int i = 0, found = 0;
        for (int id : shortList) {
            i = longList.advance(i, id);
            if (i == longList.ids.length) break;
            if (longList.ids[i] == id) found++;
        }
        return found;
    }

    static int[] sortedIds(Random rnd, int n, int maxGap) {
        int[] out = new int[n];
        int x = 0;
        for (int k = 0; k < n; k++) { x += 1 + rnd.nextInt(maxGap); out[k] = x; }
        return out;
    }

    // Time a task after warm-up (L16): best of the last 20 of 40 runs.
    static double best(IntSupplier task) {
        double best = Double.MAX_VALUE;
        for (int run = 0; run < 40; run++) {
            long t = System.nanoTime();
            task.getAsInt();
            if (run >= 20) best = Math.min(best, (System.nanoTime() - t) / 1e6);
        }
        return best;
    }

    public static void main(String[] args) {
        Random rnd = new Random(42);
        int[] common = sortedIds(rnd, 1_000_000, 39);    // a common word: 1M docs, ids up to ~20M
        int[] rare = sortedIds(rnd, 1_000, 39_999);      // a rare word: 1,000 docs over the same range
        int found = intersectLinear(common, rare);
        System.out.printf(Locale.ROOT, "linear merge:      %d matches, %,d comparisons%n", found, lastComparisons);
        for (int block : new int[] {128, 1_000}) {
            SkipList skips = new SkipList(common, block);
            int f = intersectSkipping(rare, skips);
            System.out.printf(Locale.ROOT, "skips every %5d: %d matches, %,d comparisons%n", block, f, skips.comparisons);
        }
        System.out.printf(Locale.ROOT, "time: linear %.3f ms, skips(128) %.3f ms%n",
            best(() -> intersectLinear(common, rare)), best(() -> intersectSkipping(rare, new SkipList(common, 128))));
    }
}
