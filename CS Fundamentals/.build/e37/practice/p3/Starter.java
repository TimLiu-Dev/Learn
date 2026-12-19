import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    record Command(List<String> argv, String input, String output) {}

    static List<String> tokenize(String line) {
        throw new UnsupportedOperationException("TODO: split on spaces; | < > are tokens on their own; '...' keeps spaces");
    }

    static List<Command> parse(String line) {
        throw new UnsupportedOperationException("TODO: words to argv, < and > take the next word, | starts a new stage");
    }

    // CHECKS
    static String error(String line) {
        try { parse(line); return "no error for <" + line + ">"; } catch (IllegalArgumentException e) { return e.getMessage(); }
    }

    public static void main(String[] args) {
        check("pipeline with redirections", "[Command[argv=[sort, -rn], input=nums.txt, output=null], Command[argv=[head, -2], input=null, output=top.txt]]",
            () -> parse("sort -rn < nums.txt | head -2 > top.txt").toString());
        check("operators without spaces", "[sort, <, in.txt, |, uniq, -c, >, out.txt]", () -> tokenize("sort<in.txt|uniq -c>out.txt").toString());
        check("quotes", "[grep, a | b, log.txt]", () -> tokenize("grep 'a | b' log.txt").toString());
        check("empty line", "[]", () -> parse("   ").toString());
        check("empty stages", "syntax error syntax error syntax error", () -> error("ls |") + " " + error("| wc -l") + " " + error("ls || wc"));
        check("missing file", "syntax error syntax error", () -> error("sort <") + " " + error("sort > | wc"));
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
