import java.util.*;

// Lowering: one walk over the tree, appending three-address code to the current block.
public class Lower {
    private final Fun f;
    private final IdentityHashMap<Expr, String> types;
    private final List<Ir.Block> blocks = new ArrayList<>(List.of(new Ir.Block("entry")));
    private Ir.Block cur = blocks.get(0);
    private int temps = 0, labels = 0;
    private final Deque<Map<String, String>> scopes = new ArrayDeque<>();   // source name -> IR name
    private final Set<String> used = new HashSet<>();

    Lower(Fun f, IdentityHashMap<Expr, String> types) { this.f = f; this.types = types; }

    Ir.IrFun lower() {
        scopes.push(new HashMap<>());
        f.params().forEach(p -> declare(p.name()));
        f.body().forEach(this::stmt);
        if (cur.term == null) cur.term = new Ir.Ret(new Ir.K(0));          // only reachable if the checker was skipped
        Ir.IrFun fn = new Ir.IrFun(f.name(), f.params(), f.ret(), blocks);
        Opt.removeUnreachable(fn);
        return fn;
    }

    private String declare(String name) {
        String ir = name;
        int n = 1;
        while (!used.add(ir)) ir = name + "." + (++n);                     // a shadowing variable gets its own name
        scopes.peek().put(name, ir);
        return ir;
    }
    private String resolve(String name) {
        for (Map<String, String> s : scopes) if (s.containsKey(name)) return s.get(name);
        throw new IllegalStateException(name);
    }
    private String temp() { return "t" + (++temps); }
    private Ir.Block newBlock() { return new Ir.Block("L" + (++labels)); }
    private void start(Ir.Block b) { blocks.add(b); cur = b; }
    private void end(Ir.Term t) { if (cur.term == null) cur.term = t; }
    private void emit(Ir.Ins i) { cur.ins.add(i); }
    private void block(List<Stmt> stmts) { scopes.push(new HashMap<>()); stmts.forEach(this::stmt); scopes.pop(); }

    private void stmt(Stmt s) {
        switch (s) {
            case Stmt.VarDecl v -> { Ir.Opnd x = expr(v.init()); emit(new Ir.Copy(declare(v.name()), x)); }
            case Stmt.Assign a -> emit(new Ir.Copy(resolve(a.name()), expr(a.value())));
            case Stmt.Print p -> emit(new Ir.PrintI(expr(p.value()), "bool".equals(types.get(p.value()))));
            case Stmt.Return r -> { end(new Ir.Ret(expr(r.value()))); start(newBlock()); }   // code after a return lands in a dead block
            case Stmt.If i -> {
                Ir.Opnd c = expr(i.cond());
                Ir.Block then = newBlock();
                Ir.Block els = i.els().isEmpty() ? null : newBlock();
                Ir.Block join = newBlock();
                end(new Ir.Branch(c, then.label, (els == null ? join : els).label));
                start(then); block(i.then()); end(new Ir.Jump(join.label));
                if (els != null) { start(els); block(i.els()); end(new Ir.Jump(join.label)); }
                start(join);
            }
            case Stmt.While w -> {
                Ir.Block head = newBlock(), body = newBlock(), exit = newBlock();
                end(new Ir.Jump(head.label));
                start(head); end(new Ir.Branch(expr(w.cond()), body.label, exit.label));
                start(body); block(w.body()); end(new Ir.Jump(head.label));
                start(exit);
            }
        }
    }

    private Ir.Opnd expr(Expr e) {
        switch (e) {
            case Expr.IntLit n -> { return new Ir.K(n.value()); }
            case Expr.BoolLit b -> { return new Ir.K(b.value() ? 1 : 0); }                // the JVM stores booleans as ints too
            case Expr.Name n -> { return new Ir.Vr(resolve(n.name())); }
            case Expr.Unary u -> { Ir.Opnd a = expr(u.operand()); String t = temp(); emit(new Ir.UnI(t, u.op(), a)); return new Ir.Vr(t); }
            case Expr.Binary b -> {
                Ir.Opnd x = expr(b.left()), y = expr(b.right());
                String t = temp();
                emit(new Ir.BinI(t, b.op(), x, y));
                return new Ir.Vr(t);
            }
            case Expr.Call c -> {
                List<Ir.Opnd> args = c.args().stream().map(this::expr).toList();
                String t = temp();
                emit(new Ir.CallI(t, c.name(), args));
                return new Ir.Vr(t);
            }
        }
    }
}
