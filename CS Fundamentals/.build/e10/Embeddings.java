import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class Embeddings {
    // cos(a, b) = a.b / (|a| |b|): 1 means same direction, 0 unrelated, -1 opposite.
    static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i]; }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public static void main(String[] args) {
        // Hand-made 3-D toy vectors. Real embeddings are learned, have hundreds or thousands of
        // dimensions, and no dimension has a human meaning like "royalty".
        Map<String, double[]> words = new LinkedHashMap<>();
        words.put("king", new double[] {0.9, 0.5, 0.7});
        words.put("queen", new double[] {0.7, 0.35, 0.9});
        words.put("man", new double[] {0.3, 0.5, 0.1});
        words.put("woman", new double[] {0.3, 0.4, 0.12});
        words.put("prince", new double[] {0.8, 0.6, 0.5});
        words.put("apple", new double[] {0.1, 0.2, 0.9});
        System.out.println("cos(king, queen)=" + sim(words, "king", "queen") + "  cos(king, apple)=" + sim(words, "king", "apple")
            + "  cos(man, woman)=" + sim(words, "man", "woman"));

        // king - man + woman
        double[] target = new double[3];
        for (int i = 0; i < 3; i++) target[i] = words.get("king")[i] - words.get("man")[i] + words.get("woman")[i];
        List<String> ranked = new ArrayList<>(words.keySet());
        ranked.sort(Comparator.comparingDouble((String w) -> cosine(words.get(w), target)).reversed());
        System.out.println("nearest to king - man + woman: " + ranked.stream()
            .map(w -> String.format(Locale.ROOT, "%s %.3f", w, cosine(words.get(w), target))).collect(Collectors.joining(", ")));
        System.out.println("best, inputs allowed:  " + ranked.get(0));
        System.out.println("best, inputs excluded: " + ranked.stream().filter(w -> !Set.of("king", "man", "woman").contains(w)).findFirst().orElseThrow());
    }

    static String sim(Map<String, double[]> words, String a, String b) {
        return String.format(Locale.ROOT, "%.3f", cosine(words.get(a), words.get(b)));
    }
}
