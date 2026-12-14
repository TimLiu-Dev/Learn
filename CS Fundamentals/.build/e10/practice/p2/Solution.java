import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Practice {
    record Pair(String a, String b) {}

    // Count adjacent symbol pairs, weighted by word frequency. Use a LinkedHashMap.
    static Map<Pair, Integer> countPairs(Map<List<String>, Integer> vocab) {
        Map<Pair, Integer> counts = new LinkedHashMap<>();
        for (var e : vocab.entrySet()) {
            List<String> s = e.getKey();
            for (int i = 0; i < s.size() - 1; i++) counts.merge(new Pair(s.get(i), s.get(i + 1)), e.getValue(), Integer::sum);
        }
        return counts;
    }

    // Replace each (a, b) in symbols with the single symbol a + b, left to right, without overlaps.
    static List<String> merge(List<String> symbols, Pair pair) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < symbols.size()) {
            if (i + 1 < symbols.size() && symbols.get(i).equals(pair.a()) && symbols.get(i + 1).equals(pair.b())) {
                out.add(pair.a() + pair.b());
                i += 2;
            } else {
                out.add(symbols.get(i));
                i += 1;
            }
        }
        return out;
    }

    // CHECKS
    static List<String> w(String s) { return List.of(s.split(" ")); }

    static List<Pair> learn(Map<String, Integer> words, int n) {
        Map<List<String>, Integer> vocab = new LinkedHashMap<>();
        words.forEach((word, f) -> { List<String> s = new ArrayList<>(); for (char c : word.toCharArray()) s.add("" + c); s.add("</w>"); vocab.put(s, f); });
        List<Pair> merges = new ArrayList<>();
        for (int m = 0; m < n; m++) {
            Pair best = null; int bestCount = 0;
            for (var e : countPairs(vocab).entrySet()) if (e.getValue() > bestCount) { best = e.getKey(); bestCount = e.getValue(); }
            if (best == null) break;
            merges.add(best);
            Map<List<String>, Integer> next = new LinkedHashMap<>();
            for (var e : vocab.entrySet()) next.put(merge(e.getKey(), best), e.getValue());
            vocab.clear(); vocab.putAll(next);
        }
        return merges;
    }

    public static void main(String[] args) {
        check("pairs are weighted by word frequency", "7 5 2 6", () -> {
            Map<List<String>, Integer> vocab = new LinkedHashMap<>();
            vocab.put(w("l o w </w>"), 5); vocab.put(w("l o w e r </w>"), 2);
            Map<Pair, Integer> c = countPairs(vocab);
            return c.get(new Pair("l", "o")) + " " + c.get(new Pair("w", "</w>")) + " " + c.get(new Pair("e", "r")) + " " + c.size();
        });
        check("merge joins every occurrence", w("lo w lo w </w>"), () -> merge(w("l o w l o w </w>"), new Pair("l", "o")));
        check("merge scans left to right without overlaps", w("aa a </w>"), () -> merge(w("a a a </w>"), new Pair("a", "a")));
        check("the paper's example learns es, est, est end-of-word",
            List.of(new Pair("e", "s"), new Pair("es", "t"), new Pair("est", "</w>"), new Pair("l", "o")), () -> {
                Map<String, Integer> words = new LinkedHashMap<>();
                words.put("low", 5); words.put("lower", 2); words.put("newest", 6); words.put("widest", 3);
                return learn(words, 4);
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
