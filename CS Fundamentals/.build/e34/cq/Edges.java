import java.util.List;

public class Edges {
    public static void main(String[] args) {
        // (x1 ∨ x2 ∨ x3) ∧ (¬x1 ∨ ¬x2 ∨ x3) ∧ (¬x3 ∨ x1 ∨ x2)
        List<int[]> clauses = List.of(new int[] {1, 2, 3}, new int[] {-1, -2, 3}, new int[] {-3, 1, 2});
        int edges = 0;
        for (int a = 0; a < 9; a++)
            for (int b = a + 1; b < 9; b++) {
                int la = clauses.get(a / 3)[a % 3], lb = clauses.get(b / 3)[b % 3];
                if (a / 3 == b / 3 || la == -lb) edges++;
            }
        System.out.println(edges);
    }
}
