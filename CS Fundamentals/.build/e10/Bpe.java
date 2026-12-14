import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Bpe {
    // Byte-pair encoding (Sennrich et al. 2016): start from characters plus an end-of-word
    // marker, then repeatedly merge the most frequent adjacent pair into one new symbol.
    static final String END = "</w>";

    record Pair(String first, String second) {}

    static List<String> split(String word) {
        List<String> out = new ArrayList<>();
        for (char c : word.toCharArray()) out.add(String.valueOf(c));
        out.add(END);
        return out;
    }

    // Count adjacent pairs, weighted by word frequency. LinkedHashMap keeps first-seen order,
    // so ties go to the pair seen first.
    static Map<Pair, Integer> countPairs(Map<List<String>, Integer> vocab) {
        Map<Pair, Integer> counts = new LinkedHashMap<>();
        for (var e : vocab.entrySet()) {
            List<String> symbols = e.getKey();
            for (int i = 0; i < symbols.size() - 1; i++)
                counts.merge(new Pair(symbols.get(i), symbols.get(i + 1)), e.getValue(), Integer::sum);
        }
        return counts;
    }

    // Replace every occurrence of the pair (a, b) in one word with the single symbol ab.
    static List<String> merge(List<String> symbols, Pair pair) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < symbols.size()) {
            if (i < symbols.size() - 1 && symbols.get(i).equals(pair.first()) && symbols.get(i + 1).equals(pair.second())) {
                out.add(pair.first() + pair.second());
                i += 2;
            } else {
                out.add(symbols.get(i));
                i += 1;
            }
        }
        return out;
    }

    static List<Pair> learn(Map<String, Integer> words, int merges) {
        Map<List<String>, Integer> vocab = new LinkedHashMap<>();
        words.forEach((w, f) -> vocab.put(split(w), f));
        List<Pair> learned = new ArrayList<>();
        for (int m = 0; m < merges; m++) {
            Pair best = null;
            int bestCount = 0;
            for (var e : countPairs(vocab).entrySet())
                if (e.getValue() > bestCount) { best = e.getKey(); bestCount = e.getValue(); }
            if (best == null) break;
            System.out.println("merge " + (learned.size() + 1) + ": " + best.first() + " + " + best.second() + " (seen " + bestCount + " times)");
            learned.add(best);
            Map<List<String>, Integer> next = new LinkedHashMap<>();
            for (var e : vocab.entrySet()) next.put(merge(e.getKey(), best), e.getValue());
            vocab.clear();
            vocab.putAll(next);
        }
        return learned;
    }

    // Tokenise a new word by replaying the merges in the order they were learned.
    static List<String> encode(String word, List<Pair> merges) {
        List<String> symbols = split(word);
        for (Pair p : merges) symbols = merge(symbols, p);
        return symbols;
    }

    public static void main(String[] args) {
        // The word counts from the paper's example: low x5, lower x2, newest x6, widest x3.
        Map<String, Integer> words = new LinkedHashMap<>();
        words.put("low", 5); words.put("lower", 2); words.put("newest", 6); words.put("widest", 3);
        List<Pair> merges = learn(words, 10);
        for (String word : List.of("lowest", "newer", "wider", "slow"))
            System.out.println(word + " -> " + String.join(" ", encode(word, merges)));
    }
}
