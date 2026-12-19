// mm.c's allocator, block for block, over an int[] of 8-byte words, so the numbers match the C run.
public class Frag {
    static final int WORD = 8, MIN_BLOCK = 32, ARENA = 1 << 17;

    static class Heap {
        private final int[] words = new int[ARENA / WORD];   // only headers and footers are stored
        private final int lo = WORD, hi = ARENA - WORD;
        private final boolean bestFit;
        int highWater = lo;

        Heap(boolean bestFit) { this.bestFit = bestFit; mark(lo, hi - lo, false); }

        private int sizeOf(int b) { return words[b / WORD] & ~1; }
        private boolean used(int b) { return (words[b / WORD] & 1) == 1; }
        private void mark(int b, int size, boolean used) {
            int tag = size | (used ? 1 : 0);
            words[b / WORD] = tag;                          // header
            words[(b + size - WORD) / WORD] = tag;          // footer
        }

        private int find(int need) {                        // 0 when nothing fits
            int best = 0;
            for (int b = lo; b < hi; b += sizeOf(b)) {
                if (used(b) || sizeOf(b) < need) continue;
                if (!bestFit) return b;
                if (best == 0 || sizeOf(b) < sizeOf(best)) best = b;
            }
            return best;
        }

        int malloc(int n) {                                 // returns the payload address, 0 for NULL
            int need = (n + 2 * WORD + 15) & ~15;
            int b = find(need);
            if (b == 0) return 0;
            int have = sizeOf(b);
            if (have - need >= MIN_BLOCK) { mark(b, need, true); mark(b + need, have - need, false); }
            else mark(b, have, true);
            highWater = Math.max(highWater, b + sizeOf(b));
            return b + WORD;
        }

        void free(int p) {
            int b = p - WORD, size = sizeOf(b);
            if (b + size < hi && !used(b + size)) size += sizeOf(b + size);
            if (b > lo && !used(b - WORD)) { b -= sizeOf(b - WORD); size += sizeOf(b); }
            mark(b, size, false);
        }

        int check() {
            int bad = 0; boolean prevFree = false;
            for (int b = lo; b < hi; b += sizeOf(b)) {
                if (words[b / WORD] != words[(b + sizeOf(b) - WORD) / WORD]) bad++;
                if (!used(b) && prevFree) bad++;
                prevFree = !used(b);
            }
            return bad;
        }
    }

    static int rng;
    static int next() { rng ^= rng << 13; rng ^= rng >>> 17; rng ^= rng << 5; return rng; }
    static int nextBelow(int n) { return Integer.remainderUnsigned(next(), n); }   // C's uint32_t % n

    static void frag(boolean bestFit, String name, int seed) {
        Heap heap = new Heap(bestFit);
        rng = seed;
        int[] slot = new int[64], len = new int[64];
        int live = 0, peak = 0, fails = 0;
        for (int i = 0; i < 20000; i++) {
            int s = nextBelow(64);
            if (slot[s] != 0) { heap.free(slot[s]); live -= len[s]; slot[s] = 0; continue; }
            int n = nextBelow(8) == 0 ? 256 + nextBelow(1792) : 8 + nextBelow(120);
            slot[s] = heap.malloc(n);
            if (slot[s] == 0) { fails++; continue; }
            len[s] = n; live += n;
            peak = Math.max(peak, live);
        }
        int hw = heap.highWater - WORD;
        System.out.printf("  %-9s peak live %6d B, high water %6d B, overhead x%.2f, failed %d, check %d%n",
            name, peak, hw, (double) hw / peak, fails, heap.check());
    }

    public static void main(String[] args) {
        for (int seed = 1; seed <= 5; seed++) {
            System.out.println("seed " + seed);
            frag(false, "first fit", seed);
            frag(true, "best fit", seed);
        }
    }
}
