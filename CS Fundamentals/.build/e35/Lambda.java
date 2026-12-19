// The untyped lambda calculus: three kinds of term, one rule (beta), two evaluation strategies.
import java.util.*;
import java.util.function.UnaryOperator;
import java.util.regex.*;

public class Lambda {
    sealed interface Term permits V, Lam, App {}
    record V(String name) implements Term {}
    record Lam(String param, Term body) implements Term {}
    record App(Term fn, Term arg) implements Term {}
    record Result(Term term, int steps) {}                       // steps == -1: gave up

    static String show(Term t) {
        return switch (t) {
            case V v -> v.name();
            case Lam l -> "\\" + l.param() + ". " + show(l.body());
            case App a -> (a.fn() instanceof Lam ? "(" + show(a.fn()) + ")" : show(a.fn()))
                    + " " + (a.arg() instanceof V ? show(a.arg()) : "(" + show(a.arg()) + ")");
        };
    }

    // term := "\" name+ "." term | atom+        atom := name | "(" term ")"
    static class Parser {
        private final List<String> toks = new ArrayList<>();
        private int i = 0;

        Parser(String src) {
            Matcher m = Pattern.compile("\\\\|\\.|\\(|\\)|[A-Za-z0-9_']+").matcher(src);
            while (m.find()) toks.add(m.group());
        }

        Term term() {
            if (toks.get(i).equals("\\")) {
                i++;
                List<String> params = new ArrayList<>();
                while (!toks.get(i).equals(".")) params.add(toks.get(i++));
                i++;                                             // skip "."
                Term body = term();
                for (int k = params.size() - 1; k >= 0; k--) body = new Lam(params.get(k), body);
                return body;
            }
            Term t = atom();
            while (i < toks.size() && !toks.get(i).equals(")"))  // application is left-associative
                t = new App(t, toks.get(i).equals("\\") ? term() : atom());
            return t;
        }

        private Term atom() {
            if (!toks.get(i).equals("(")) return new V(toks.get(i++));
            i++;
            Term t = term();
            i++;                                                 // skip ")"
            return t;
        }
    }

    static Term parse(String src) { return new Parser(src).term(); }

    static Set<String> freeVars(Term t) {
        return switch (t) {
            case V v -> Set.of(v.name());
            case Lam l -> { var s = new HashSet<>(freeVars(l.body())); s.remove(l.param()); yield s; }
            case App a -> { var s = new HashSet<>(freeVars(a.fn())); s.addAll(freeVars(a.arg())); yield s; }
        };
    }

    // t[x := s], capture-avoiding: rename a binder that would capture a free variable of s.
    static Term subst(Term t, String x, Term s) {
        return switch (t) {
            case V v -> v.name().equals(x) ? s : v;
            case App a -> new App(subst(a.fn(), x, s), subst(a.arg(), x, s));
            case Lam l when l.param().equals(x) -> l;            // x is shadowed: stop
            case Lam l when !freeVars(s).contains(l.param()) -> new Lam(l.param(), subst(l.body(), x, s));
            case Lam l -> {
                String fresh = l.param() + "'";
                while (freeVars(s).contains(fresh) || freeVars(l.body()).contains(fresh)) fresh += "'";
                yield new Lam(fresh, subst(subst(l.body(), l.param(), new V(fresh)), x, s));
            }
        };
    }

    // Normal order: reduce the leftmost, outermost redex first, even under a lambda.
    static Term stepNormal(Term t) {
        switch (t) {
            case V v -> { return null; }
            case Lam l -> { Term b = stepNormal(l.body()); return b == null ? null : new Lam(l.param(), b); }
            case App a -> {
                if (a.fn() instanceof Lam l) return subst(l.body(), l.param(), a.arg());
                Term f = stepNormal(a.fn());
                if (f != null) return new App(f, a.arg());
                Term x = stepNormal(a.arg());
                return x == null ? null : new App(a.fn(), x);
            }
        }
    }

    // Call-by-value: evaluate the function, then the argument, then substitute. Never inside a lambda.
    static Term stepCbv(Term t) {
        if (!(t instanceof App a)) return null;                  // lambdas (and free names) are values
        if (a.fn() instanceof App) { Term f = stepCbv(a.fn()); return f == null ? null : new App(f, a.arg()); }
        if (a.arg() instanceof App) { Term x = stepCbv(a.arg()); return x == null ? null : new App(a.fn(), x); }
        return a.fn() instanceof Lam l ? subst(l.body(), l.param(), a.arg()) : null;
    }

    static Result run(Term t, UnaryOperator<Term> step) {
        for (int n = 0; n < 1000; n++) {
            Term next = step.apply(t);
            if (next == null) return new Result(t, n);
            t = next;
        }
        return new Result(t, -1);
    }

    static Term church(int n) {
        Term body = new V("x");
        for (int k = 0; k < n; k++) body = new App(new V("f"), body);
        return new Lam("f", new Lam("x", body));
    }

    static Integer unchurch(Term t) {                            // \f. \x. f (f ... (f x))
        if (!(t instanceof Lam(var f, Lam(var x, Term body)))) return null;
        int n = 0;
        while (body instanceof App(V(var g), Term arg) && g.equals("f")) { n++; body = arg; }
        return body.equals(new V("x")) ? n : null;
    }

    static final Map<String, Term> DEFS = Map.of(
            "plus", parse("\\m n f x. m f (n f x)"),
            "times", parse("\\m n f. m (n f)"),
            "K", parse("\\x y. x"),
            "I", parse("\\x. x"),
            "omega", parse("(\\x. x x) (\\x. x x)"));

    static Term expand(Term t) {                                 // replace names by their definitions
        return switch (t) {
            case V v when DEFS.containsKey(v.name()) -> DEFS.get(v.name());
            case V v when v.name().matches("[0-9]+") -> church(Integer.parseInt(v.name()));
            case V v -> v;
            case Lam l -> new Lam(l.param(), expand(l.body()));
            case App a -> new App(expand(a.fn()), expand(a.arg()));
        };
    }

    public static void main(String[] args) {
        System.out.println("capture: (\\x y. x) y  ->  " + show(stepNormal(parse("(\\x y. x) y"))));
        System.out.println("church 2 = " + show(church(2)));
        for (String src : List.of("plus 2 3", "times 2 3", "times 3 (plus 2 2)")) {
            Result r = run(expand(parse(src)), Lambda::stepNormal);
            System.out.println(src + "  ->  " + show(r.term()) + "  (normal order, " + r.steps() + " steps) = " + unchurch(r.term()));
        }
        Result weak = run(expand(parse("plus 2 3")), Lambda::stepCbv);
        String w = show(weak.term());
        System.out.println("plus 2 3, call-by-value stops at a lambda after " + weak.steps() + " steps: " + w.substring(0, 48) + "...");
        Map<String, UnaryOperator<Term>> strategies = new LinkedHashMap<>();
        strategies.put("normal order", Lambda::stepNormal);
        strategies.put("call-by-value", Lambda::stepCbv);
        strategies.forEach((name, step) -> {
            Result r = run(expand(parse("K I omega")), step);
            System.out.println("K I omega, " + name + ": " + (r.steps() < 0 ? "gave up after 1000 steps" : show(r.term()) + " in " + r.steps() + " steps"));
        });
    }
}
