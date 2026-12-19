// The simply typed lambda calculus with Int and Bool: typing rules, small-step rules, and a soundness test.
import java.util.*;

public class Stlc {
    sealed interface Type permits TInt, TBool, Fn {}
    record TInt() implements Type { public String toString() { return "Int"; } }
    record TBool() implements Type { public String toString() { return "Bool"; } }
    record Fn(Type from, Type to) implements Type {
        public String toString() { return (from instanceof Fn ? "(" + from + ")" : from.toString()) + " -> " + to; }
    }
    static final Type INT = new TInt(), BOOL = new TBool();

    sealed interface Term permits Lit, BoolLit, Var, Lam, App, Add, IsZero, If {}
    record Lit(int n) implements Term {}
    record BoolLit(boolean b) implements Term {}
    record Var(String name) implements Term {}
    record Lam(String param, Type type, Term body) implements Term {}
    record App(Term fn, Term arg) implements Term {}
    record Add(Term left, Term right) implements Term {}
    record IsZero(Term arg) implements Term {}
    record If(Term cond, Term then, Term els) implements Term {}

    static String show(Term t) {
        return switch (t) {
            case Lit l -> "" + l.n();
            case BoolLit b -> "" + b.b();
            case Var v -> v.name();
            case Lam l -> "\\" + l.param() + ":" + l.type() + ". " + show(l.body());
            case App a -> wrap(a.fn()) + " " + wrap(a.arg());
            case Add a -> wrap(a.left()) + " + " + wrap(a.right());
            case IsZero z -> "iszero " + wrap(z.arg());
            case If i -> "if " + show(i.cond()) + " then " + show(i.then()) + " else " + show(i.els());
        };
    }
    static String wrap(Term t) { return t instanceof Lit || t instanceof BoolLit || t instanceof Var ? show(t) : "(" + show(t) + ")"; }

    static class TypeError extends Exception { TypeError(String m) { super(m); } }

    // One branch per typing rule. buggyIf = true seeds a wrong rule: "if has the type of its then-branch".
    static Type typeOf(Term t, Map<String, Type> env, boolean buggyIf) throws TypeError {
        switch (t) {
            case Lit l -> { return INT; }                                        // T-Int
            case BoolLit b -> { return BOOL; }                                   // T-Bool
            case Var v -> {                                                      // T-Var
                Type ty = env.get(v.name());
                if (ty == null) throw new TypeError("unbound variable " + v.name());
                return ty;
            }
            case Lam l -> {                                                      // T-Abs
                var inner = new HashMap<>(env);
                inner.put(l.param(), l.type());
                return new Fn(l.type(), typeOf(l.body(), inner, buggyIf));
            }
            case App a -> {                                                      // T-App
                Type f = typeOf(a.fn(), env, buggyIf), x = typeOf(a.arg(), env, buggyIf);
                if (!(f instanceof Fn fn)) throw new TypeError("applying a non-function of type " + f);
                if (!fn.from().equals(x)) throw new TypeError("argument has type " + x + ", expected " + fn.from());
                return fn.to();
            }
            case Add a -> {                                                      // T-Add
                if (!typeOf(a.left(), env, buggyIf).equals(INT) || !typeOf(a.right(), env, buggyIf).equals(INT))
                    throw new TypeError("+ needs Int operands");
                return INT;
            }
            case IsZero z -> {
                if (!typeOf(z.arg(), env, buggyIf).equals(INT)) throw new TypeError("iszero needs an Int");
                return BOOL;
            }
            case If i -> {                                                       // T-If
                Type c = typeOf(i.cond(), env, buggyIf);
                if (!c.equals(BOOL)) throw new TypeError("if condition must be Bool, found " + c);
                Type a = typeOf(i.then(), env, buggyIf);
                if (buggyIf) return a;
                Type b = typeOf(i.els(), env, buggyIf);
                if (!a.equals(b)) throw new TypeError("if branches differ: " + a + " vs " + b);
                return a;
            }
        }
    }

    static Type typeOrNull(Term t, boolean buggyIf) {
        try { return typeOf(t, Map.of(), buggyIf); } catch (TypeError e) { return null; }
    }

