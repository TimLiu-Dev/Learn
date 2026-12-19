import java.util.*;
import java.util.stream.*;

// Three-address code in basic blocks: the compiler's middle.
public class Ir {
    sealed interface Opnd permits K, Vr {}
    record K(int value) implements Opnd { public String toString() { return "" + value; } }        // a constant
    record Vr(String name) implements Opnd { public String toString() { return name; } }         // a variable or temporary

    sealed interface Ins permits Copy, BinI, UnI, CallI, PrintI {}                              // at most one operator each
    record Copy(String dst, Opnd src) implements Ins { public String toString() { return dst + " = " + src; } }
    record BinI(String dst, String op, Opnd a, Opnd b) implements Ins { public String toString() { return dst + " = " + a + " " + op + " " + b; } }
    record UnI(String dst, String op, Opnd a) implements Ins { public String toString() { return dst + " = " + op + a; } }
    record CallI(String dst, String fn, List<Opnd> args) implements Ins {
        public String toString() { return dst + " = call " + fn + "(" + args.stream().map(Object::toString).collect(Collectors.joining(", ")) + ")"; }
    }
    record PrintI(Opnd a, boolean bool) implements Ins { public String toString() { return "print " + a; } }

    sealed interface Term permits Jump, Branch, Ret {}                                          // how a block ends
    record Jump(String to) implements Term { public String toString() { return "goto " + to; } }
    record Branch(Opnd cond, String t, String f) implements Term { public String toString() { return "if " + cond + " goto " + t + " else " + f; } }
    record Ret(Opnd value) implements Term { public String toString() { return "return " + value; } }

    static class Block {
        final String label;
        final List<Ins> ins = new ArrayList<>();
        Term term;
        Block(String label) { this.label = label; }
    }

    static class IrFun {
        final String name, ret;
        final List<Fun.Param> params;
        final List<Block> blocks;
        IrFun(String name, List<Fun.Param> params, String ret, List<Block> blocks) { this.name = name; this.params = params; this.ret = ret; this.blocks = blocks; }

        Block block(String label) { return blocks.stream().filter(b -> b.label.equals(label)).findFirst().orElseThrow(); }
        List<String> succ(Block b) {
            return switch (b.term) {
                case Jump j -> List.of(j.to());
                case Branch br -> List.of(br.t(), br.f());
                case null, default -> List.of();
            };
        }
        int size() { return blocks.stream().mapToInt(b -> b.ins.size() + 1).sum(); }
        public String toString() {
            StringBuilder sb = new StringBuilder("fun " + name + "(" + params.stream().map(Fun.Param::name).collect(Collectors.joining(", ")) + ")\n");
            for (Block b : blocks) {
                sb.append(b.label).append(":\n");
                for (Ins i : b.ins) sb.append("  ").append(i).append("\n");
                sb.append("  ").append(b.term).append("\n");
            }
            return sb.toString();
        }
    }

    static List<Opnd> uses(Ins i) {
        return switch (i) {
            case Copy c -> List.of(c.src());
            case BinI b -> List.of(b.a(), b.b());
            case UnI u -> List.of(u.a());
            case CallI c -> c.args();
            case PrintI p -> List.of(p.a());
        };
    }
    static List<Opnd> uses(Term t) {
        return switch (t) {
            case Branch b -> List.of(b.cond());
            case Ret r -> List.of(r.value());
            case null, default -> List.of();
        };
    }
    static String def(Ins i) {
        return switch (i) {
            case Copy c -> c.dst();
            case BinI b -> b.dst();
            case UnI u -> u.dst();
            case CallI c -> c.dst();
            case PrintI p -> null;
        };
    }
    static void addVars(Collection<String> into, List<Opnd> ops) {
        for (Opnd o : ops) if (o instanceof Vr v) into.add(v.name());
    }

    static List<IrFun> lowerAll(String src) {
        List<Fun> funs = Parser.parse(src);
        Checker checker = new Checker(funs);
        List<String> errors = checker.check();
        if (!errors.isEmpty()) throw new CompileError(String.join("\n", errors));
        return funs.stream().map(f -> new Lower(f, checker.types).lower()).toList();
    }
}
