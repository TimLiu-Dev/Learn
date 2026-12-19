// MiniML: a tiny ML-like language. Parse, infer a type (Hindley-Milner), and only then evaluate.
import java.util.*;
import java.util.regex.*;

public class MiniMl {
    sealed interface Ty permits TVar, TCon, TFun {}
    record TVar(int id) implements Ty {}
    record TCon(String name) implements Ty {}
    record TFun(Ty from, Ty to) implements Ty {}
    record Scheme(Set<Integer> vars, Ty type) {}
    static final Ty INT = new TCon("int"), BOOL = new TCon("bool");

    sealed interface Expr permits ENum, EBool, EVar, ELam, EApp, ELet, EIf, EBin {}
    record ENum(int n) implements Expr {}
    record EBool(boolean b) implements Expr {}
    record EVar(String name) implements Expr {}
    record ELam(String param, Expr body) implements Expr {}
    record EApp(Expr fn, Expr arg) implements Expr {}
    record ELet(boolean rec, String name, Expr value, Expr body) implements Expr {}
    record EIf(Expr cond, Expr then, Expr els) implements Expr {}
    record EBin(String op, Expr left, Expr right) implements Expr {}

    static class MlError extends RuntimeException { MlError(String m) { super(m); } }

    // expr := "\" name+ "." expr | "let" ["rec"] name name* "=" expr "in" expr | "if" expr "then" expr "else" expr | cmp
    // cmp  := sum (("<" | "==") sum)?    sum := prod (("+" | "-") prod)*    prod := app ("*" app)*    app := atom+
    static class Parser {
        static final Set<String> STOP = Set.of("let", "rec", "in", "if", "then", "else");   // words that end an application
        private final List<String> toks = new ArrayList<>();
        private int i = 0;

        Parser(String src) {
            Matcher m = Pattern.compile("==|[\\\\.()=<+\\-*]|[A-Za-z0-9_]+|\\S").matcher(src);
            while (m.find()) toks.add(m.group());
            toks.add("<end>");
        }

        private String peek() { return toks.get(i); }
        private void eat(String s) {
            if (!peek().equals(s)) throw new MlError("expected '" + s + "' but found '" + peek() + "'");
            i++;
        }
        private static Expr lambdas(List<String> params, Expr body) {
            for (int k = params.size() - 1; k >= 0; k--) body = new ELam(params.get(k), body);
            return body;
        }

        Expr program() { Expr e = expr(); eat("<end>"); return e; }

        private Expr expr() {
            switch (peek()) {
                case "\\" -> { i++; List<String> ps = names(); eat("."); return lambdas(ps, expr()); }
                case "let" -> {
                    i++;
                    boolean rec = peek().equals("rec");
                    if (rec) i++;
                    List<String> ns = names();                           // let f x y = ... is let f = \x y. ...
                    eat("=");
                    Expr value = lambdas(ns.subList(1, ns.size()), expr());
                    eat("in");
                    return new ELet(rec, ns.get(0), value, expr());
                }
                case "if" -> { i++; Expr c = expr(); eat("then"); Expr t = expr(); eat("else"); return new EIf(c, t, expr()); }
                default -> { return cmp(); }
            }
        }
        private List<String> names() {
            List<String> ns = new ArrayList<>();
            while (Character.isLetter(peek().charAt(0))) ns.add(toks.get(i++));
            if (ns.isEmpty()) throw new MlError("expected a name");
            return ns;
        }
        private Expr cmp() {
            Expr l = sum();
            if (peek().equals("<") || peek().equals("==")) { String op = toks.get(i++); return new EBin(op, l, sum()); }
            return l;
        }
        private Expr sum() {
            Expr l = prod();
            while (peek().equals("+") || peek().equals("-")) { String op = toks.get(i++); l = new EBin(op, l, prod()); }
            return l;
        }
        private Expr prod() {
            Expr l = app();
            while (peek().equals("*")) { i++; l = new EBin("*", l, app()); }
            return l;
        }
        private Expr app() {
            Expr e = atom();
            while (peek().equals("(") || peek().equals("\\") || Character.isLetterOrDigit(peek().charAt(0)) && !STOP.contains(peek()))
                e = new EApp(e, atom());
            return e;
        }
        private Expr atom() {
            String t = toks.get(i++);
            if (t.equals("(")) { Expr e = expr(); eat(")"); return e; }
            if (t.equals("\\")) { i--; return expr(); }
            if (t.equals("true") || t.equals("false")) return new EBool(t.equals("true"));
            if (Character.isDigit(t.charAt(0))) return new ENum(Integer.parseInt(t));
            if (Character.isLetter(t.charAt(0)) && !STOP.contains(t)) return new EVar(t);
            throw new MlError("unexpected '" + t + "'");
        }
    }

    static class Infer {
        private final Map<Integer, Ty> subst = new HashMap<>();
        private int next = 0;
        private TVar fresh() { return new TVar(next++); }

