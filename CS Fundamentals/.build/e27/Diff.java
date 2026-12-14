// Differential testing at scale: the tree-walking interpreter is the oracle for the optimised compiler.
// A mismatch is shrunk twice: by delta debugging on the text, and by shrinking the tree.
import java.util.*;
import java.util.function.Predicate;

public class Diff {
    // Print a tree as Calc source, fully parenthesised so the text means exactly this tree.
    static String src(Expr e) {
        return switch (e) {
            case Expr.Num n -> Integer.toString(n.value());
            case Expr.Var v -> v.name();
            case Expr.Neg n -> "(-" + src(n.operand()) + ")";
            case Expr.Bin b -> "(" + src(b.left()) + " " + b.at().text() + " " + src(b.right()) + ")";
        };
    }

    static final T[] OPS = { T.PLUS, T.MINUS, T.STAR, T.SLASH, T.PERCENT };
    static final String[] SYMS = { "+", "-", "*", "/", "%" };
    static Token tok(T type, String text) { return new Token(type, text, 1, 1); }

    // Random trees: numbers 0..9, five operators, unary minus. "^" only with a literal exponent 0..5.
    static Expr gen(Random rnd, int depth) {
        if (depth == 0 || rnd.nextInt(4) == 0) return new Expr.Num(rnd.nextInt(10));
        if (rnd.nextInt(8) == 0) return new Expr.Neg(gen(rnd, depth - 1), tok(T.MINUS, "-"));
        if (rnd.nextInt(8) == 0) return new Expr.Bin(T.CARET, gen(rnd, depth - 1), new Expr.Num(rnd.nextInt(6)), tok(T.CARET, "^"));
        int i = rnd.nextInt(OPS.length);
        Expr l = gen(rnd, depth - 1);
        return new Expr.Bin(OPS[i], l, gen(rnd, depth - 1), tok(OPS[i], SYMS[i]));
    }

    static boolean mismatch(String s) { return !Fold.interpreted(s).equals(Fold.compiled(s)); }

    // Smaller trees first: a child in place of its parent, then smaller numbers, then shrink inside.
    static List<Expr> candidates(Expr e) {
        List<Expr> out = new ArrayList<>();
        switch (e) {
            case Expr.Num n -> { for (int v : new LinkedHashSet<>(List.of(0, 1, n.value() / 2))) if (v < n.value()) out.add(new Expr.Num(v)); }
            case Expr.Var v -> { }
            case Expr.Neg n -> { out.add(n.operand()); for (Expr c : candidates(n.operand())) out.add(new Expr.Neg(c, n.at())); }
            case Expr.Bin b -> {
                out.add(b.left()); out.add(b.right());
                for (Expr c : candidates(b.left())) out.add(new Expr.Bin(b.op(), c, b.right(), b.at()));
                for (Expr c : candidates(b.right())) out.add(new Expr.Bin(b.op(), b.left(), c, b.at()));
            }
        }
        return out;
    }

    static int tests;
    static Expr shrink(Expr e, Predicate<Expr> fails) {
        tests = 0;
        outer:
        while (true) {
            for (Expr c : candidates(e)) { tests++; if (fails.test(c)) { e = c; continue outer; } }
            return e;
        }
    }

    // Delta debugging on characters, as in Part 1.
    static String ddmin(String input, Predicate<String> fails) {
        String s = input; int n = 2; tests = 0;
        while (s.length() >= 2) {
            int chunk = (s.length() + n - 1) / n;
            boolean reduced = false;
            for (int start = 0; start < s.length(); start += chunk) {
                String candidate = s.substring(0, start) + s.substring(Math.min(s.length(), start + chunk));
                tests++;
                if (fails.test(candidate)) { s = candidate; n = Math.max(n - 1, 2); reduced = true; break; }
            }
            if (!reduced) { if (chunk == 1) break; n = Math.min(n * 2, s.length()); }
        }
        return s;
    }

    public static void main(String[] args) {
        for (boolean zeroRule : new boolean[] { false, true }) {
            Fold.zeroRule = zeroRule;
            Random rnd = new Random(27);
            List<String> bad = new ArrayList<>();
            for (int i = 0; i < 10_000; i++) { String s = src(gen(rnd, 4)); if (mismatch(s)) bad.add(s); }
            System.out.println("zero rule " + (zeroRule ? "on " : "off") + ": 10000 random programs, " + bad.size() + " mismatches");
            if (bad.isEmpty()) continue;
            String first = bad.get(0);
            System.out.println("  first:  " + first);
            System.out.println("          interpreted " + Fold.interpreted(first) + ", compiled " + Fold.compiled(first));
            String text = ddmin(first, Diff::mismatch);
            System.out.println("  ddmin on the text, " + tests + " runs:   " + text);
            Expr tree = shrink(Parser.parse(first).result(), t -> mismatch(src(t)));
            System.out.println("  shrinking the tree, " + tests + " runs: " + src(tree) + "  ->  " + Fold.interpreted(src(tree)) + " vs " + Fold.compiled(src(tree)));
        }
    }
}
