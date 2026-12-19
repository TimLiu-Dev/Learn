// Hindley-Milner type inference: fresh type variables, unification with an occurs check, let-polymorphism.
import java.util.*;
import java.util.regex.*;

public class Infer {
    sealed interface Ty permits TVar, TCon, TFun {}
    record TVar(int id) implements Ty {}
    record TCon(String name) implements Ty {}
    record TFun(Ty from, Ty to) implements Ty {}
    record Scheme(Set<Integer> vars, Ty type) {}                         // "for all vars. type"

    sealed interface Expr permits ENum, EBool, EVar, ELam, EApp, ELet, EIf {}
    record ENum(int n) implements Expr {}
    record EBool(boolean b) implements Expr {}
    record EVar(String name) implements Expr {}
    record ELam(String param, Expr body) implements Expr {}
    record EApp(Expr fn, Expr arg) implements Expr {}
    record ELet(String name, Expr value, Expr body) implements Expr {}
    record EIf(Expr cond, Expr then, Expr els) implements Expr {}

    static class TypeError extends RuntimeException { TypeError(String m) { super(m); } }

    // expr := "\" name+ "." expr | "let" name "=" expr "in" expr | "if" expr "then" expr "else" expr | atom+
    static class Parser {
        private final List<String> toks = new ArrayList<>();
        private int i = 0;

        Parser(String src) {
            Matcher m = Pattern.compile("\\\\|\\.|\\(|\\)|=|[A-Za-z0-9_]+").matcher(src);
            while (m.find()) toks.add(m.group());
            toks.add("<end>");
        }

        private void eat(String s) { if (!toks.get(i++).equals(s)) throw new TypeError("expected " + s + " at token " + (i - 1)); }

        Expr expr() {
            switch (toks.get(i)) {
                case "\\" -> {
                    i++;
                    List<String> ps = new ArrayList<>();
                    while (!toks.get(i).equals(".")) ps.add(toks.get(i++));
                    i++;
                    Expr body = expr();
                    for (int k = ps.size() - 1; k >= 0; k--) body = new ELam(ps.get(k), body);
                    return body;
                }
                case "let" -> { i++; String x = toks.get(i++); eat("="); Expr v = expr(); eat("in"); return new ELet(x, v, expr()); }
                case "if" -> { i++; Expr c = expr(); eat("then"); Expr t = expr(); eat("else"); return new EIf(c, t, expr()); }
                default -> {
                    Expr e = atom();
                    while (!Set.of(")", "in", "then", "else", "<end>").contains(toks.get(i))) e = new EApp(e, atom());
                    return e;
                }
            }
        }

        private Expr atom() {
            String t = toks.get(i++);
            if (t.equals("(")) { Expr e = expr(); eat(")"); return e; }
            if (t.equals("true") || t.equals("false")) return new EBool(t.equals("true"));
            if (Character.isDigit(t.charAt(0))) return new ENum(Integer.parseInt(t));
            if (t.equals("\\") || t.equals("let") || t.equals("if")) { i--; return expr(); }   // a lambda as the last argument
            return new EVar(t);
        }
    }

    static final Ty INT = new TCon("int"), BOOL = new TCon("bool");
    static final Map<String, Scheme> BUILTINS = Map.of(
            "add", new Scheme(Set.of(), new TFun(INT, new TFun(INT, INT))),
            "iszero", new Scheme(Set.of(), new TFun(INT, BOOL)));

    private final Map<Integer, Ty> subst = new HashMap<>();              // solved type variables
    private final boolean trace;
    private int next = 0;

    Infer(boolean trace) { this.trace = trace; }

    private TVar fresh() { return new TVar(next++); }

    Ty resolve(Ty t) {                                                   // apply the substitution all the way down
        return switch (t) {
            case TVar v -> subst.containsKey(v.id()) ? resolve(subst.get(v.id())) : v;
            case TFun f -> new TFun(resolve(f.from()), resolve(f.to()));
            case TCon c -> c;
        };
    }

    private boolean occurs(int id, Ty t) {
        return switch (resolve(t)) {
            case TVar v -> v.id() == id;
            case TFun f -> occurs(id, f.from()) || occurs(id, f.to());
            case TCon c -> false;
        };
    }

    void unify(Ty a, Ty b) {
        Ty x = resolve(a), y = resolve(b);
        if (x.equals(y)) return;
        if (x instanceof TVar v) bind(v, y);
        else if (y instanceof TVar v) bind(v, x);
        else if (x instanceof TFun f && y instanceof TFun g) { unify(f.from(), g.from()); unify(f.to(), g.to()); }
        else throw new TypeError("cannot unify " + pretty(" with ", x, y));
    }

