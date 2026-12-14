import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Exercise: an OR search, ranked by how many of the query's words each document contains.
public class Ranked {
    static final List<String> BLURBS = List.of(
        "A secret society summons a dragon to take over the city of Ankh-Morpork.",
        "A hobbit joins thirteen dwarves to win back their mountain home from a dragon.",
        "A writer in 1976 California is pulled back in time to a Maryland plantation.",
        "A woman crosses a broken continent to find her daughter as the world ends.",
        "A novice learns that his god is now a small tortoise with very few believers.",
        "A young wizard sets loose a shadow and hunts it across the islands, meeting a dragon.",
        "A physicist leaves his anarchist moon to visit the rich planet his people fled.",
        "How to grow foxgloves, snapdragons and hollyhocks in a small city garden.");

    static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        for (String t : text.toLowerCase().split("[^a-z0-9]+")) if (!t.isEmpty()) out.add(t);
        return out;
    }

    // term -> doc ids, the same index as Inverted.java
    static final Map<String, List<Integer>> POSTINGS = new HashMap<>();
    static {
        for (int i = 0; i < BLURBS.size(); i++)
            for (String t : new LinkedHashSet<>(tokens(BLURBS.get(i))))
                POSTINGS.computeIfAbsent(t, k -> new ArrayList<>()).add(i + 1);
    }

    static List<Map.Entry<Integer, Integer>> ranked(String query) {
        Map<Integer, Integer> hits = new HashMap<>();                    // doc id -> query words it contains
        for (String term : new LinkedHashSet<>(tokens(query)))
            for (int doc : POSTINGS.getOrDefault(term, List.of())) hits.merge(doc, 1, Integer::sum);
        return hits.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .toList();
    }

    public static void main(String[] args) {
        for (String q : List.of("small city dragon", "wizard", "the moon", "City city CITY"))
            System.out.printf("%-19s -> %s%n", "\"" + q + "\"",
                    ranked(q).stream().map(e -> e.getKey() + " (" + e.getValue() + ")").collect(Collectors.joining(", ")));
    }
}
