import java.util.*;

// Optimisations on the IR.
public class Opt {
    static Integer eval(String op, int a, int b) {
        return switch (op) {
            case "+" -> a + b;
            case "-" -> a - b;
            case "*" -> a * b;                                               // wraps on overflow, exactly like iadd/imul
            case "/" -> b == 0 ? null : a / b;                               // leave a division by zero for run time
            case "%" -> b == 0 ? null : a % b;
            case "==" -> a == b ? 1 : 0;
            case "!=" -> a != b ? 1 : 0;
            case "<" -> a < b ? 1 : 0;
            case "<=" -> a <= b ? 1 : 0;
            case ">" -> a > b ? 1 : 0;
            default -> a >= b ? 1 : 0;
        };
    }

    // Constant folding and propagation inside each block. Returns how many things it changed.
    static int foldConstants(Ir.IrFun fn) {
        int[] changes = {0};
        for (Ir.Block b : fn.blocks) {
            Map<String, Integer> known = new HashMap<>();
            java.util.function.UnaryOperator<Ir.Opnd> sub = o -> {
                if (o instanceof Ir.Vr v && known.containsKey(v.name())) { changes[0]++; return new Ir.K(known.get(v.name())); }
                return o;
            };
            b.ins.replaceAll(i -> {
                Ir.Ins j = switch (i) {
                    case Ir.Copy c -> new Ir.Copy(c.dst(), sub.apply(c.src()));
                    case Ir.BinI bi -> {
                        Ir.Opnd a = sub.apply(bi.a()), c = sub.apply(bi.b());
                        Integer v = a instanceof Ir.K x && c instanceof Ir.K y ? eval(bi.op(), x.value(), y.value()) : null;
                        if (v != null) { changes[0]++; yield new Ir.Copy(bi.dst(), new Ir.K(v)); }
                        yield new Ir.BinI(bi.dst(), bi.op(), a, c);
                    }
                    case Ir.UnI u -> {
                        Ir.Opnd a = sub.apply(u.a());
                        if (a instanceof Ir.K k) { changes[0]++; yield new Ir.Copy(u.dst(), new Ir.K(u.op().equals("-") ? -k.value() : 1 - k.value())); }
                        yield new Ir.UnI(u.dst(), u.op(), a);
                    }
                    case Ir.CallI c -> new Ir.CallI(c.dst(), c.fn(), c.args().stream().map(sub).toList());
                    case Ir.PrintI p -> new Ir.PrintI(sub.apply(p.a()), p.bool());
                };
                String d = Ir.def(j);
                if (d != null) {
                    if (j instanceof Ir.Copy c && c.src() instanceof Ir.K k) known.put(d, k.value()); else known.remove(d);
                }
                return j;
            });
            switch (b.term) {
                case Ir.Branch br -> {
                    Ir.Opnd c = sub.apply(br.cond());
                    if (c instanceof Ir.K k) { changes[0]++; b.term = new Ir.Jump(k.value() != 0 ? br.t() : br.f()); }  // a constant condition picks one edge
                    else b.term = new Ir.Branch(c, br.t(), br.f());
                }
                case Ir.Ret r -> b.term = new Ir.Ret(sub.apply(r.value()));
                default -> {}
            }
        }
        return changes[0];
    }

    static int removeUnreachable(Ir.IrFun fn) {
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> work = new ArrayDeque<>(List.of("entry"));
        while (!work.isEmpty()) { String l = work.removeLast(); if (seen.add(l)) work.addAll(fn.succ(fn.block(l))); }
        int before = fn.blocks.size();
        fn.blocks.removeIf(b -> !seen.contains(b.label));
        return before - fn.blocks.size();
    }

