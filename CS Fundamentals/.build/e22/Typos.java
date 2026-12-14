import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Typos {
    // Character trigrams of a word, padded so the first and last letters count too: "lion" -> $li lio ion on$
    static Set<String> trigrams(String w) {
        String p = "$" + w + "$";
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i + 3 <= p.length(); i++) out.add(p.substring(i, i + 3));
        return out;
    }

    // Levenshtein distance by dynamic programming (L21), one row at a time.
    static int editDistance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int sub = prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                cur[j] = Math.min(sub, Math.min(prev[j] + 1, cur[j - 1] + 1));
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    record Candidate(String word, double jaccard, int edits) {}

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "../../projects/m2/corpus");
        Map<String, Integer> vocab = new HashMap<>();                   // word -> how often it occurs
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.sorted().toList())
                for (String w : Analyzer.terms(Files.readString(f), false)) vocab.merge(w, 1, Integer::sum);
        }
        Map<String, List<String>> gramIndex = new HashMap<>();          // trigram -> words containing it
        for (String w : new TreeSet<>(vocab.keySet()))
            for (String g : trigrams(w)) gramIndex.computeIfAbsent(g, k -> new ArrayList<>()).add(w);
        System.out.println(vocab.size() + " distinct words, " + gramIndex.size() + " distinct trigrams");

        for (String typo : List.of("tortise", "grashopper", "lyon", "wolfe", "shephard")) {
            Set<String> grams = trigrams(typo);
            Map<String, Integer> shared = new HashMap<>();              // candidate -> trigrams in common
            for (String g : grams) for (String w : gramIndex.getOrDefault(g, List.of())) shared.merge(w, 1, Integer::sum);
            List<Candidate> best = shared.entrySet().stream()
                .map(e -> new Candidate(e.getKey(),
                    (double) e.getValue() / (grams.size() + trigrams(e.getKey()).size() - e.getValue()),
                    editDistance(typo, e.getKey())))
                .filter(c -> c.jaccard() >= 0.2 && c.edits() <= 2)      // Jaccard first (cheap), then edits
                .sorted(Comparator.comparingInt(Candidate::edits)
                    .thenComparing(c -> vocab.get(c.word()), Comparator.reverseOrder()))
                .limit(3).toList();
            System.out.printf("%-10s %d candidates share a trigram -> %s%n", typo, shared.size(),
                best.stream().map(c -> String.format(Locale.ROOT, "%s (jaccard %.2f, %d edits, x%d)",
                    c.word(), c.jaccard(), c.edits(), vocab.get(c.word()))).collect(Collectors.joining(", ")));
        }
    }
}
