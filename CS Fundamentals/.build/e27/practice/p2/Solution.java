import java.util.*;
import java.util.function.Predicate;

public class Practice {
    static List<List<Integer>> candidates(List<Integer> xs) {
        List<List<Integer>> out = new ArrayList<>();
        for (int i = 0; i < xs.size(); i++) {
            List<Integer> without = new ArrayList<>(xs);
            without.remove(i);
            out.add(without);
        }
        for (int i = 0; i < xs.size(); i++) {
            int v = xs.get(i);
            for (int smaller : new LinkedHashSet<>(List.of(0, v / 2, v - 1))) {
                if (smaller < 0 || smaller >= v) continue;
                List<Integer> copy = new ArrayList<>(xs);
                copy.set(i, smaller);
                out.add(copy);
            }
        }
        return out;
    }

    static List<Integer> shrink(List<Integer> input, Predicate<List<Integer>> fails) {
        List<Integer> current = input;
        outer:
        while (true) {
            for (List<Integer> c : candidates(current)) if (fails.test(c)) { current = c; continue outer; }
            return current;                                             // no smaller failure: done
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("candidates remove first, then make values smaller",
                List.of(List.of(4), List.of(3), List.of(0, 4), List.of(1, 4), List.of(2, 4), List.of(3, 0), List.of(3, 2), List.of(3, 3)),
                () -> candidates(List.of(3, 4)));
        check("two conditions shrink together", List.of(0, 5),
                () -> shrink(List.of(9, 1, 7), xs -> xs.size() >= 2 && xs.stream().anyMatch(v -> v >= 5)));
        check("a size property shrinks to the shortest, simplest list", List.of(0, 0, 0),
                () -> shrink(List.of(8, 1, 6, 2, 9), xs -> xs.size() >= 3));
        check("a threshold is found exactly", List.of(101),
                () -> shrink(List.of(7, 250, 3), xs -> xs.stream().anyMatch(v -> v > 100)));
        check("the result still fails and nothing smaller does", List.of(true, true), () -> {
            Predicate<List<Integer>> sumAtLeast10 = xs -> xs.stream().mapToInt(Integer::intValue).sum() >= 10;
            List<Integer> r = shrink(List.of(3, 8, 1, 7), sumAtLeast10);
            return List.of(sumAtLeast10.test(r), candidates(r).stream().noneMatch(sumAtLeast10));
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
