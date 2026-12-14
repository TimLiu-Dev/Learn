import java.util.*;

public class Practice {
    record Stats(long min, long max, long nulls, long rows) {}

    static boolean mayMatch(Stats s, String op, long value) {
        if (s.nulls() == s.rows()) return false;                       // only nulls: no comparison is ever true
        return switch (op) {
            case "=" -> s.min() <= value && value <= s.max();
            case "<" -> s.min() < value;                                // the smallest value is the best candidate
            case "<=" -> s.min() <= value;
            case ">" -> s.max() > value;                                // the largest value is the best candidate
            case ">=" -> s.max() >= value;
            default -> throw new IllegalArgumentException("unknown operator " + op);
        };
    }

    static List<Integer> groupsToRead(List<Stats> all, String op, long value) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) if (mayMatch(all.get(i), op, value)) out.add(i);
        return out;
    }

    // CHECKS
    // ts zone maps of four row groups, written in time order, plus one group of nothing but nulls
    static final List<Stats> GROUPS = List.of(
        new Stats(100, 199, 0, 1000), new Stats(200, 299, 0, 1000), new Stats(300, 399, 5, 1000),
        new Stats(0, 0, 1000, 1000), new Stats(400, 499, 0, 1000));

    public static void main(String[] args) {
        check("equality reads only the group whose range holds the value", List.of(List.of(1), List.of(0), List.of()),
            () -> List.of(groupsToRead(GROUPS, "=", 250), groupsToRead(GROUPS, "=", 199), groupsToRead(GROUPS, "=", 50)));
        check("a range keeps every group that overlaps it, even partly", List.of(List.of(0, 1), List.of(2, 4)),
            () -> List.of(groupsToRead(GROUPS, "<", 250), groupsToRead(GROUPS, ">", 350)));
        check("strict and non-strict bounds differ at the edge", List.of(List.of(0), List.of(0, 1), List.of(4), List.of(2, 4)),
            () -> List.of(groupsToRead(GROUPS, "<", 200), groupsToRead(GROUPS, "<=", 200), groupsToRead(GROUPS, ">", 399), groupsToRead(GROUPS, ">=", 399)));
        check("a group of only nulls is never read", "false true",
            () -> mayMatch(new Stats(0, 0, 1000, 1000), "=", 0) + " " + mayMatch(new Stats(300, 399, 5, 1000), "=", 300));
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
