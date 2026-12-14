import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

// One analyzer for documents AND queries: if the two disagree, nothing matches.
final class Analyzer {
    // Lucene EnglishAnalyzer's default stop set: 33 words.
    static final Set<String> STOP = Set.of(
        "a", "an", "and", "are", "as", "at", "be", "but", "by", "for", "if", "in", "into", "is",
        "it", "no", "not", "of", "on", "or", "such", "that", "the", "their", "then", "there",
        "these", "they", "this", "to", "was", "will", "with");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}']+");

    // A term and where it stood. Stop words are dropped, but they still use up a position.
    record Token(String term, int pos) {}

    static String normalize(String text) {
        String compat = Normalizer.normalize(text, Normalizer.Form.NFKC);    // ﬁ -> fi, Ｆ -> F
        String lower = compat.toLowerCase(Locale.ROOT).replace('’', '\'');  // never the default locale (L2)
        return MARKS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");  // é -> e
    }

    static List<Token> analyze(String text, boolean stem) {
        List<Token> out = new ArrayList<>();
        int pos = 0;
        for (String raw : SPLIT.split(normalize(text))) {
            String word = raw.replaceAll("^'+|'+$", "");                       // trim apostrophes
            if (word.endsWith("'s")) word = word.substring(0, word.length() - 2); // fox's -> fox
            word = word.replace("'", "");                                      // don't -> dont
            if (word.isEmpty()) continue;
            if (!STOP.contains(word)) out.add(new Token(stem ? stem(word) : word, pos));
            pos++;
        }
        return out;
    }

    static List<Token> analyze(String text) { return analyze(text, true); }

    static List<String> terms(String text, boolean stem) {
        return analyze(text, stem).stream().map(Token::term).toList();
    }

    static List<String> terms(String text) { return terms(text, true); }

    // A tiny suffix stripper: plurals, then -ing / -ed. Eight rules; Porter's has dozens, in five steps.
    static String stem(String w) {
        if (w.length() <= 3) return w;
        String s;
        if (w.endsWith("sses")) s = cut(w, 2);                                  // glasses -> glass
        else if (w.endsWith("ies") && w.length() > 4) s = cut(w, 3) + "y";      // berries -> berry
        else if (w.endsWith("xes") || w.endsWith("ches") || w.endsWith("shes")) s = cut(w, 2);  // foxes -> fox
        else if (w.endsWith("ss") || w.endsWith("us") || w.endsWith("is")) s = w;
        else if (w.endsWith("s")) s = cut(w, 1);                                // lions -> lion
        else s = w;
        for (String suffix : List.of("ing", "ed")) {
            if (!s.endsWith(suffix)) continue;
            String rest = cut(s, suffix.length());
            if (rest.length() >= 3 && rest.chars().anyMatch(c -> "aeiouy".indexOf(c) >= 0)) {
                char last = rest.charAt(rest.length() - 1);
                boolean doubled = last == rest.charAt(rest.length() - 2) && "lsz".indexOf(last) < 0;
                s = doubled ? cut(rest, 1) : rest;                               // running -> runn -> run
            }
            break;
        }
        return s;
    }

    private static String cut(String s, int n) { return s.substring(0, s.length() - n); }
}
