import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Practice {
    record Entry(int term, String cmd) { }

    static boolean logsMatch(List<Entry> a, List<Entry> b) {
        throw new UnsupportedOperationException("TODO: find the highest index where both logs have the same term; compare the prefixes");
    }

    // The first index where two nodes applied different commands, or -1 if there is none.
    static int firstUnsafeIndex(List<List<String>> applied) {
        throw new UnsupportedOperationException("TODO: for each index, collect what every node that got that far applied");
    }

    // CHECKS
    static List<Entry> log(String... es) {
        List<Entry> out = new ArrayList<>();
        for (String s : es) { String[] p = s.split(":"); out.add(new Entry(Integer.parseInt(p[0]), p[1])); }
        return out;
    }

    public static void main(String[] args) {
        check("identical logs and a plain prefix match", List.of(true, true), () -> List.of(
            logsMatch(log("1:a", "1:b", "2:c"), log("1:a", "1:b", "2:c")), logsMatch(log("1:a", "1:b", "2:c"), log("1:a"))));
        check("logs that differ only after their last common term still match", true,
            () -> logsMatch(log("1:a", "1:b", "1:c", "4:d"), log("1:a", "1:b", "1:c", "2:x", "3:y")));
        check("same index and term at 3 but different entries before it", false,
            () -> logsMatch(log("1:a", "1:b", "2:c"), log("1:a", "1:z", "2:c")));
        check("same index and term but a different command", false,
            () -> logsMatch(log("1:a", "2:b"), log("1:a", "2:q")));
        check("state machine safety finds the first index where two nodes disagree", List.of(-1, 2), () -> List.of(
            firstUnsafeIndex(List.of(List.of("x=1", "x=2"), List.of("x=1"), List.of())),
            firstUnsafeIndex(List.of(List.of("x=1", "x=2"), List.of("x=1", "x=3", "x=5"), List.of("x=1", "x=3")))));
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