    static boolean isValue(Term t) { return t instanceof Lit || t instanceof BoolLit || t instanceof Lam; }

    // Closed programs only substitute closed values, so no binder can capture anything here.
    static Term subst(Term t, String x, Term v) {
        return switch (t) {
            case Var var -> var.name().equals(x) ? v : var;
            case Lam l -> l.param().equals(x) ? l : new Lam(l.param(), l.type(), subst(l.body(), x, v));
            case App a -> new App(subst(a.fn(), x, v), subst(a.arg(), x, v));
            case Add a -> new Add(subst(a.left(), x, v), subst(a.right(), x, v));
            case IsZero z -> new IsZero(subst(z.arg(), x, v));
            case If i -> new If(subst(i.cond(), x, v), subst(i.then(), x, v), subst(i.els(), x, v));
            case Lit l -> l;
            case BoolLit b -> b;
        };
    }

    // One small step, call-by-value. null means: no rule applies (a value, or stuck).
    static Term step(Term t) {
        switch (t) {
            case App a -> {
                if (!isValue(a.fn())) { Term f = step(a.fn()); return f == null ? null : new App(f, a.arg()); }    // E-App1
                if (!isValue(a.arg())) { Term x = step(a.arg()); return x == null ? null : new App(a.fn(), x); }  // E-App2
                return a.fn() instanceof Lam l ? subst(l.body(), l.param(), a.arg()) : null;                       // E-AppAbs
            }
            case Add a -> {
                if (!isValue(a.left())) { Term l = step(a.left()); return l == null ? null : new Add(l, a.right()); }
                if (!isValue(a.right())) { Term r = step(a.right()); return r == null ? null : new Add(a.left(), r); }
                return a.left() instanceof Lit l && a.right() instanceof Lit r ? new Lit(l.n() + r.n()) : null;  // E-Add
            }
            case IsZero z -> {
                if (!isValue(z.arg())) { Term x = step(z.arg()); return x == null ? null : new IsZero(x); }
                return z.arg() instanceof Lit l ? new BoolLit(l.n() == 0) : null;
            }
            case If i -> {
                if (i.cond() instanceof BoolLit(boolean b)) return b ? i.then() : i.els();                         // E-IfTrue, E-IfFalse
                if (isValue(i.cond())) return null;
                Term c = step(i.cond());                                                                           // E-If
                return c == null ? null : new If(c, i.then(), i.els());
            }
            default -> { return null; }
        }
    }

    // Random terms, most of them ill-typed: the type checker has to sort them out.
    static class Gen {
        private final Random r;
        private int fresh = 0;
        Gen(int seed) { r = new Random(seed); }

        Type type() { return switch (r.nextInt(4)) { case 0, 1 -> INT; case 2 -> BOOL; default -> new Fn(INT, INT); }; }

        Term term(int depth, List<String> vars) {
            int k = depth == 0 ? r.nextInt(3) : r.nextInt(8);
            switch (k) {
                case 0: return new Lit(r.nextInt(3));
                case 1: return new BoolLit(r.nextBoolean());
                case 2: return vars.isEmpty() ? new Lit(1) : new Var(vars.get(r.nextInt(vars.size())));
                case 3: {
                    String x = "x" + fresh++;
                    Type ty = type();
                    var inner = new ArrayList<>(vars);
                    inner.add(x);
                    return new Lam(x, ty, term(depth - 1, inner));
                }
                case 4: case 5: return new App(term(depth - 1, vars), term(depth - 1, vars));
                case 6: return r.nextBoolean() ? new Add(term(depth - 1, vars), term(depth - 1, vars)) : new IsZero(term(depth - 1, vars));
                default: return new If(term(depth - 1, vars), term(depth - 1, vars), term(depth - 1, vars));
            }
        }

