import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Inverted {
    // The same eight blurbs as fts.sql. Document ids start at 1, like SQLite rowids.
    static final List<String> BLURBS = List.of(
        "A secret society summons a dragon to take over the city of Ankh-Morpork.",
        "A hobbit joins thirteen dwarves to win back their mountain home from a dragon.",
        "A writer in 1976 California is pulled back in time to a Maryland plantation.",
        "A woman crosses a broken continent to find her daughter as the world ends.",
        "A novice learns that his god is now a small tortoise with very few believers.",
        "A young wizard sets loose a shadow and hunts it across the islands, meeting a dragon.",
        "A physicist leaves his anarchist moon to visit the rich planet his people fled.",
        "How to grow foxgloves, snapdragons and hollyhocks in a small city garden.");

    // Tokenising decides what a "word" is: here, lowercase runs of letters and digits.
    static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        for (String t : text.toLowerCase().split("[^a-z0-9]+")) if (!t.isEmpty()) out.add(t);
        return out;
    }

    static final class InvertedIndex {
        private final Map<String, List<Integer>> postings = new TreeMap<>();   // term -> doc ids, ascending
        InvertedIndex(List<String> docs) {
            for (int i = 0; i < docs.size(); i++)
                for (String t : new LinkedHashSet<>(tokens(docs.get(i))))
                    postings.computeIfAbsent(t, k -> new ArrayList<>()).add(i + 1);   // ids arrive in order
        }
        int terms() { return postings.size(); }
        List<Integer> postings(String term) { return postings.getOrDefault(term, List.of()); }

        // AND query: intersect the postings lists, shortest first, so the work shrinks at every step.
        List<Integer> search(String query) {
            return tokens(query).stream().map(this::postings).sorted(Comparator.comparingInt(List::size))
                    .reduce(Inverted::intersect).orElse(List.of());
        }
    }

    // Two sorted lists, two pointers (L50): O(a + b), never O(a × b).
    static List<Integer> intersect(List<Integer> a, List<Integer> b) {
        List<Integer> out = new ArrayList<>();
        int i = 0, j = 0;
        while (i < a.size() && j < b.size()) {
            int x = a.get(i), y = b.get(j);          // unboxed: comparing two Integer objects with == would be a bug (L5)
            if (x < y) i++;
            else if (x > y) j++;
            else { out.add(x); i++; j++; }
        }
        return out;
    }

    public static void main(String[] args) {
        var index = new InvertedIndex(BLURBS);
        System.out.println(BLURBS.size() + " documents, " + index.terms() + " distinct terms");
        for (String t : List.of("dragon", "city", "a", "snap")) System.out.printf("postings %-7s %s%n", t, index.postings(t));
        for (String q : List.of("dragon", "Dragon CITY", "small city", "wizard tortoise"))
            System.out.printf("search %-17s -> %s%n", "\"" + q + "\"", index.search(q));
        List<Integer> scan = new ArrayList<>();
        for (int i = 0; i < BLURBS.size(); i++) if (BLURBS.get(i).toLowerCase().contains("dragon")) scan.add(i + 1);
        System.out.println("substring scan for dragon -> " + scan + "   (reads every character of every document)");
    }
}
