import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// Porter's own test files: 23,531 words and the stem his reference C code gives each one.
public class StemCompare {
    // Two words are "conflated" when a stemmer gives them the same stem. Count such pairs.
    static long pairs(List<String> keys) {
        return keys.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .values().stream().mapToLong(n -> n * (n - 1) / 2).sum();
    }

    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : "data";
        List<String> words = Files.readAllLines(Path.of(dir, "porter_voc.txt"));
        List<String> porter = Files.readAllLines(Path.of(dir, "porter_output.txt"));
        List<String> tiny = words.stream().map(Analyzer::stem).toList();

        List<String> joint = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) joint.add(porter.get(i) + "|" + tiny.get(i));
        long both = pairs(joint);
        System.out.printf("words %d   distinct stems: porter %d, tiny %d%n",
            words.size(), new HashSet<>(porter).size(), new HashSet<>(tiny).size());
        System.out.printf("pairs joined: porter %d, tiny %d, both %d%n", pairs(porter), pairs(tiny), both);
        System.out.printf(Locale.ROOT, "tiny joins %.1f%% of porter's pairs%n", 100.0 * both / pairs(porter));

        Map<String, Integer> at = new HashMap<>();
        for (int i = 0; i < words.size(); i++) at.put(words.get(i), i);
        for (String w : List.of("hope", "hopes", "hoping", "hop", "running", "ran", "speed", "news",
                                "happiness", "happily", "general", "generous", "university", "universe")) {
            int i = at.get(w);
            System.out.printf("%-12s tiny %-11s porter %s%n", w, tiny.get(i), porter.get(i));
        }
    }
}