    // A block whose only predecessor jumps straight to it can be glued onto that predecessor.
    static int mergeBlocks(Ir.IrFun fn) {
        int merged = 0;
        while (true) {
            Map<String, Integer> preds = new HashMap<>();
            for (Ir.Block b : fn.blocks) for (String s : fn.succ(b)) preds.merge(s, 1, Integer::sum);
            Ir.Block found = null;
            for (Ir.Block b : fn.blocks)
                if (b.term instanceof Ir.Jump j && !j.to().equals("entry") && !j.to().equals(b.label) && preds.getOrDefault(j.to(), 0) == 1) { found = b; break; }
            if (found == null) return merged;
            Ir.Block c = fn.block(((Ir.Jump) found.term).to());
            found.ins.addAll(c.ins);
            found.term = c.term;
            fn.blocks.remove(c);
            merged++;
        }
    }

    // Liveness: a backward dataflow analysis, iterated until nothing changes.
    //   liveOut(B) = union of liveIn(S) over successors S;   liveIn(B) = uses(B) + (liveOut(B) - defs(B))
    record Liveness(Map<String, Set<String>> liveIn, Map<String, Set<String>> liveOut, int rounds) {}

    static Liveness liveness(Ir.IrFun fn) {
        Map<String, Set<String>> liveIn = new HashMap<>(), liveOut = new HashMap<>();
        for (Ir.Block b : fn.blocks) { liveIn.put(b.label, new HashSet<>()); liveOut.put(b.label, new HashSet<>()); }
        int rounds = 0;
        boolean changed;
        do {
            rounds++;
            changed = false;
            for (Ir.Block b : fn.blocks.reversed()) {
                Set<String> out = new HashSet<>();
                for (String s : fn.succ(b)) out.addAll(liveIn.get(s));
                Set<String> live = new HashSet<>(out);
                Ir.addVars(live, Ir.uses(b.term));
                for (Ir.Ins i : b.ins.reversed()) {                           // walk the block backwards
                    String d = Ir.def(i);
                    if (d != null) live.remove(d);
                    Ir.addVars(live, Ir.uses(i));
                }
                if (!out.equals(liveOut.get(b.label)) || !live.equals(liveIn.get(b.label))) changed = true;
                liveOut.put(b.label, out);
                liveIn.put(b.label, live);
            }
        } while (changed);
        return new Liveness(liveIn, liveOut, rounds);
    }

    static boolean hasSideEffect(Ir.Ins i) {
        return i instanceof Ir.CallI || i instanceof Ir.PrintI
                || i instanceof Ir.BinI b && (b.op().equals("/") || b.op().equals("%"))
                   && !(b.b() instanceof Ir.K k && k.value() != 0);           // may throw
    }

    // Dead code elimination: drop an instruction whose result is never read, unless it does something else too.
    static int eliminateDeadCode(Ir.IrFun fn) {
        int removed = 0;
        while (true) {
            Liveness lv = liveness(fn);
            int changed = 0;
            for (Ir.Block b : fn.blocks) {
                Set<String> live = new HashSet<>(lv.liveOut().get(b.label));
                Ir.addVars(live, Ir.uses(b.term));
                Deque<Ir.Ins> keep = new ArrayDeque<>();
                for (Ir.Ins i : b.ins.reversed()) {
                    String d = Ir.def(i);
                    if (d != null && !live.contains(d) && !hasSideEffect(i)) { changed++; continue; }
                    if (d != null) live.remove(d);
                    Ir.addVars(live, Ir.uses(i));
                    keep.addFirst(i);
                }
                b.ins.clear();
                b.ins.addAll(keep);
            }
            if (changed == 0) return removed;
            removed += changed;
        }
    }

    static String optimise(Ir.IrFun fn) {
        int before = fn.size(), folded = 0, unreachable = 0, merged = 0, f, u, m;
        do {
            f = foldConstants(fn); u = removeUnreachable(fn); m = mergeBlocks(fn);
            folded += f; unreachable += u; merged += m;
        } while (f + u + m > 0);
        int dead = eliminateDeadCode(fn);
        return fn.name + ": " + before + " -> " + fn.size() + " lines (" + folded + " constants folded or propagated, "
                + unreachable + " unreachable blocks, " + merged + " merges, " + dead + " dead instructions)";
    }
}
