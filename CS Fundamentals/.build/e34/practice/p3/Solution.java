import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

public class Practice {
    // Make literal `lit` true: drop the clauses it satisfies, and delete -lit from the rest.
    static List<List<Integer>> simplify(List<List<Integer>> clauses, int lit) {
        List<List<Integer>> out = new ArrayList<>();
        for (List<Integer> c : clauses) {
            if (c.contains(lit)) continue;
            List<Integer> rest = new ArrayList<>(c);
            rest.removeIf(x -> x == -lit);
            out.add(rest);
        }
        return out;
    }

    // The literals set true on the way to a solution, or null if there is none.
    static List<Integer> dpll(List<List<Integer>> clauses) {
        if (clauses.isEmpty()) return new ArrayList<>();                    // every clause satisfied
        for (List<Integer> c : clauses) if (c.isEmpty()) return null;        // a clause with no way left to be true
        for (List<Integer> c : clauses)
            if (c.size() == 1) return prepend(c.get(0), dpll(simplify(clauses, c.get(0))));   // forced: no branch
        int lit = clauses.get(0).get(0);
        List<Integer> r = prepend(lit, dpll(simplify(clauses, lit)));
        return r != null ? r : prepend(-lit, dpll(simplify(clauses, -lit)));
    }

    static List<Integer> prepend(int lit, List<Integer> rest) {
        if (rest == null) return null;
        List<Integer> out = new ArrayList<>();
        out.add(lit);
        out.addAll(rest);
        return out;
    }

    // CHECKS
    static List<List<Integer>> f(int[]... clauses) {
        List<List<Integer>> out = new ArrayList<>();
        for (int[] c : clauses) { List<Integer> l = new ArrayList<>(); for (int x : c) l.add(x); out.add(l); }
        return out;
    }

    static boolean bruteForce(List<List<Integer>> clauses, int vars) {
        for (int m = 0; m < (1 << vars); m++) {
            boolean all = true;
            for (List<Integer> c : clauses) {
                boolean ok = false;
                for (int l : c) ok |= (l > 0) == ((m >> (Math.abs(l) - 1) & 1) == 1);
                all &= ok;
            }
            if (all) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        check("simple cases", "[] null null", () -> dpll(f()) + " " + dpll(f(new int[] {})) + " " + dpll(f(new int[] {1}, new int[] {-1})));
        check("unit clauses are forced", "[1, 2, 3, 4]", () -> String.valueOf(dpll(f(new int[] {-1, 2}, new int[] {-2, 3}, new int[] {-3, 4}, new int[] {1}))));
        check("it backtracks when the first guess fails", "x1 false", () -> {
            List<Integer> r = dpll(f(new int[] {1, 2}, new int[] {-1, 3}, new int[] {-1, -3}, new int[] {-2, 4}));
            return r == null ? "null" : r.contains(1) ? "x1 true" : "x1 false";
        });
        check("agrees with brute force, and its answers satisfy the formula", "ok", () -> {
            Random rnd = new Random(5);
            for (int t = 0; t < 300; t++) {
                List<List<Integer>> cl = new ArrayList<>();
                for (int c = 0; c < 14; c++) { List<Integer> l = new ArrayList<>(); for (int p = 0; p < 3; p++) l.add((1 + rnd.nextInt(6)) * (rnd.nextBoolean() ? 1 : -1)); cl.add(l); }
                List<Integer> r = dpll(cl);
                if (bruteForce(cl, 6) != (r != null)) return "formula " + t + ": wrong answer";
                if (r != null) {
                    Set<Integer> tr = new HashSet<>(r);
                    for (int x : tr) if (tr.contains(-x)) return "formula " + t + ": both " + x + " and " + -x;
                    for (List<Integer> c : cl) { boolean ok = false; for (int x : c) ok |= tr.contains(x); if (!ok) return "formula " + t + ": clause " + c + " unsatisfied"; }
                }
            }
            return "ok";
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
