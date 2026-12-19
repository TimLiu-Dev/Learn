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
            String error;
            if (op instanceof Let) error = null;
            else if (op instanceof EndBorrow e) { borrows.remove(e.ref()); error = null; }
            else throw new UnsupportedOperationException("TODO: Move, Borrow, BorrowMut and Use");
            if (error != null) return error;
        }
        return "ok";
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
