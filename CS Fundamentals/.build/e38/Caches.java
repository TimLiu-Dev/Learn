import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// A set-associative cache with LRU replacement, fed address traces recorded from real loops.
public class Caches {
    static class Cache {
        final int sizeBytes, blockBytes, ways, sets;
        private final long[][] tags;                     // each set: most recently used first
        long hits, misses;

        Cache(int sizeBytes, int blockBytes, int ways) {
            this.sizeBytes = sizeBytes; this.blockBytes = blockBytes; this.ways = ways;
            sets = sizeBytes / (blockBytes * ways);
            tags = new long[sets][ways];
            for (long[] row : tags) Arrays.fill(row, -1L);
        }

        boolean access(long address) {
            long block = address / blockBytes;           // drop the offset bits
            long[] row = tags[(int) (block % sets)];     // index bits pick the set
            long tag = block / sets;                     // the rest is the tag
            int i = 0;
            while (i < ways && row[i] != tag) i++;
            boolean hit = i < ways;
            if (!hit) i = ways - 1;                      // miss: evict the least recently used
            for (int k = i; k >= 1; k--) row[k] = row[k - 1];
            row[0] = tag;
            if (hit) hits++; else misses++;
            return hit;
        }

        double hitRate() { return 100.0 * hits / (hits + misses); }
    }

    // Traces: the byte addresses a loop touches, in order. Arrays of 4-byte ints, 8-byte doubles.
    static List<Long> rowMajor(int n) {
        List<Long> t = new ArrayList<>();
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) t.add(4L * (i * n + j));
        return t;
    }

    static List<Long> columnMajor(int n) {
        List<Long> t = new ArrayList<>();
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) t.add(4L * (i * n + j));
        return t;
    }

    static List<Long> twoArrays(int n, long gap) {       // a[i] += b[i], with b placed gap bytes after a
        List<Long> t = new ArrayList<>();
        for (int i = 0; i < n; i++) { t.add(gap + 4L * i); t.add(4L * i); t.add(4L * i); }
        return t;
    }

    static List<Long> matmul(int n, boolean ikj) {       // C += A * B, n x n doubles, A at 0, B and C after it
        List<Long> t = new ArrayList<>();
        long a = 0, b = 8L * n * n, c = 16L * n * n;
        for (int i = 0; i < n; i++) for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) {
            int k = ikj ? x : y, j = ikj ? y : x;
            t.add(a + 8L * (i * n + k)); t.add(b + 8L * (k * n + j));
            t.add(c + 8L * (i * n + j)); t.add(c + 8L * (i * n + j));
        }
        return t;
    }

    public static void main(String[] args) {
        Map<String, List<Long>> traces = new LinkedHashMap<>();
        traces.put("row-major 128x128 int", rowMajor(128));
        traces.put("column-major 128x128 int", columnMajor(128));
        traces.put("a[i] += b[i], 8 KiB apart", twoArrays(2048, 8192));
        traces.put("a[i] += b[i], 8.0625 KiB apart", twoArrays(2048, 8192 + 64));
        traces.put("matmul 64x64 double, ijk", matmul(64, false));
        traces.put("matmul 64x64 double, ikj", matmul(64, true));
        int[] ways = {1, 2, 4, 128};                     // 128 ways = one set = fully associative
        System.out.println("8 KiB cache, 64-byte blocks: hit rate %");
        System.out.printf("%-32s%9s%9s%9s%9s%n", "trace", "direct", "2-way", "4-way", "full");
        for (var e : traces.entrySet()) {
            System.out.printf("%-32s", e.getKey());
            for (int w : ways) {
                Cache c = new Cache(8192, 64, w);
                for (long addr : e.getValue()) c.access(addr);
                System.out.printf("%9.1f", c.hitRate());
            }
            System.out.println();
        }
    }
}
