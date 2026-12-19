import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    static class Cache {
        final int blockBytes, ways, sets;
        final List<ArrayDeque<Long>> lines = new ArrayList<>();   // per set: tags, most recently used first
        int hits, misses;

        Cache(int sizeBytes, int blockBytes, int ways) {
            this.blockBytes = blockBytes; this.ways = ways;
            sets = sizeBytes / (blockBytes * ways);
            for (int i = 0; i < sets; i++) lines.add(new ArrayDeque<>());
        }

        boolean access(long address) {
            long block = address / blockBytes;
            ArrayDeque<Long> set = lines.get((int) (block % sets));
            long tag = block / sets;
            boolean hit = set.remove(tag);                  // found: take it out, to put it back in front
            if (hit) hits++;
            else {
                misses++;
                if (set.size() == ways) set.removeLast();   // evict the least recently used
            }
            set.addFirst(tag);
            return hit;
        }
    }

    // CHECKS
    static String run(Cache c, long... addresses) {
        StringBuilder sb = new StringBuilder();
        for (long a : addresses) sb.append(c.access(a) ? "H" : "M");
        return sb.toString();
    }

    public static void main(String[] args) {
        check("same block hits", "MHHM 2 2", () -> { var c = new Cache(1024, 64, 1); return run(c, 0, 8, 63, 64) + " " + c.hits + " " + c.misses; });
        check("direct-mapped conflict", "MMMM", () -> run(new Cache(1024, 64, 1), 0, 1024, 0, 1024));
        check("two ways", "MMHH", () -> run(new Cache(1024, 64, 2), 0, 512, 0, 512));
        check("LRU, not FIFO", "MMHMH M", () -> { var c = new Cache(1024, 64, 2); return run(c, 0, 512, 0, 1024, 0) + " " + run(c, 512); });
        check("address split", "[9]", () -> { var c = new Cache(8192, 64, 1); c.access(0x12345); return c.lines.get(13).toString(); });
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
