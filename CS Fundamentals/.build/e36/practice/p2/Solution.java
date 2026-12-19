import java.util.*;

public class Practice {
    record Instr(String def, List<String> uses) {}
    record Blk(String name, List<Instr> code, List<String> succ) {}

    static Map<String, Set<String>> liveIn(List<Blk> blocks) {
        Map<String, Set<String>> live = new HashMap<>();
        for (Blk b : blocks) live.put(b.name(), Set.of());
        boolean changed;
        do {
            changed = false;
            for (Blk b : blocks.reversed()) {                      // any order works; backwards converges sooner
                Set<String> set = new HashSet<>();
                for (String s : b.succ()) set.addAll(live.get(s));  // live at the end of the block
                for (Instr i : b.code().reversed()) {
                    if (i.def() != null) set.remove(i.def());
                    set.addAll(i.uses());
                }
                if (!set.equals(live.get(b.name()))) { live.put(b.name(), set); changed = true; }
            }
        } while (changed);
        return live;
    }

    // CHECKS
    public static void main(String[] args) {
        check("straight-line code", Set.of("a", "b"), () -> liveIn(List.of(new Blk("B",
                List.of(new Instr("x", List.of("a", "b")), new Instr("y", List.of("x")), new Instr(null, List.of("y"))), List.of()))).get("B"));
        check("a variable that is overwritten before it is read is not live", Set.of("n"), () -> liveIn(List.of(new Blk("B",
                List.of(new Instr("x", List.of("n")), new Instr(null, List.of("x"))), List.of()))).get("B"));
        check("both arms of an if feed the block before it", Set.of("p", "a", "b"), () -> liveIn(List.of(
                new Blk("entry", List.of(new Instr("c", List.of("p"))), List.of("then", "else")),
                new Blk("then", List.of(new Instr(null, List.of("a"))), List.of()),
                new Blk("else", List.of(new Instr(null, List.of("b"))), List.of()))).get("entry"));
        check("a loop keeps its variables live round the back edge",
                List.of(Set.of("a", "b"), Set.of("a", "b"), Set.of("a", "b"), Set.of("a")), () -> {
                    var live = liveIn(List.of(
                            new Blk("entry", List.of(), List.of("head")),
                            new Blk("exit", List.of(new Instr(null, List.of("a"))), List.of()),
                            new Blk("head", List.of(new Instr("c", List.of("b")), new Instr(null, List.of("c"))), List.of("body", "exit")),
                            new Blk("body", List.of(new Instr("t", List.of("b")), new Instr("b", List.of("a", "b")), new Instr("a", List.of("t"))), List.of("head"))));
                    return List.of(live.get("entry"), live.get("head"), live.get("body"), live.get("exit"));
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
