// Find every occurrence of many patterns of different lengths: one rolling pass per
// distinct length, each window looked up in a map of that length's pattern hashes.
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class MultiRk {
    static final long P = 1_000_000_007L;
    static final long B = 131_071L;                      // a fixed base is fine here: we verify every hit

    static long hash(String s, int from, int len) {
        long h = 0;
        for (int i = from; i < from + len; i++) h = (h * B + s.charAt(i)) % P;
        return h;
    }

    static Map<String, List<Integer>> findAll(String text, List<String> patterns) {
        Map<String, List<Integer>> found = new LinkedHashMap<>();
        for (String p : patterns) found.put(p, new ArrayList<>());
        Map<Integer, List<String>> byLength = patterns.stream().distinct().collect(Collectors.groupingBy(String::length));
        for (var e : byLength.entrySet()) {
            int len = e.getKey();
            if (len == 0 || len > text.length()) continue;
            Map<Long, List<String>> byHash = e.getValue().stream().collect(Collectors.groupingBy(p -> hash(p, 0, len)));
            long high = 1;
            for (int i = 0; i < len - 1; i++) high = high * B % P;
            long h = hash(text, 0, len);
            for (int i = 0; i <= text.length() - len; i++) {
                if (i > 0) h = ((h - text.charAt(i - 1) * high % P + P) % P * B + text.charAt(i + len - 1)) % P;
                List<String> candidates = byHash.get(h);
                if (candidates == null) continue;
                for (String p : candidates) if (text.regionMatches(i, p, 0, len)) found.get(p).add(i);
            }
        }
        return found;
    }

    public static void main(String[] args) throws Exception {
        System.out.println(findAll("abracadabra", List.of("abra", "cad", "a", "zzz")));
        String book = Files.readString(Path.of("data/alice.txt"));
        List<String> phrases = List.of("Cheshire Cat", "Mock Turtle", "Queen", "off with her head", "Off with her head", "treacle");
        long t0 = System.nanoTime();
        Map<String, List<Integer>> r = findAll(book, phrases);
        double ms = (System.nanoTime() - t0) / 1e6;
        for (String p : phrases) {
            int count = 0;
            for (int i = book.indexOf(p); i >= 0; i = book.indexOf(p, i + 1)) count++;
            System.out.printf("%-18s %3d (indexOf: %d)%n", p, r.get(p).size(), count);
        }
        System.out.printf("%d phrases, %d distinct lengths, %.1f ms%n", phrases.size(),
                phrases.stream().map(String::length).distinct().count(), ms);
    }
}
