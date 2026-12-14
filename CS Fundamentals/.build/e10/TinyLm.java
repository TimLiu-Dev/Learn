import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TinyLm {
    // ---------- the text: Alice's Adventures in Wonderland, Project Gutenberg #11 ----------
    static String loadText(String path) throws Exception {
        String raw = Files.readString(Path.of(path));
        int start = raw.indexOf('\n', raw.indexOf("*** START OF")) + 1;
        int end = raw.indexOf("*** END OF");
        return raw.substring(start, end).trim().replaceAll("\\s+", " ");
    }

    // ---------- a character n-gram model: P(next char | previous n-1 chars) from counts ----------
    static final class CharModel {
        final int order;
        final Map<String, Map<Character, Integer>> counts = new HashMap<>();
        final int alphabetSize;

        CharModel(int order, String text) {
            this.order = order;
            Set<Character> alphabet = new TreeSet<>();
            for (char c : text.toCharArray()) alphabet.add(c);
            alphabetSize = alphabet.size();
            for (int i = order - 1; i < text.length(); i++)
                counts.computeIfAbsent(text.substring(i - order + 1, i), k -> new HashMap<>()).merge(text.charAt(i), 1, Integer::sum);
        }

        // Add-one smoothing, so a character never seen in this context still gets a little probability.
        double prob(String context, char c) {
            Map<Character, Integer> next = counts.get(context);
            int total = next == null ? 0 : next.values().stream().mapToInt(Integer::intValue).sum();
            int seen = next == null ? 0 : next.getOrDefault(c, 0);
            return (seen + 1.0) / (total + alphabetSize);
        }

        // Average bits per character on unseen text: E09's log loss, in base 2.
        double bitsPerChar(String test) {
            double sum = 0;
            for (int i = order - 1; i < test.length(); i++) sum -= Math.log(prob(test.substring(i - order + 1, i), test.charAt(i))) / Math.log(2.0);
            return sum / (test.length() - order + 1);
        }

        // Temperature on counts: weight = count^(1/T), the same as softmax(ln(count) / T).
        String generate(String start, int length, double temperature, Random rnd) {
            StringBuilder sb = new StringBuilder(start);
            for (int n = 0; n < length; n++) {
                Map<Character, Integer> next = counts.get(sb.substring(sb.length() - order + 1));
                if (next == null) break;
                List<Character> chars = new ArrayList<>(next.keySet());
                Collections.sort(chars);
                double[] weights = new double[chars.size()];
                double sum = 0;
                for (int k = 0; k < weights.length; k++) { weights[k] = Math.pow(next.get(chars.get(k)), 1 / temperature); sum += weights[k]; }
                double u = rnd.nextDouble() * sum;
                char pick = chars.get(chars.size() - 1);
                for (int k = 0; k < weights.length; k++) { u -= weights[k]; if (u < 0) { pick = chars.get(k); break; } }
                sb.append(pick);
            }
            return sb.toString();
        }
    }

    // ---------- a BPE tokenizer trained on the same text (as in Part 2) ----------
    static final String END = "</w>";
    record Pair(String a, String b) {}

    static List<String> words(String text) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("[a-z]+").matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) out.add(m.group());
        return out;
    }

    static List<String> split(String word) {
        List<String> out = new ArrayList<>();
        for (char c : word.toCharArray()) out.add(String.valueOf(c));
        out.add(END);
        return out;
    }

    static List<String> merge(List<String> symbols, String a, String b) {
        List<String> out = new ArrayList<>(symbols.size());
        int i = 0;
        while (i < symbols.size()) {
            if (i < symbols.size() - 1 && symbols.get(i).equals(a) && symbols.get(i + 1).equals(b)) { out.add(a + b); i += 2; }
            else { out.add(symbols.get(i)); i++; }
        }
        return out;
    }

    static List<Pair> learnBpe(List<String> trainWords, int merges) {
        Map<String, Integer> freq = new LinkedHashMap<>();
        for (String w : trainWords) freq.merge(w, 1, Integer::sum);
        List<List<String>> symbols = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        freq.forEach((w, f) -> { symbols.add(split(w)); counts.add(f); });
        List<Pair> learned = new ArrayList<>();
        for (int m = 0; m < merges; m++) {
            Map<Pair, Integer> pairs = new LinkedHashMap<>();
            for (int w = 0; w < symbols.size(); w++) {
                List<String> s = symbols.get(w);
                for (int i = 0; i < s.size() - 1; i++) pairs.merge(new Pair(s.get(i), s.get(i + 1)), counts.get(w), Integer::sum);
            }
            Pair best = null;
            int bestCount = 0;
            for (var e : pairs.entrySet()) if (e.getValue() > bestCount) { best = e.getKey(); bestCount = e.getValue(); }
            if (best == null) break;
            learned.add(best);
            for (int w = 0; w < symbols.size(); w++) symbols.set(w, merge(symbols.get(w), best.a(), best.b()));
        }
        return learned;
    }

    static List<String> encode(String word, List<Pair> merges) {
        List<String> s = split(word);
        for (Pair p : merges) s = merge(s, p.a(), p.b());
        return s;
    }

    public static void main(String[] args) throws Exception {
        String text = loadText("data/alice.txt");
        int cut = text.length() * 9 / 10;                    // train on 90%, measure on the last 10%
        String train = text.substring(0, cut), test = text.substring(cut);
        System.out.println("characters: " + text.length() + " (train " + cut + ", test " + (text.length() - cut) + "), distinct: "
            + text.chars().distinct().count());

        long alphabetSize = train.chars().distinct().count();
        System.out.println(String.format(Locale.ROOT, "uniform guess: %.2f bits per character", Math.log(alphabetSize) / Math.log(2.0)));
        for (int order = 1; order <= 3; order++) {
            CharModel m = new CharModel(order, train);
            System.out.println(String.format(Locale.ROOT, "%d-gram, context of %d: %.2f bits per character on test", order, order - 1, m.bitsPerChar(test)));
        }

        CharModel trigram = new CharModel(3, train);
        Random rnd = new Random(11);
        for (double t : new double[] {0.5, 1.0, 1.5}) System.out.println("T=" + t + ": " + trigram.generate("Alice ", 120, t, rnd));

        List<Pair> merges = learnBpe(words(train), 500);
        StringJoiner first = new StringJoiner(", ");
        for (Pair p : merges.subList(0, 8)) first.add(p.a() + "+" + p.b());
        System.out.println("first BPE merges: " + first);
        List<String> testWords = words(test);
        int tokens = 0, chars = 0;
        for (String w : testWords) { tokens += encode(w, merges).size(); chars += w.length() + 1; }
        System.out.println("test text: " + testWords.size() + " words -> " + tokens + " tokens (" + chars + " characters with word ends)");
        for (String w : List.of("alice", "rabbit", "wonderland", "hatter", "unbelievable", "tokenizer"))
            System.out.println(w + " -> " + String.join(" ", encode(w, merges)));
    }
}
