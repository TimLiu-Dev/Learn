import java.util.*;

public class Practice {
    sealed interface S permits Decl, Use, Block {}
    record Decl(String name, int line) implements S {}
    record Use(String name, int line) implements S {}
    record Block(List<S> body) implements S {}

    static List<String> resolve(List<S> program) {
        throw new UnsupportedOperationException("TODO: keep a stack of scopes: push one per block, look names up innermost first");
    }

    // CHECKS
    public static void main(String[] args) {
        check("a declared name can be used, also in an inner block", List.of(),
                () -> resolve(List.of(new Decl("x", 1), new Use("x", 2), new Block(List.of(new Use("x", 3))))));
        check("an undeclared name, or a use before the declaration, is undefined", List.of("line 1: undefined 'y'", "line 2: undefined 'x'"),
                () -> resolve(List.of(new Use("y", 1), new Use("x", 2), new Decl("x", 3))));
        check("declaring twice in one block is an error", List.of("line 2: 'x' already declared in this block"),
                () -> resolve(List.of(new Decl("x", 1), new Decl("x", 2))));
        check("an inner block may shadow an outer name", List.of(),
                () -> resolve(List.of(new Decl("x", 1), new Block(List.of(new Decl("x", 2), new Use("x", 3))), new Use("x", 4))));
        check("a block's names are gone after the block ends", List.of("line 3: undefined 't'"),
                () -> resolve(List.of(new Block(List.of(new Decl("t", 1), new Use("t", 2))), new Use("t", 3), new Decl("t", 4))));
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
