import java.util.*;

// Semantic analysis: resolve every name to its declaration and give every expression a type.
public class Checker {
    final List<String> errors = new ArrayList<>();
    final IdentityHashMap<Expr, String> types = new IdentityHashMap<>();   // per node, not per equal-looking node
    private final List<Fun> funs;
    private final Map<String, Fun> sigs = new LinkedHashMap<>();
    private final Deque<Map<String, String>> scopes = new ArrayDeque<>();   // innermost block first: name -> type
    private Fun current;

    Checker(List<Fun> funs) { this.funs = funs; }

    List<String> check() {
        for (Fun f : funs) if (sigs.putIfAbsent(f.name(), f) != null) error(f.line(), "function '" + f.name() + "' is already defined");
        Fun main = sigs.get("main");                                         // pass 1 collected every signature, so calls
        if (main == null || !main.params().isEmpty() || !main.ret().equals("int"))   // may come before definitions
            error(1, "expected fun main(): int");
        for (Fun f : funs) {
            current = f;
            scopes.clear();
            scopes.push(new HashMap<>());
            for (Fun.Param p : f.params()) { knownType(p.type(), f.line()); declare(p.name(), p.type(), f.line()); }
            knownType(f.ret(), f.line());
            f.body().forEach(this::stmt);
            if (!alwaysReturns(f.body())) error(f.line(), "function '" + f.name() + "' can reach its end without returning");
        }
        return errors;
    }

    private void error(int line, String msg) { errors.add("line " + line + ": " + msg); }
    private void knownType(String t, int line) { if (!t.equals("int") && !t.equals("bool")) error(line, "unknown type '" + t + "'"); }

    private void declare(String name, String type, int line) {
        if (scopes.peek().putIfAbsent(name, type) != null) error(line, "'" + name + "' is already declared in this block");
    }
    private String lookup(String name) {
        for (Map<String, String> scope : scopes) if (scope.containsKey(name)) return scope.get(name);   // innermost first
        return null;
    }

    private void block(List<Stmt> stmts) {
        scopes.push(new HashMap<>());
        stmts.forEach(this::stmt);
        scopes.pop();
    }

    private void stmt(Stmt s) {
        switch (s) {
            case Stmt.VarDecl v -> declare(v.name(), expr(v.init()), v.line());
            case Stmt.Assign a -> {
                String t = lookup(a.name());
                if (t == null) { error(a.line(), "assignment to undeclared variable '" + a.name() + "'"); return; }
                expect(expr(a.value()), t, a.line(), "variable '" + a.name() + "'");
            }
            case Stmt.If i -> { expect(expr(i.cond()), "bool", i.line(), "an if condition"); block(i.then()); block(i.els()); }
            case Stmt.While w -> { expect(expr(w.cond()), "bool", w.line(), "a while condition"); block(w.body()); }
            case Stmt.Return r -> expect(expr(r.value()), current.ret(), r.line(), "the result of '" + current.name() + "'");
            case Stmt.Print p -> expr(p.value());
        }
    }

    private void expect(String actual, String wanted, int line, String what) {
        if (!actual.equals(wanted) && !actual.equals("?")) error(line, what + " needs " + wanted + ", not " + actual);
    }

    // Returns the expression's type, or "?" after an error (so one mistake isn't reported five times).
    private String expr(Expr e) {
        String t = switch (e) {
            case Expr.IntLit n -> "int";
            case Expr.BoolLit b -> "bool";
            case Expr.Name n -> {
                String found = lookup(n.name());
                if (found == null) { error(n.line(), "undefined variable '" + n.name() + "'"); yield "?"; }
                yield found;
            }
            case Expr.Unary u -> {
                String want = u.op().equals("-") ? "int" : "bool";
                expect(expr(u.operand()), want, u.line(), "operator " + u.op());
                yield want;
            }
            case Expr.Binary b -> {
                String l = expr(b.left()), r = expr(b.right());
                switch (b.op()) {
                    case "==", "!=" -> {
                        if (!l.equals(r) && !l.equals("?") && !r.equals("?")) error(b.line(), "cannot compare " + l + " with " + r);
                        yield "bool";
                    }
                    case "<", "<=", ">", ">=" -> {
                        expect(l, "int", b.line(), "operator " + b.op()); expect(r, "int", b.line(), "operator " + b.op());
                        yield "bool";
                    }
                    default -> {
                        expect(l, "int", b.line(), "operator " + b.op()); expect(r, "int", b.line(), "operator " + b.op());
                        yield "int";
                    }
                }
            }
            case Expr.Call c -> {
                Fun f = sigs.get(c.name());
                List<String> argTypes = c.args().stream().map(this::expr).toList();
                if (f == null) { error(c.line(), "undefined function '" + c.name() + "'"); yield "?"; }
                if (f.params().size() != c.args().size()) {
                    error(c.line(), "'" + c.name() + "' takes " + f.params().size() + " argument(s), not " + c.args().size());
                    yield f.ret();
                }
                for (int k = 0; k < argTypes.size(); k++)
                    expect(argTypes.get(k), f.params().get(k).type(), c.line(), "parameter '" + f.params().get(k).name() + "' of '" + c.name() + "'");
                yield f.ret();
            }
        };
        types.put(e, t);
        return t;
    }

    // Conservative, like javac's "missing return statement": a while loop never counts as returning.
    private static boolean alwaysReturns(List<Stmt> stmts) {
        return stmts.stream().anyMatch(s -> s instanceof Stmt.Return
                || s instanceof Stmt.If i && alwaysReturns(i.then()) && alwaysReturns(i.els()));
    }
}
