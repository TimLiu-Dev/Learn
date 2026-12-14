import java.util.List;
import java.util.stream.Collectors;

public class AnalyzeDemo {
    public static void main(String[] args) {
        List<String> samples = List.of(
            "The Fox's ﬁne CAFÉ",               // a possessive, the ﬁ ligature, an accent
            "Ｔｈｅ ＦＯＸ ｓａｉｄ",                 // full-width letters, as some keyboards type them
            "“Don’t,” said the Lion.",          // curly quotes and an apostrophe
            "running runs ran runner",
            "hoping hopping hoped hopped",
            "berries flies dies glasses foxes branches");
        for (String text : samples) {
            System.out.println(text);
            System.out.println("  terms   " + Analyzer.analyze(text, false).stream()
                .map(t -> t.term() + "@" + t.pos()).collect(Collectors.joining(" ")));
            System.out.println("  stemmed " + String.join(" ", Analyzer.terms(text)));
        }
    }
}