    private void bind(TVar v, Ty t) {
        if (occurs(v.id(), t)) throw new TypeError("infinite type " + pretty(" = ", v, t));   // the occurs check
        if (trace) System.out.println("    t" + v.id() + " := " + raw(t));
        subst.put(v.id(), t);
    }

    private Set<Integer> freeVars(Ty t) {
        return switch (resolve(t)) {
            case TVar v -> Set.of(v.id());
            case TFun f -> { var s = new HashSet<>(freeVars(f.from())); s.addAll(freeVars(f.to())); yield s; }
            case TCon c -> Set.of();
        };
    }

    private Scheme generalize(Map<String, Scheme> env, Ty t) {
        Set<Integer> vars = new HashSet<>(freeVars(t));
        for (Scheme s : env.values()) {
            Set<Integer> free = new HashSet<>(freeVars(s.type()));
            free.removeAll(s.vars());
            vars.removeAll(free);
        }
        return new Scheme(vars, resolve(t));
    }

    private Ty instantiate(Scheme s) {
        Map<Integer, Ty> fresh = new HashMap<>();
        for (int v : s.vars()) fresh.put(v, fresh());
        return replace(s.type(), fresh);
    }

    private static Ty replace(Ty t, Map<Integer, Ty> m) {
        return switch (t) {
            case TVar v -> m.getOrDefault(v.id(), v);
            case TFun f -> new TFun(replace(f.from(), m), replace(f.to(), m));
            case TCon c -> c;
        };
    }

    private static Map<String, Scheme> with(Map<String, Scheme> env, String name, Scheme s) {
        var m = new HashMap<>(env);
        m.put(name, s);
        return m;
    }

    Ty infer(Map<String, Scheme> env, Expr e) {
        switch (e) {
            case ENum n -> { return INT; }
            case EBool b -> { return BOOL; }
            case EVar v -> {
                Scheme s = env.get(v.name());
                if (s == null) throw new TypeError("unbound variable " + v.name());
                return instantiate(s);
            }
            case ELam l -> {
                TVar a = fresh();                                        // the parameter's type: unknown for now
                return new TFun(a, infer(with(env, l.param(), new Scheme(Set.of(), a)), l.body()));
            }
            case EApp app -> {
                Ty f = infer(env, app.fn());
                Ty x = infer(env, app.arg());
                TVar r = fresh();
                unify(f, new TFun(x, r));                                // f must be a function from x's type to something
                return r;
            }
            case ELet let -> {
                Ty v = infer(env, let.value());
                return infer(with(env, let.name(), generalize(env, v)), let.body());   // let-polymorphism happens here
            }
            case EIf i -> {
                unify(infer(env, i.cond()), BOOL);
                Ty t = infer(env, i.then());
                unify(t, infer(env, i.els()));
                return t;
            }
        }
    }

    static String raw(Ty t) {                                            // t3, for the trace
        return switch (t) {
            case TVar v -> "t" + v.id();
            case TCon c -> c.name();
            case TFun f -> (f.from() instanceof TFun ? "(" + raw(f.from()) + ")" : raw(f.from())) + " -> " + raw(f.to());
        };
    }

    static String pretty(String sep, Ty... ts) {                         // 'a, 'b ... in order of appearance
        Map<Integer, String> names = new LinkedHashMap<>();
        List<String> parts = new ArrayList<>();
        for (Ty t : ts) parts.add(name(t, names));
        return String.join(sep, parts);
    }

    private static String name(Ty t, Map<Integer, String> names) {
        return switch (t) {
            case TVar v -> names.computeIfAbsent(v.id(), k -> "'" + (char) ('a' + names.size()));
            case TCon c -> c.name();
            case TFun f -> (f.from() instanceof TFun ? "(" + name(f.from(), names) + ")" : name(f.from(), names)) + " -> " + name(f.to(), names);
        };
    }

    static String typeOf(String src, boolean trace) {
        try {
            Infer inf = new Infer(trace);
            return pretty("", inf.resolve(inf.infer(BUILTINS, new Parser(src).expr())));
        } catch (TypeError e) {
            return "type error: " + e.getMessage();
        }
    }

    public static void main(String[] args) {
        System.out.println("trace for \\f. \\x. f (f x):");
        System.out.println("  : " + typeOf("\\f. \\x. f (f x)", true));
        for (String src : List.of(
                "\\x. x",
                "\\f. \\g. \\x. f (g x)",
                "\\x. add x 1",
                "let id = \\x. x in if id true then id 1 else 0",
                "(\\id. if id true then id 1 else 0) (\\x. x)",
                "\\x. x x",
                "let twice = \\f. \\x. f (f x) in twice twice (add 1) 0",
                "if iszero 0 then 1 else false"))
            System.out.println(String.format("%-56s", src) + " : " + typeOf(src, false));
    }
}
