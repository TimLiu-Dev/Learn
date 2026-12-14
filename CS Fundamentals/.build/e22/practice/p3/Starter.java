import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

public class Practice {
    record Term(String term, int pos) {}

    // index: term -> (doc -> sorted positions of the term in that doc)
    static List<Integer> phrase(Map<String, Map<Integer, List<Integer>>> index, List<Term> query) {
        throw new UnsupportedOperationException("TODO: docs with every term at p + (its position - the first term's position)");
    }

    static List<Integer> near(Map<String, Map<Integer, List<Integer>>> index, String a, String b, int slop) {
        throw new UnsupportedOperationException("TODO: docs where a and b are at most slop positions apart, either order");
    }

    // CHECKS
    // 1: "the fox and the grapes: the grapes are sour"   2: "sour grapes, said the fox"
    // 3: "the lion and the mouse"                        4: "a lion caught a mouse"
    static final Map<String, Map<Integer, List<Integer>>> INDEX = Map.of(
        "fox", Map.of(1, List.of(1), 2, List.of(4)),
        "grapes", Map.of(1, List.of(4, 6), 2, List.of(1)),
        "sour", Map.of(1, List.of(8), 2, List.of(0)),
        "said", Map.of(2, List.of(2)),
        "lion", Map.of(3, List.of(1), 4, List.of(1)),
        "mouse", Map.of(3, List.of(4), 4, List.of(4)),
        "caught", Map.of(4, List.of(2)));

    static List<Term> q(Object... termsAndPositions) {
        List<Term> out = new ArrayList<>();
        for (int i = 0; i < termsAndPositions.length; i += 2) out.add(new Term((String) termsAndPositions[i], (Integer) termsAndPositions[i + 1]));
        return out;
    }

    public static void main(String[] args) {
        check("a two-word phrase must be adjacent and in order", List.of(2), () -> phrase(INDEX, q("sour", 0, "grapes", 1)));
        check("order matters even when both words are there", List.of(), () -> phrase(INDEX, q("grapes", 0, "sour", 1)));
        check("stop word gaps in the query must match the gaps in the text", List.of(1), () -> phrase(INDEX, q("grapes", 0, "sour", 2)));
        check("the offsets are relative to the first term, wherever it starts", List.of(3, 4), () -> phrase(INDEX, q("lion", 1, "mouse", 4)));
        check("a missing term means no match", List.of(), () -> phrase(INDEX, q("lion", 0, "tiger", 1)));
        check("near works in either order within the slop", List.of(List.of(2), List.of(1, 2), List.of()),
            () -> List.of(near(INDEX, "fox", "sour", 4), near(INDEX, "fox", "grapes", 3), near(INDEX, "fox", "grapes", 2)));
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