        // Type-directed: builds a closed term of type ty, so every one of them is well-typed.
        Term typed(Type ty, int depth, Map<String, Type> env) {
            List<String> vars = new ArrayList<>();
            env.forEach((name, t) -> { if (t.equals(ty)) vars.add(name); });
            if (!vars.isEmpty() && r.nextInt(3) == 0) return new Var(vars.get(r.nextInt(vars.size())));
            if (depth == 0 || r.nextInt(4) == 0) {
                if (ty instanceof Fn fn) return lam(fn, 0, env);
                return ty.equals(INT) ? new Lit(r.nextInt(3)) : new BoolLit(r.nextBoolean());
            }
            switch (r.nextInt(3)) {
                case 0: { Type a = type(); return new App(typed(new Fn(a, ty), depth - 1, env), typed(a, depth - 1, env)); }
                case 1: return new If(typed(BOOL, depth - 1, env), typed(ty, depth - 1, env), typed(ty, depth - 1, env));
                default:
                    if (ty instanceof Fn fn) return lam(fn, depth - 1, env);
                    if (ty.equals(INT)) return new Add(typed(INT, depth - 1, env), typed(INT, depth - 1, env));
                    return new IsZero(typed(INT, depth - 1, env));
            }
        }

        private Term lam(Fn fn, int depth, Map<String, Type> env) {
            String x = "x" + fresh++;
            var inner = new LinkedHashMap<>(env);
            inner.put(x, fn.from());
            return new Lam(x, fn.from(), typed(fn.to(), depth, inner));
        }
    }

    public static void main(String[] args) {
        Term inc = new App(new Lam("x", INT, new Add(new Var("x"), new Lit(1))), new Lit(41));
        Term bad = new If(new Lit(1), new Lit(2), new Lit(3));
        for (Term t : List.of(inc, bad)) {
            String ty;
            try { ty = "" + typeOf(t, Map.of(), false); } catch (TypeError e) { ty = "type error: " + e.getMessage(); }
            List<String> trace = new ArrayList<>();
            Term cur = t, prev = t;
            for (; cur != null; prev = cur, cur = step(cur)) trace.add(show(cur));
            System.out.println(show(t) + " : " + ty + "\n  " + String.join(" -> ", trace) + (isValue(prev) ? "" : "   STUCK"));
        }

        int programs = 0, steps = 0, progressFail = 0, preserveFail = 0;
        Gen gen = new Gen(42);
        for (int k = 0; k < 100_000; k++) {
            Type want = gen.type();
            Term t = gen.typed(want, 5, new LinkedHashMap<>());
            if (!want.equals(typeOrNull(t, false))) throw new AssertionError(show(t));
            programs++;
            while (!isValue(t)) {
                Term next = step(t);
                if (next == null) { progressFail++; break; }                       // progress
                t = next;
                steps++;
                if (!want.equals(typeOrNull(t, false))) { preserveFail++; break; } // preservation
            }
        }
        System.out.println(programs + " random well-typed programs (seed 42), run to a value:");
        System.out.println("  " + steps + " steps checked: progress failures " + progressFail + ", preservation failures " + preserveFail);
        int illTyped = 0, stuck = 0, fine = 0;
        for (int k = 0; k < 100_000; k++) {
            Term t = gen.term(4, List.of());
            if (typeOrNull(t, false) != null) continue;
            illTyped++;
            int n = 0;
            while (n++ < 100) { Term next = step(t); if (next == null) break; t = next; }
            if (isValue(t)) fine++; else if (n <= 100) stuck++;
        }
        System.out.println(illTyped + " random ill-typed programs: " + stuck + " got stuck, " + fine + " reached a value anyway, "
                + (illTyped - stuck - fine) + " still running after 100 steps");

        Gen bugGen = new Gen(7);
        Term[] smallest = null;
        for (int k = 0; k < 200_000; k++) {
            Term t = bugGen.term(3, List.of());
            Type ty = typeOrNull(t, true);
            if (ty == null) continue;
            Term next = step(t);
            if (next == null) continue;
            Type after = typeOrNull(next, true);
            if (after == null) continue;
            if (!after.equals(ty) && (smallest == null || show(t).length() < show(smallest[0]).length())) smallest = new Term[]{t, next};
        }
        if (smallest != null) {
            System.out.println("with the buggy T-If rule, smallest preservation failure found:");
            System.out.println("  " + show(smallest[0]) + " : " + typeOrNull(smallest[0], true) + "  ->  " + show(smallest[1]) + " : " + typeOrNull(smallest[1], true));
        }
    }
}
