import java.nio.charset.StandardCharsets;
import java.util.*;

public class Practice {
    static long hash64(String s) {                          // FNV-1a, then fmix64 (L56)
        long h = 0xcbf29ce484222325L;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) { h ^= b & 0xff; h *= 0x100000001b3L; }
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    static final class CountMin {
        final int w, d;
        final int[][] table;

        CountMin(double epsilon, double delta) {
            w = (int) Math.ceil(Math.E / epsilon);
            d = (int) Math.ceil(Math.log(1 / delta));
            table = new int[d][w];
        }

        // The key's counter in this row: h1 + row * h2 (Kirsch & Mitzenmacher).
        int column(int row, String key) {
            long h = hash64(key);
            return Math.floorMod((int) h + row * (int) (h >>> 32), w);
        }

        void add(String key) {
            for (int row = 0; row < d; row++) table[row][column(row, key)]++;
        }

        int estimate(String key) {
            int min = Integer.MAX_VALUE;
            for (int row = 0; row < d; row++) min = Math.min(min, table[row][column(row, key)]);
            return min;
        }
    }

    // CHECKS
    static List<String> stream() {      // 20,000 events over about 2,000 keys, skewed: low numbers are far more common
        Random rnd = new Random(5);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 20_000; i++) out.add("k" + (int) Math.floor(2000 * Math.pow(rnd.nextDouble(), 3.0)));
        return out;
    }

    public static void main(String[] args) {
        check("an empty sketch estimates 0", 0, () -> new CountMin(0.01, 0.01).estimate("anything"));
        check("a lone key is counted exactly", 5, () -> {
            CountMin cm = new CountMin(0.01, 0.01);
            for (int i = 0; i < 5; i++) cm.add("x");
            return cm.estimate("x");
        });
        CountMin cm = new CountMin(0.01, 0.01);
        Map<String, Integer> exact = new HashMap<>();
        check("never underestimates", "never under", () -> {
            for (String k : stream()) { cm.add(k); exact.merge(k, 1, Integer::sum); }
            for (var e : exact.entrySet())
                if (cm.estimate(e.getKey()) < e.getValue()) return e.getKey() + ": exact " + e.getValue() + ", estimate " + cm.estimate(e.getKey());
            return "never under";
        });
        check("over by more than epsilon n for at most delta of the keys", true, () -> {
            long over = exact.entrySet().stream().filter(e -> cm.estimate(e.getKey()) - e.getValue() > 0.01 * 20_000).count();
            return !exact.isEmpty() && over <= 0.01 * exact.size();
        });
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
