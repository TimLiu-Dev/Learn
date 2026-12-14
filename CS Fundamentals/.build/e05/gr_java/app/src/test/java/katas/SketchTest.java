package katas;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class SketchTest {
    static List<String> skewed(int n, Random rnd) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add("k" + (int) Math.floor(5000 * Math.pow(rnd.nextDouble(), 3.0)));
        return out;
    }

    @Test void countMinNeverUnderestimates() {
        CountMin cm = new CountMin(0.001, 0.01);
        Map<String, Integer> exact = new HashMap<>();
        for (String k : skewed(100_000, new Random(5))) { cm.add(k); exact.merge(k, 1, Integer::sum); }
        for (var e : exact.entrySet()) assertTrue(cm.estimate(e.getKey()) >= e.getValue(), e.getKey());
    }

    @Test void countMinIsWithinEpsilonNForAllButDeltaOfTheKeys() {
        CountMin cm = new CountMin(0.001, 0.01);
        Map<String, Integer> exact = new HashMap<>();
        for (String k : skewed(100_000, new Random(5))) { cm.add(k); exact.merge(k, 1, Integer::sum); }
        long bad = exact.entrySet().stream().filter(e -> cm.estimate(e.getKey()) - e.getValue() > 0.001 * 100_000).count();
        assertTrue(bad <= 0.01 * exact.size(), bad + " of " + exact.size() + " keys over the bound");
    }

    @Test void hyperLogLogIsWithin3StandardErrorsOn10SeededSets() {
        Random rnd = new Random(5);
        for (int t = 0; t < 10; t++) {
            Set<String> ids = new HashSet<>();
            Hll h = new Hll(14);
            while (ids.size() < 50_000) { String id = "id-" + rnd.nextLong(); ids.add(id); h.add(id); }
            double err = Math.abs(h.estimate() - ids.size()) / ids.size();
            assertTrue(err < 3 * 1.04 / 128, "set " + t + ": error " + 100 * err + "%");
        }
    }

    @Test void hyperLogLogIgnoresRepeats() {
        Hll once = new Hll(12), many = new Hll(12);
        for (int i = 0; i < 1_000; i++) { once.add("u" + i); for (int r = 0; r < 5; r++) many.add("u" + i); }
        assertEquals(once.estimate(), many.estimate());
    }

    @Test void mergingEqualsOneSketchOfTheUnion() {
        Hll a = new Hll(12), b = new Hll(12), both = new Hll(12);
        for (int i = 0; i < 30_000; i++) { a.add("u" + i); both.add("u" + i); }
        for (int i = 20_000; i < 50_000; i++) { b.add("u" + i); both.add("u" + i); }
        assertEquals(both.estimate(), a.merge(b).estimate());
    }

    @Test void heavyHittersFindTheTrueTop10AndNeverUndercount() {
        HeavyHitters hitters = new HeavyHitters(10);
        Map<String, Integer> exact = new HashMap<>();
        App.clickstream(200_000, 7, e -> { hitters.add(e.page()); exact.merge(e.page(), 1, Integer::sum); });
        Set<String> truth = new HashSet<>();
        exact.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(10).forEach(e -> truth.add(e.getKey()));
        Set<String> got = new HashSet<>();
        for (var e : hitters.top()) { got.add(e.getKey()); assertTrue(e.getValue() >= exact.get(e.getKey()), e.getKey()); }
        assertEquals(truth, got);
    }

    @Test void theHeapNeverHoldsMoreThanKKeys() {
        HeavyHitters hitters = new HeavyHitters(5);
        int[] i = {0};
        App.clickstream(20_000, 9, e -> {
            hitters.add(e.page());
            assertTrue(hitters.heapSize() <= 5, "after event " + i[0]++);
        });
    }
}
