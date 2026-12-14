import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Practice {
    // Given: lowercase runs of letters and digits are the words.
    static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        for (String t : text.toLowerCase().split("[^a-z0-9]+")) if (!t.isEmpty()) out.add(t);
        return out;
    }

    // term -> ids of the documents containing it: 1-based, ascending, each id once
    static Map<String, List<Integer>> buildIndex(List<String> docs) {
        Map<String, List<Integer>> index = new HashMap<>();
        for (int i = 0; i < docs.size(); i++)
            for (String t : new LinkedHashSet<>(tokens(docs.get(i))))      // a set: once per document
                index.computeIfAbsent(t, k -> new ArrayList<>()).add(i + 1);
        return index;
    }

    // Both lists are sorted. Walk them together; don't call contains.
    static List<Integer> intersect(List<Integer> a, List<Integer> b) {
        List<Integer> out = new ArrayList<>();
        int i = 0, j = 0;
        while (i < a.size() && j < b.size()) {
            int x = a.get(i), y = b.get(j);
            if (x < y) i++;
            else if (x > y) j++;
            else { out.add(x); i++; j++; }
        }
        return out;
    }

    // Every query term must appear. No terms or an unknown term: empty.
    static List<Integer> search(Map<String, List<Integer>> index, String query) {
        List<List<Integer>> lists = new ArrayList<>();
        for (String t : tokens(query)) lists.add(index.getOrDefault(t, List.of()));
        lists.sort(Comparator.comparingInt(List::size));                   // shortest first
        return lists.stream().reduce(Practice::intersect).orElse(List.of());
    }

    // CHECKS
    public static void main(String[] args) {
        List<String> docs = List.of(
            "A secret society summons a dragon to take over the city.",
            "A hobbit and thirteen dwarves face a dragon.",
            "Dragon, dragon, DRAGON! A small city panics.",
            "How to grow snapdragons in a small garden.");
        Map<String, List<Integer>> index;
        try { index = buildIndex(docs); } catch (Exception e) { System.out.println("FAIL buildIndex: threw " + e); index = Map.of(); }
        var ix = index;
        check("postings for dragon", List.of(1, 2, 3), () -> ix.get("dragon"));
        check("postings for city", List.of(1, 3), () -> ix.get("city"));
        check("postings for a", List.of(1, 2, 3, 4), () -> ix.get("a"));
        check("snapdragons is its own term", List.of(4), () -> ix.get("snapdragons"));
        check("no term snap", null, () -> ix.get("snap"));
        check("intersect", List.of(3, 7), () -> intersect(List.of(1, 3, 5, 7), List.of(2, 3, 4, 7, 9)));
        check("intersect with an empty list", List.of(), () -> intersect(List.of(), List.of(1, 2)));
        check("intersect, different lengths", List.of(9), () -> intersect(List.of(9), List.of(1, 2, 3, 4, 5, 6, 7, 8, 9)));
        check("intersect, ids above 127", List.of(1000), () -> intersect(List.of(5, 1000), List.of(1000, 2000)));
        check("search dragon city", List.of(1, 3), () -> search(ix, "dragon city"));
        check("search SMALL City dragon", List.of(3), () -> search(ix, "SMALL City dragon"));
        check("an unknown word", List.of(), () -> search(ix, "dragon wizard"));
        check("an empty query", List.of(), () -> search(ix, "  ...  "));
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