        Ty resolve(Ty t) {
            return switch (t) {
                case TVar v -> subst.containsKey(v.id()) ? resolve(subst.get(v.id())) : v;
                case TFun f -> new TFun(resolve(f.from()), resolve(f.to()));
                case TCon c -> c;
            };
        }
        private Set<Integer> freeVars(Ty t) {
            return switch (resolve(t)) {
                case TVar v -> Set.of(v.id());
                case TFun f -> { var s = new HashSet<>(freeVars(f.from())); s.addAll(freeVars(f.to())); yield s; }
                case TCon c -> Set.of();
            };
        }
        private void unify(Ty a, Ty b) {
            Ty x = resolve(a), y = resolve(b);
            if (x.equals(y)) return;
            if (x instanceof TVar || y instanceof TVar) {
                TVar v = x instanceof TVar xv ? xv : (TVar) y;
                Ty t = v == x ? y : x;
                if (freeVars(t).contains(v.id())) throw new MlError("infinite type " + show(" = ", v, t));
                subst.put(v.id(), t);
            } else if (x instanceof TFun f && y instanceof TFun g) {
                unify(f.from(), g.from());
                unify(f.to(), g.to());
            } else throw new MlError("cannot unify " + show(" with ", x, y));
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
            Map<Integer, Ty> m = new HashMap<>();
            for (int v : s.vars()) m.put(v, fresh());
            return replace(s.type(), m);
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
                    if (s == null) throw new MlError("unbound variable " + v.name());
                    return instantiate(s);
                }
                case ELam l -> {
                    TVar a = fresh();
                    return new TFun(a, infer(with(env, l.param(), new Scheme(Set.of(), a)), l.body()));
                }
                case EApp app -> {
                    TVar r = fresh();
                    Ty f = infer(env, app.fn());
                    unify(f, new TFun(infer(env, app.arg()), r));
                    return r;
                }
                case ELet let -> {
                    Ty v;
                    if (!let.rec()) v = infer(env, let.value());
                    else {
                        TVar self = fresh();                             // recursive uses see one, unknown, monotype
                        v = infer(with(env, let.name(), new Scheme(Set.of(), self)), let.value());
                        unify(self, v);
                    }
                    return infer(with(env, let.name(), generalize(env, v)), let.body());
                }
                case EIf i -> {
                    unify(infer(env, i.cond()), BOOL);
                    Ty t = infer(env, i.then());
                    unify(t, infer(env, i.els()));
                    return t;
                }
                case EBin b -> {
                    unify(infer(env, b.left()), INT);
                    unify(infer(env, b.right()), INT);
                    return b.op().equals("<") || b.op().equals("==") ? BOOL : INT;
                }
            }
        }
    }

    static String show(String sep, Ty... ts) {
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

    // Values: Integer, Boolean, or a closure. The evaluator trusts the type checker and has no type errors of its own.
    record Closure(String param, Expr body, Map<String, Object> env) {}

    static Map<String, Object> bind(Map<String, Object> env, String name, Object v) {
        var m = new HashMap<>(env);
        m.put(name, v);
        return m;
    }

    static Object eval(Expr e, Map<String, Object> env) {
        switch (e) {
            case ENum n -> { return n.n(); }
            case EBool b -> { return b.b(); }
            case EVar v -> { return env.get(v.name()); }
            case ELam l -> { return new Closure(l.param(), l.body(), env); }
            case EApp a -> {
                Closure f = (Closure) eval(a.fn(), env);
                return eval(f.body(), bind(f.env(), f.param(), eval(a.arg(), env)));
            }
            case ELet let -> {
                if (!let.rec()) return eval(let.body(), bind(env, let.name(), eval(let.value(), env)));
                Map<String, Object> recEnv = new HashMap<>(env);         // the closure captures recEnv itself,
                recEnv.put(let.name(), eval(let.value(), recEnv));       // so it can see its own name
                return eval(let.body(), recEnv);
            }
            case EIf i -> { return (Boolean) eval(i.cond(), env) ? eval(i.then(), env) : eval(i.els(), env); }
            case EBin b -> {
                int x = (Integer) eval(b.left(), env), y = (Integer) eval(b.right(), env);
                return switch (b.op()) {
                    case "+" -> x + y;
                    case "-" -> x - y;
                    case "*" -> x * y;
                    case "<" -> x < y;
                    default -> x == y;
                };
            }
        }
    }

    static String run(String src) {
        try {
            Expr ast = new Parser(src).program();
            Infer inf = new Infer();
            String type = show("", inf.resolve(inf.infer(Map.of(), ast)));
            Object v = eval(ast, Map.of());
            return type + " = " + (v instanceof Closure ? "<fun>" : v);
        } catch (MlError e) {
            return "error: " + e.getMessage();
        }
    }

    public static void main(String[] args) {
        for (String src : List.of(
                "let rec fact n = if n < 1 then 1 else n * fact (n - 1) in fact 10",
                "let rec fib n = if n < 2 then n else fib (n - 1) + fib (n - 2) in fib 20",
                "let compose f g x = f (g x) in compose",
                "let id x = x in if id true then id 7 else 0",
                "let twice f x = f (f x) in twice (twice (\\x. x * 2)) 1",
                "let rec loop x = loop x in loop",
                "\\x. x + true",
                "(\\f. f 1) 5",
                "let rec len n = if n == 0 then 0 else 1 + len in len 3",
                "let x = 1 in y",
                "let f = 1 in f ("))
            System.out.println(src + "\n  : " + run(src));
    }
}
