import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class Practice {
    sealed interface Op permits Let, Move, Borrow, BorrowMut, Use, EndBorrow { }
    record Let(String name) implements Op { }                    // let a = String::from(...)
    record Move(String from, String to) implements Op { }        // let to = from
    record Borrow(String ref, String of) implements Op { }       // let ref = &of
    record BorrowMut(String ref, String of) implements Op { }    // let ref = &mut of
    record Use(String name) implements Op { }                    // read an owner, or through a reference
    record EndBorrow(String ref) implements Op { }               // ref is never used again

    record Active(String owner, boolean mutable) { }

    static String check(List<Op> ops) {
        Set<String> moved = new HashSet<>();              // owners whose value has moved away
        Map<String, Active> borrows = new HashMap<>();    // active references: ref -> what it borrows
        for (Op op : ops) {
            String error = null;
            if (op instanceof EndBorrow e) {
                borrows.remove(e.ref());
            } else if (op instanceof Move m) {
                if (moved.contains(m.from())) error = "use of moved value: " + m.from();
                else if (borrowed(borrows, m.from(), false)) error = "cannot move out of " + m.from() + " because it is borrowed";
                else moved.add(m.from());
            } else if (op instanceof Borrow b) {
                if (moved.contains(b.of())) error = "use of moved value: " + b.of();
                else if (borrowed(borrows, b.of(), true)) error = "cannot borrow " + b.of() + " as immutable because it is also borrowed as mutable";
                else borrows.put(b.ref(), new Active(b.of(), false));
            } else if (op instanceof BorrowMut b) {
                if (moved.contains(b.of())) error = "use of moved value: " + b.of();
                else if (borrowed(borrows, b.of(), false)) error = "cannot borrow " + b.of() + " as mutable because it is already borrowed";
                else borrows.put(b.ref(), new Active(b.of(), true));
            } else if (op instanceof Use u && !borrows.containsKey(u.name())) {   // a live reference is always fine
                if (moved.contains(u.name())) error = "use of moved value: " + u.name();
                else if (borrowed(borrows, u.name(), true)) error = "cannot use " + u.name() + " because it is mutably borrowed";
            }
            if (error != null) return error;
        }
        return "ok";
    }

    static boolean borrowed(Map<String, Active> borrows, String owner, boolean onlyMutable) {
        return borrows.values().stream().anyMatch(a -> a.owner().equals(owner) && (a.mutable() || !onlyMutable));
    }

    // CHECKS
    public static void main(String[] args) {
        check("use after move", "use of moved value: a", () -> check(List.of(new Let("a"), new Move("a", "b"), new Use("a"))));
        check("many shared borrows", "ok", () -> check(List.of(new Let("v"), new Borrow("r1", "v"), new Borrow("r2", "v"), new Use("r1"), new Use("v"))));
        check("push while iterating", "cannot borrow xs as mutable because it is already borrowed",
                () -> check(List.of(new Let("xs"), new Borrow("it", "xs"), new BorrowMut("p", "xs"))));
        check("mutable after the shared borrow ends", "ok",
                () -> check(List.of(new Let("xs"), new Borrow("it", "xs"), new EndBorrow("it"), new BorrowMut("p", "xs"), new Use("p"))));
        check("use the owner while mutably borrowed", "cannot use a because it is mutably borrowed",
                () -> check(List.of(new Let("a"), new BorrowMut("m", "a"), new Use("a"))));
        check("move out from under a reference", "cannot move out of a because it is borrowed",
                () -> check(List.of(new Let("a"), new Borrow("r", "a"), new Move("a", "b"))));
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
