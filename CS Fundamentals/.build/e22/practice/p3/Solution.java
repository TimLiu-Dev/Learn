import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

public class Practice {
    record Term(String term, int pos) {}

    // index: term -> (doc -> sorted positions of the term in that doc)
    static List<Integer> phrase(Map<String, Map<Integer, List<Integer>>> index, List<Term> query) {
        if (query.isEmpty()) return List.of();
        List<Map<Integer, List<Integer>>> lists = new ArrayList<>();
        for (Term t : query) {
            if (!index.containsKey(t.term())) return List.of();
            lists.add(index.get(t.term()));
        }
        TreeSet<Integer> docs = new TreeSet<>(lists.get(0).keySet());          // AND first
        for (var l : lists) docs.retainAll(l.keySet());
        int start = query.get(0).pos();
        List<Integer> out = new ArrayList<>();
        for (int doc : docs) {
            for (int p : lists.get(0).get(doc)) {
                boolean all = true;
                for (int i = 0; i < query.size() && all; i++)
                    all = lists.get(i).get(doc).contains(p + query.get(i).pos() - start);
                if (all) { out.add(doc); break; }
            }
        }
        return out;
    }

    static List<Integer> near(Map<String, Map<Integer, List<Integer>>> index, String a, String b, int slop) {
        var pa = index.get(a);
        var pb = index.get(b);
        if (pa == null || pb == null) return List.of();
        List<Integer> out = new ArrayList<>();
        for (int doc : new TreeSet<>(pa.keySet())) {
            if (!pb.containsKey(doc)) continue;
            boolean close = pa.get(doc).stream().anyMatch(x -> pb.get(doc).stream().anyMatch(y -> Math.abs(x - y) <= slop));
            if (close) out.add(doc);
        }
        return out;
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
