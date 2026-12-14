import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

// An optimiser someone added to Calc, between the parser and the compiler. It folds constants
// and simplifies. It has two seeded bugs, each behind a switch so you can turn it off.
public class Fold {
    public static boolean zeroRule = true, pow2Table = true;

    private static final int[] POW2 = new int[31];               // 2^0 .. 2^30, a "fast path" for 2 ^ n
    static { for (int i = 0; i < POW2.length; i++) POW2[i] = 1 << i; }

    public static Expr optimize(Expr e) {
        return switch (e) {
            case Expr.Num n -> n;
            case Expr.Var v -> v;
            case Expr.Neg n -> {
                Expr inner = optimize(n.operand());
                yield inner instanceof Expr.Num k ? new Expr.Num(-k.value()) : new Expr.Neg(inner, n.at());
            }
            case Expr.Bin b -> {
                Expr l = optimize(b.left()), r = optimize(b.right());
                Expr zero = new Expr.Num(0);
                if (zeroRule && b.op() == T.STAR && (l.equals(zero) || r.equals(zero))) yield zero;               // x * 0 = 0
                if (pow2Table && b.op() == T.CARET && l.equals(new Expr.Num(2)) && r instanceof Expr.Num n && n.value() >= 0)
                    yield new Expr.Num(POW2[n.value()]);
                if (l instanceof Expr.Num a && r instanceof Expr.Num c) {
                    try { yield new Expr.Num(Interp.arith(b.op(), a.value(), c.value(), b.at().at())); }
                    catch (CalcError err) { yield new Expr.Bin(b.op(), l, r, b.at()); }               // 1 / 0 fails at run time
                }
                yield new Expr.Bin(b.op(), l, r, b.at());
            }
        };
    }

    public static Program optimize(Program p) {
        List<Program.Let> lets = new ArrayList<>();
        for (Program.Let let : p.lets()) lets.add(new Program.Let(let.name(), optimize(let.value())));
        return new Program(lets, optimize(p.result()));
    }

    // The two back ends as one-line pipelines, each returning its value or its error as text.
    public static String outcome(IntSupplier run) {
        try { return Integer.toString(run.getAsInt()); } catch (CalcError e) { return "CalcError: " + e.getMessage(); }
    }
    public static String interpreted(String src) { return outcome(() -> Interp.interpret(Parser.parse(src))); }
    public static String compiled(String src) { return outcome(() -> Vm.execute(new Compiler().compile(optimize(Parser.parse(src))))); }
}
