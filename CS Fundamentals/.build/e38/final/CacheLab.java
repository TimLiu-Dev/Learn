import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

// A parameterised cache + branch predictor simulator that sweeps its parameters and writes a report.
public class CacheLab {
    static class Cache {
        private final int blockBytes, ways, sets;
        private final long[][] tags;                                     // most recently used first
        private long hits, total;
        Cache(int sizeBytes, int blockBytes, int ways) {
            this.blockBytes = blockBytes; this.ways = ways;
            sets = sizeBytes / (blockBytes * ways);
            tags = new long[sets][ways];
            for (long[] row : tags) Arrays.fill(row, -1L);
        }
        void access(long address) {
            long block = address / blockBytes;
            long[] row = tags[(int) (block % sets)];
            long tag = block / sets;
            int i = 0;
            while (i < ways && row[i] != tag) i++;
            if (i < ways) hits++; else i = ways - 1;
            for (int k = i; k >= 1; k--) row[k] = row[k - 1];
            row[0] = tag;
            total++;
        }
        double hitRate() { return 100.0 * hits / total; }
    }

    static class Gshare {
        private final int[] counters;
        private final int mask, historyMask;
        private int history, right, total;
        Gshare(int tableBits, int historyBits) {
            counters = new int[1 << tableBits];
            Arrays.fill(counters, 2);
            mask = (1 << tableBits) - 1;
            historyMask = (1 << historyBits) - 1;
        }
        void step(int pc, boolean taken) {
            int i = (pc ^ history) & mask;
            if ((counters[i] >= 2) == taken) right++;
            total++;
            counters[i] = taken ? Math.min(3, counters[i] + 1) : Math.max(0, counters[i] - 1);
            history = ((history << 1) | (taken ? 1 : 0)) & historyMask;
        }
        double accuracy() { return 100.0 * right / total; }
    }

    static long[] matmulTrace(int n, boolean ikj) {                      // C += A * B over n x n doubles
        long[] t = new long[4 * n * n * n];
        int p = 0;
        long b = 8L * n * n, c = 16L * n * n;
        for (int i = 0; i < n; i++) for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) {
            int k = ikj ? x : y, j = ikj ? y : x;
            t[p++] = 8L * (i * n + k); t[p++] = b + 8L * (k * n + j); t[p++] = c + 8L * (i * n + j); t[p++] = c + 8L * (i * n + j);
        }
        return t;
    }

    record Branch(int pc, boolean taken) {}

    static List<Branch> branchTrace() {                                  // three branches, interleaved
        List<Branch> t = new ArrayList<>();
        Random rnd = new Random(7);
        for (int i = 0; i < 3000; i++) {
            for (int j = 0; j <= 4; j++) t.add(new Branch(1, j < 4));    // a loop that runs 4 times
            t.add(new Branch(2, i % 2 == 0));                            // alternating
            t.add(new Branch(3, rnd.nextInt(256) >= 128));               // data-dependent, random
        }
        return t;
    }

    static double run(long[] trace, int kib, int ways) {
        Cache c = new Cache(kib * 1024, 64, ways);
        for (long a : trace) c.access(a);
        return c.hitRate();
    }

    public static void main(String[] args) {
        int[] sizes = {2, 4, 8, 16, 32}, ways = {1, 2, 4, 8};
        for (boolean ikj : new boolean[] {false, true}) {
            long[] trace = matmulTrace(48, ikj);
            System.out.println("matmul 48x48 " + (ikj ? "ikj" : "ijk") + ", 64-byte blocks: hit rate %");
            StringBuilder head = new StringBuilder(String.format("%8s", "size"));
            for (int w : ways) head.append(String.format("%8s", w + "-way"));
            System.out.println(head);
            for (int kib : sizes) {
                StringBuilder row = new StringBuilder(String.format("%6d K", kib));
                for (int w : ways) row.append(String.format("%8.1f", run(trace, kib, w)));
                System.out.println(row);
            }
            String smallest = "none up to 32 KiB";
            for (int kib : sizes) if (run(trace, kib, 8) >= 95) { smallest = kib + " KiB"; break; }
            System.out.println("smallest 8-way cache with >= 95%: " + smallest + "\n");
        }

        List<Branch> branches = branchTrace();
        System.out.println("gshare, 4096 counters: accuracy by history length");
        int bestBits = 0; double best = -1;
        for (int h = 0; h <= 12; h += 2) {
            Gshare g = new Gshare(12, h);
            for (Branch b : branches) g.step(b.pc(), b.taken());
            System.out.printf("%2d history bits: %5.1f%%%n", h, g.accuracy());
            if (g.accuracy() > best) { best = g.accuracy(); bestBits = h; }
        }
        System.out.printf("best: %d bits (%.1f%%); the random branch caps it below 100%%%n", bestBits, best);
    }
}
