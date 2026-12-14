import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class Practice {
    static final Set<String> STOP = Set.of("a", "an", "and", "in", "is", "it", "of", "the", "to");

    static String normalize(String text) {
        String compat = Normalizer.normalize(text, Normalizer.Form.NFKC);     // ﬁ -> fi, Ｆ -> F
        String lower = compat.toLowerCase(Locale.ROOT);                      // not the default locale
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    static String stem(String word) {
        if (word.length() <= 3) return word;
        String s = word;
        if (word.endsWith("ies") && word.length() > 4) s = word.substring(0, word.length() - 3) + "y";
        else if (word.endsWith("s") && !word.endsWith("ss")) s = word.substring(0, word.length() - 1);
        if (s.endsWith("ing")) {
            String rest = s.substring(0, s.length() - 3);
            if (rest.length() >= 3 && rest.chars().anyMatch(c -> "aeiouy".indexOf(c) >= 0)) return rest;
        }
        return s;
    }

    static List<String> analyze(String text) {
        return Stream.of(normalize(text).split("[^\\p{L}\\p{N}]+"))
            .filter(w -> !w.isEmpty() && !STOP.contains(w))
            .map(Practice::stem)
            .toList();
    }

    // CHECKS
    public static void main(String[] args) {
        check("normalize folds compatibility characters, case and accents", "cafe fine fox", () -> normalize("Café ﬁne ＦＯＸ"));
        check("normalize ignores a Turkish default locale", "title", () -> {
            Locale saved = Locale.getDefault();
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            try { return normalize("TITLE"); } finally { Locale.setDefault(saved); }
        });
        check("plurals are stripped, short words and ss words kept", List.of("berry", "die", "glass", "king", "bus", "cat"),
            () -> Stream.of("berries", "dies", "glass", "kings", "bus", "cats").map(Practice::stem).toList());
        check("ing goes only when a real stem is left", List.of("jump", "sing", "sing", "thing", "bring"),
            () -> Stream.of("jumping", "singing", "sing", "thing", "bring").map(Practice::stem).toList());
        check("analyze runs the whole chain and drops stop words", List.of("king", "berry", "sing", "fish"),
            () -> analyze("The Kings’ Berries and the SINGING ﬁsh!"));
        check("a query and a document meet in the middle", List.of(List.of("cat", "jump"), List.of("cat", "jump")),
            () -> List.of(analyze("Jumping CATS").stream().sorted().toList(), analyze("the cat is jumping").stream().sorted().toList()));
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
