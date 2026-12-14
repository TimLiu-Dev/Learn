import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Practice {
    record Sel(String name, List<Sel> children) {}

    static Sel parse(String query) {                         // given: names and braces only
        List<String> tokens = new ArrayList<>();
        Matcher m = Pattern.compile("[{}]|\\w+").matcher(query);
        while (m.find()) tokens.add(m.group());
        return new Sel("query", selections(tokens, new int[]{0}));
    }

    static List<Sel> selections(List<String> tokens, int[] pos) {
        if (!tokens.get(pos[0]++).equals("{")) throw new IllegalStateException("expected {");
        List<Sel> out = new ArrayList<>();
        while (!tokens.get(pos[0]).equals("}")) {
            String name = tokens.get(pos[0]++);
            boolean nested = pos[0] < tokens.size() && tokens.get(pos[0]).equals("{");
            out.add(new Sel(name, nested ? selections(tokens, pos) : List.of()));
        }
        pos[0]++;
        return out;
    }

    static int cost(Sel sel, Map<String, Integer> listSize) {
        int total = 0;
        for (Sel child : sel.children())
            total += (1 + cost(child, listSize)) * listSize.getOrDefault(child.name(), 1);   // a list pays per element
        return total;
    }

    static boolean allowed(Sel query, Map<String, Integer> listSize, int limit) {
        return cost(query, listSize) <= limit;
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("scalars cost one", 2, () -> cost(parse("{ title year }"), Map.of()));
        check("object plus selection", 4, () -> cost(parse("{ book { title author { name } } }"), Map.of()));
        check("a list multiplies", 40, () -> cost(parse("{ books { title author { name } } }"), Map.of("books", 10)));
        check("nested lists multiply", 410, () -> cost(parse("{ authors { books { title } } }"), Map.of("authors", 10, "books", 20)));
        check("allowed at the limit", true, () -> allowed(parse("{ authors { books { title } } }"), Map.of("authors", 10, "books", 20), 410));
        check("rejected over the limit", false, () -> allowed(parse("{ authors { books { title } } }"), Map.of("authors", 10, "books", 20), 409));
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
