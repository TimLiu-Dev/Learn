// A tiny explicit-state model checker: breadth-first search over every state a protocol can reach,
// checking an invariant in each. BFS means the first violation found has the shortest trace.
import java.util.*;
import java.util.function.*;

public class Mutex {
    record Step<S>(String action, S state) {}

    record Result<S>(int explored, List<Step<S>> trace) {}     // trace == null: invariant holds everywhere

    static <S> Result<S> modelCheck(S init, Function<S, List<Step<S>>> next, Predicate<S> invariant) {
        Map<S, Step<S>> parent = new HashMap<>();               // state -> (action, previous state), first time seen
        ArrayDeque<S> queue = new ArrayDeque<>();
        parent.put(init, null); queue.add(init);
        while (!queue.isEmpty()) {
            S s = queue.removeFirst();
            if (!invariant.test(s)) {                            // walk the parents back to the start
                List<Step<S>> trace = new ArrayList<>();
                S cur = s;
                for (Step<S> how = parent.get(cur); how != null; how = parent.get(cur)) { trace.add(new Step<>(how.action(), cur)); cur = how.state(); }
                trace.add(new Step<>("start", init));
                Collections.reverse(trace);
                return new Result<>(parent.size(), trace);
            }
            for (Step<S> step : next.apply(s))
                if (!parent.containsKey(step.state())) { parent.put(step.state(), new Step<>(step.action(), s)); queue.add(step.state()); }
        }
        return new Result<>(parent.size(), null);
    }

    static <T> List<T> with(List<T> list, int i, T value) { List<T> copy = new ArrayList<>(list); copy.set(i, value); return List.copyOf(copy); }

    // Model 1: a lock that is just a boolean flag. Each process: wait until the flag is false, set it,
    // use the shared resource, clear it. Reading and setting the flag are separate steps.
    record Flag(List<String> pc, boolean flag) {
        @Override public String toString() { return "p0=" + pc.get(0) + " p1=" + pc.get(1) + " flag=" + flag; }
    }

    static List<Step<Flag>> flagNext(Flag s) {
        List<Step<Flag>> out = new ArrayList<>();
        for (int p = 0; p <= 1; p++) {
            switch (s.pc().get(p)) {
                case "idle" -> { if (!s.flag()) out.add(new Step<>("p" + p + " sees flag false", new Flag(with(s.pc(), p, "set"), s.flag()))); }
                case "set" -> out.add(new Step<>("p" + p + " sets flag", new Flag(with(s.pc(), p, "cs"), true)));
                default -> out.add(new Step<>("p" + p + " leaves, clears flag", new Flag(with(s.pc(), p, "idle"), false)));
            }
        }
        return out;
    }

    // Model 2: Peterson's algorithm. Raise your own flag, give the other process the turn, then wait
    // until the other's flag is down or it's your turn.
    record Peterson(List<String> pc, List<Boolean> flags, int turn) {
        @Override public String toString() { return "p0=" + pc.get(0) + " p1=" + pc.get(1) + " flags=" + flags + " turn=" + turn; }
    }

    static List<Step<Peterson>> petersonNext(Peterson s) {
        List<Step<Peterson>> out = new ArrayList<>();
        for (int p = 0; p <= 1; p++) {
            int other = 1 - p;
            switch (s.pc().get(p)) {
                case "idle" -> out.add(new Step<>("p" + p + " raises flag", new Peterson(with(s.pc(), p, "turn"), with(s.flags(), p, true), s.turn())));
                case "turn" -> out.add(new Step<>("p" + p + " gives turn to p" + other, new Peterson(with(s.pc(), p, "wait"), s.flags(), other)));
                case "wait" -> { if (!s.flags().get(other) || s.turn() == p) out.add(new Step<>("p" + p + " enters", new Peterson(with(s.pc(), p, "cs"), s.flags(), s.turn()))); }
                default -> out.add(new Step<>("p" + p + " leaves, lowers flag", new Peterson(with(s.pc(), p, "idle"), with(s.flags(), p, false), s.turn())));
            }
        }
        return out;
    }

    static <S> void report(String name, Result<S> r) {
        if (r.trace() == null) { System.out.println(name + ": " + r.explored() + " states, mutual exclusion holds in all of them"); return; }
        System.out.println(name + ": violated after discovering " + r.explored() + " states; shortest counterexample, " + (r.trace().size() - 1) + " steps:");
        for (int i = 0; i < r.trace().size(); i++) System.out.printf("  %d. %-26s %s%n", i, r.trace().get(i).action(), r.trace().get(i).state());
    }

    public static void main(String[] args) {
        Predicate<List<String>> bothInside = pc -> pc.get(0).equals("cs") && pc.get(1).equals("cs");
        report("flag lock", modelCheck(new Flag(List.of("idle", "idle"), false), Mutex::flagNext, s -> !bothInside.test(s.pc())));
        report("Peterson", modelCheck(new Peterson(List.of("idle", "idle"), List.of(false, false), 0), Mutex::petersonNext, s -> !bothInside.test(s.pc())));
    }
}
