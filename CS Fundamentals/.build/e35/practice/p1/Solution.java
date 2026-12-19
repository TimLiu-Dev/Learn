import java.util.*;

public class Practice {
    sealed interface Term permits V, Lam, App {}
    record V(String name) implements Term {}
    record Lam(String param, Term body) implements Term {}
    record App(Term fn, Term arg) implements Term {}

    static Set<String> freeVars(Term t) {
        return switch (t) {
            case V v -> Set.of(v.name());
            case Lam l -> { var s = new HashSet<>(freeVars(l.body())); s.remove(l.param()); yield s; }
            case App a -> { var s = new HashSet<>(freeVars(a.fn())); s.addAll(freeVars(a.arg())); yield s; }
        };
    }

    // t[x := s]
    static Term subst(Term t, String x, Term s) {
        return switch (t) {
            case V v -> v.name().equals(x) ? s : v;
            case App a -> new App(subst(a.fn(), x, s), subst(a.arg(), x, s));
            case Lam l when l.param().equals(x) -> l;                  // shadowed: x is not free inside
            case Lam l when !freeVars(s).contains(l.param()) -> new Lam(l.param(), subst(l.body(), x, s));
            case Lam l -> {                                            // would capture: rename the binder first
                String fresh = l.param() + "'";
                while (freeVars(s).contains(fresh) || freeVars(l.body()).contains(fresh)) fresh += "'";
                yield new Lam(fresh, subst(subst(l.body(), l.param(), new V(fresh)), x, s));
            }
        };
    }

    // CHECKS
    public static void main(String[] args) {
        V x = new V("x"), y = new V("y"), z = new V("z");
        check("a matching variable is replaced, others are not", List.of(y, z, new App(y, z)),
                () -> List.of(subst(x, "x", y), subst(z, "x", y), subst(new App(x, z), "x", y)));
        check("a lambda that binds x again is left alone", new Lam("x", new App(x, x)), () -> subst(new Lam("x", new App(x, x)), "x", y));
        check("substitution goes under a lambda when nothing is captured", new Lam("y", new App(z, y)),
                () -> subst(new Lam("y", new App(x, y)), "x", z));
        check("a binder that would capture a free variable is renamed", new Lam("y'", y), () -> subst(new Lam("y", x), "x", y));
        check("the fresh name avoids names already used in the body", new Lam("y''", new App(y, new V("y'"))),
                () -> subst(new Lam("y", new App(x, new V("y'"))), "x", y));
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
