import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    record Command(List<String> argv, String input, String output) {}

    static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        boolean quoted = false;
        for (char c : line.toCharArray()) {
            if (c == '\'') quoted = !quoted;
            else if (quoted) word.append(c);
            else if (Character.isWhitespace(c) || "|<>".indexOf(c) >= 0) {
                if (word.length() > 0) { tokens.add(word.toString()); word.setLength(0); }
                if (!Character.isWhitespace(c)) tokens.add(String.valueOf(c));
            } else word.append(c);
        }
        if (word.length() > 0) tokens.add(word.toString());
        return tokens;
    }

    static List<Command> parse(String line) {
        List<String> tokens = tokenize(line);
        List<Command> stages = new ArrayList<>();
        if (tokens.isEmpty()) return stages;
        List<String> argv = new ArrayList<>();
        String input = null, output = null;
        for (int i = 0; i <= tokens.size(); i++) {
            String t = i < tokens.size() ? tokens.get(i) : "|";            // the end closes the last stage
            switch (t) {
                case "|" -> {
                    if (argv.isEmpty()) throw new IllegalArgumentException("syntax error");
                    stages.add(new Command(argv, input, output));
                    argv = new ArrayList<>(); input = null; output = null;
                }
                case "<", ">" -> {
                    if (i + 1 >= tokens.size() || "|<>".contains(tokens.get(i + 1))) throw new IllegalArgumentException("syntax error");
                    if (t.equals("<")) input = tokens.get(++i); else output = tokens.get(++i);
                }
                default -> argv.add(t);
            }
        }
        return stages;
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
