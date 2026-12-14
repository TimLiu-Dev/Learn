import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    sealed interface Token permits Lit, Match {}
    record Lit(char c) implements Token {}
    record Match(int len, int dist) implements Token {}

    static String decode(List<Token> tokens) {
        StringBuilder out = new StringBuilder();
        for (Token t : tokens) {
            if (t instanceof Lit l) out.append(l.c());
            else if (t instanceof Match m) {
                if (m.dist() < 1 || m.dist() > out.length())
                    throw new IllegalArgumentException("distance " + m.dist() + " with only " + out.length() + " characters written");
                // One character at a time, so a copy can read characters it has just written.
                for (int i = 0; i < m.len(); i++) out.append(out.charAt(out.length() - m.dist()));
            }
        }
        return out.toString();
    }

    // CHECKS
    static List<Token> lits(String s) {
        List<Token> out = new ArrayList<>();
        for (char c : s.toCharArray()) out.add(new Lit(c));
        return out;
    }

    static List<Token> plus(List<Token> a, Token... more) {
        List<Token> out = new ArrayList<>(a);
        out.addAll(List.of(more));
        return out;
    }

    public static void main(String[] args) {
        check("literals are copied as they are", "abc", () -> decode(lits("abc")));
        check("a match repeats earlier text", "abcabc!", () -> decode(plus(lits("abc"), new Match(3, 3), new Lit('!'))));
        check("the RFC's overlapping match", "XYXYXYX", () -> decode(plus(lits("XY"), new Match(5, 2))));
        check("distance 1 is run-length encoding", "a".repeat(10), () -> decode(List.of(new Lit('a'), new Match(9, 1))));
        check("a distance before the start is rejected", "rejected", () -> {
            for (Match bad : List.of(new Match(2, 3), new Match(2, 0))) {
                try { decode(plus(lits("ab"), bad)); return "accepted " + bad; }
                catch (IllegalArgumentException e) { /* expected */ }
            }
            return "rejected";
        });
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
