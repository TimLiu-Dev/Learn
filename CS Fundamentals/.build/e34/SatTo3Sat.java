import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;

public class SatTo3Sat {
    // SAT -> 3-SAT. Literals are +v / -v. Short clauses repeat a literal; a long clause
    // (l1 ∨ … ∨ lk) becomes (l1 ∨ l2 ∨ y1) ∧ (¬y1 ∨ l3 ∨ y2) ∧ … ∧ (¬y(k-3) ∨ l(k-1) ∨ lk) with fresh y's.
    record Result(List<int[]> clauses, int vars) {}

    static Result toThreeSat(List<int[]> clauses, int vars) {
        List<int[]> out = new ArrayList<>();
        int next = vars;                                     // fresh variables are numbered after the old ones
        for (int[] c : clauses) {
            switch (c.length) {
                case 1 -> out.add(new int[] {c[0], c[0], c[0]});
                case 2 -> out.add(new int[] {c[0], c[1], c[1]});
                case 3 -> out.add(c);
                default -> {
                    out.add(new int[] {c[0], c[1], ++next});
                    for (int i = 2; i < c.length - 2; i++) { out.add(new int[] {-next, c[i], next + 1}); next++; }
                    out.add(new int[] {-next, c[c.length - 2], c[c.length - 1]});
                }
            }
        }
        return new Result(out, next);
    }

    static boolean satisfies(List<int[]> clauses, boolean[] value) {
        for (int[] c : clauses) {
            boolean ok = false;
            for (int l : c) ok |= (l > 0) == value[Math.abs(l)];
            if (!ok) return false;
        }
        return true;
    }

    static boolean[] firstSolution(List<int[]> clauses, int vars) {
        for (int m = 0; m < (1 << vars); m++) {
            boolean[] value = new boolean[vars + 1];
            for (int v = 1; v <= vars; v++) value[v] = (m >> (v - 1) & 1) == 1;
            if (satisfies(clauses, value)) return value;
        }
        return null;
    }

    static String name(int v, int n) {
        if (Math.abs(v) <= n) return v > 0 ? "x" + v : "¬x" + -v;
        return v > 0 ? "y" + (v - n) : "¬y" + (-v - n);
    }

    static String show(List<int[]> cs, int n) {
        StringJoiner all = new StringJoiner(" ∧ ");
        for (int[] c : cs) {
            StringJoiner one = new StringJoiner(" ∨ ", "(", ")");
            for (int l : c) one.add(name(l, n));
            all.add(one.toString());
        }
        return all.toString();
    }

    public static void main(String[] args) {
        for (int[] c : List.of(new int[] {1, -2, 3, 4, -5}, new int[] {2}))
            System.out.println(show(List.of(c), 5) + "  becomes  " + show(toThreeSat(List.of(c), 5).clauses(), 5));
        Random rnd = new Random(37);
        int sat = 0, agree = 0, restricts = 0;
        for (int t = 0; t < 200; t++) {
            List<int[]> clauses = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                int[] c = new int[1 + rnd.nextInt(5)];
                for (int p = 0; p < c.length; p++) c[p] = (1 + rnd.nextInt(5)) * (rnd.nextBoolean() ? 1 : -1);
                clauses.add(c);
            }
            Result three = toThreeSat(clauses, 5);
            boolean[] before = firstSolution(clauses, 5);
            boolean[] after = firstSolution(three.clauses(), three.vars());
            if (before != null) sat++;
            if ((before != null) == (after != null)) agree++;
            if (after != null && satisfies(clauses, Arrays.copyOf(after, 6))) restricts++;   // drop the y's, keep x1..x5
        }
        System.out.println("200 random formulas, 5 variables, 6 clauses of length 1-5:");
        System.out.println("  satisfiable: " + sat + "; same answer after the reduction: " + agree + " of 200");
        System.out.println("  3-SAT solutions that still satisfy the original once the y's are dropped: " + restricts + " of " + sat);
    }
}
