import java.util.*;

public class Practice {
    sealed interface Type permits TInt, TBool, Fn {}
    record TInt() implements Type {}
    record TBool() implements Type {}
    record Fn(Type from, Type to) implements Type {}
    static final Type INT = new TInt(), BOOL = new TBool();

    sealed interface Term permits Lit, BoolLit, Var, Lam, App, Add, If {}
    record Lit(int n) implements Term {}
    record BoolLit(boolean b) implements Term {}
    record Var(String name) implements Term {}
    record Lam(String param, Type type, Term body) implements Term {}
    record App(Term fn, Term arg) implements Term {}
    record Add(Term left, Term right) implements Term {}
    record If(Term cond, Term then, Term els) implements Term {}

    static class TypeError extends Exception { TypeError(String m) { super(m); } }

    static Type typeOf(Term t, Map<String, Type> env) throws TypeError {
        switch (t) {
            case Lit l -> { return INT; }
            case BoolLit b -> { return BOOL; }
            case Var v -> {
                Type ty = env.get(v.name());
                if (ty == null) throw new TypeError("unbound variable " + v.name());
                return ty;
            }
            case Lam l -> {
                var inner = new HashMap<>(env);
                inner.put(l.param(), l.type());                    // replaces an outer binding: shadowing
                return new Fn(l.type(), typeOf(l.body(), inner));
            }
            case App a -> {
                Type f = typeOf(a.fn(), env), x = typeOf(a.arg(), env);
                if (!(f instanceof Fn fn)) throw new TypeError("not a function: " + f);
                if (!fn.from().equals(x)) throw new TypeError("argument has type " + x + ", expected " + fn.from());
                return fn.to();
            }
            case Add a -> {
                if (typeOf(a.left(), env).equals(INT) && typeOf(a.right(), env).equals(INT)) return INT;
                throw new TypeError("+ needs Int");
            }
            case If i -> {
                if (!typeOf(i.cond(), env).equals(BOOL)) throw new TypeError("condition must be Bool");
                Type a = typeOf(i.then(), env), b = typeOf(i.els(), env);
                if (!a.equals(b)) throw new TypeError("branches differ: " + a + " vs " + b);
                return a;
            }
        }
    }

    static Object typeOrError(Term t) {
        try { return typeOf(t, Map.of()); } catch (TypeError e) { return "TypeError"; }
    }

    // CHECKS
    public static void main(String[] args) {
        Term inc = new Lam("x", INT, new Add(new Var("x"), new Lit(1)));
        check("literals and a lambda", List.of(INT, BOOL, new Fn(INT, INT)),
                () -> List.of(typeOrError(new Lit(3)), typeOrError(new BoolLit(true)), typeOrError(inc)));
        Term apply = new Lam("f", new Fn(INT, INT), new Lam("n", INT, new App(new Var("f"), new Var("n"))));
        check("applying a function gives its result type", List.of(INT, new Fn(new Fn(INT, INT), new Fn(INT, INT))),
                () -> List.of(typeOrError(new App(inc, new Lit(41))), typeOrError(apply)));
        check("wrong argument, or applying a non-function, is a TypeError", List.of("TypeError", "TypeError"),
                () -> List.of(typeOrError(new App(inc, new BoolLit(true))), typeOrError(new App(new Lit(3), new Lit(4)))));
        check("if needs a Bool condition and branches of one type", List.of(INT, "TypeError", "TypeError"),
                () -> List.of(typeOrError(new If(new BoolLit(true), new Lit(1), new Lit(2))),
                        typeOrError(new If(new Lit(1), new Lit(1), new Lit(2))),
                        typeOrError(new If(new BoolLit(true), new Lit(1), new BoolLit(false)))));
        check("variables come from the environment, and inner binders shadow outer ones", List.of("TypeError", new Fn(INT, new Fn(BOOL, BOOL))),
                () -> List.of(typeOrError(new Var("x")), typeOrError(new Lam("x", INT, new Lam("x", BOOL, new Var("x"))))));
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
