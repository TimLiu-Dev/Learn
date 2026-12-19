import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Qbf {
    // A quantified formula ∃x1 ∀x2 ∃x3 … φ, with φ in CNF (literals +v / -v).
    // Odd-numbered variables are "there exists" (Alice's moves), even ones "for all" (Bob's replies).
    final int vars;
    final List<int[]> clauses;
    long calls = 0;
    int deepest = 0;

    Qbf(int vars, List<int[]> clauses) { this.vars = vars; this.clauses = clauses; }

    boolean eval(boolean[] value, int v, int depth) {
        calls++;
        deepest = Math.max(deepest, depth);
        if (v > vars) {
            for (int[] c : clauses) {
                boolean ok = false;
                for (int l : c) ok |= (l > 0) == value[Math.abs(l)];
                if (!ok) return false;
            }
            return true;
        }
        value[v] = false;
        boolean r0 = eval(value, v + 1, depth + 1);                     // try both
        value[v] = true;
        boolean r1 = eval(value, v + 1, depth + 1);
        return v % 2 == 1 ? r0 || r1 : r0 && r1;
    }

    public static void main(String[] args) {
        Random rnd = new Random(38);
        System.out.println("vars   calls (time)   deepest call (space)   Alice wins?");
        for (int n : new int[] {4, 8, 12, 16, 20}) {
            List<int[]> clauses = new ArrayList<>();
            for (int c = 0; c < n; c++) {
                int[] cl = new int[3];
                for (int p = 0; p < 3; p++) cl[p] = (1 + rnd.nextInt(n)) * (rnd.nextBoolean() ? 1 : -1);
                clauses.add(cl);
            }
            Qbf q = new Qbf(n, clauses);
            boolean wins = q.eval(new boolean[n + 1], 1, 1);
            System.out.println(String.format("%4d %14d %22d   %s", n, q.calls, q.deepest, wins));
        }
    }
}
