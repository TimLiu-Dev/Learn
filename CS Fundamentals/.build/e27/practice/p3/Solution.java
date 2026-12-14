import java.util.*;
import java.util.function.*;

public class Practice {
    record Jugs(int small, int big) {}

    static List<Jugs> jugMoves(Jugs s) {
        int toBig = Math.min(s.small() + s.big(), 5), toSmall = Math.min(s.small() + s.big(), 3);
        return List.of(new Jugs(3, s.big()), new Jugs(s.small(), 5), new Jugs(0, s.big()), new Jugs(s.small(), 0),
                new Jugs(s.small() - (toBig - s.big()), toBig), new Jugs(toSmall, s.big() - (toSmall - s.small())));
    }

    static <S> List<S> shortestTrace(S init, Function<S, List<S>> next, Predicate<S> isGoal) {
        Map<S, S> parent = new HashMap<>();
        ArrayDeque<S> queue = new ArrayDeque<>();
        parent.put(init, null); queue.add(init);
        while (!queue.isEmpty()) {
            S s = queue.removeFirst();                           // first in, first out: nearest states first
            if (isGoal.test(s)) {
                List<S> path = new ArrayList<>();
                for (S cur = s; cur != null; cur = parent.get(cur)) path.add(cur);
                Collections.reverse(path);
                return path;
            }
            for (S n : next.apply(s)) if (!parent.containsKey(n)) { parent.put(n, s); queue.add(n); }
        }
        return null;
    }

    // CHECKS
    public static void main(String[] args) {
        Jugs start = new Jugs(0, 0);
        check("four gallons takes six moves", 7, () -> shortestTrace(start, Practice::jugMoves, s -> s.big() == 4).size());
        check("the trace starts at the start, ends at a goal, and every step is a legal move", true, () -> {
            List<Jugs> t = shortestTrace(start, Practice::jugMoves, s -> s.big() == 4);
            boolean legal = true;
            for (int i = 0; i + 1 < t.size(); i++) legal &= jugMoves(t.get(i)).contains(t.get(i + 1));
            return t.get(0).equals(start) && t.get(t.size() - 1).big() == 4 && legal;
        });
        check("a start that is already a goal is a one-state trace", List.of(start), () -> shortestTrace(start, Practice::jugMoves, s -> s.small() == 0));
        check("an unreachable goal gives null", null, () -> shortestTrace(start, Practice::jugMoves, s -> s.big() == 6));
        check("it works on any state type", List.of(1, 2, 4, 5, 10), () -> shortestTrace(1, n -> List.of(n * 2, n + 1), n -> n == 10));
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
