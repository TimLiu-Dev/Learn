import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Practice {
    // matchIndex: one slot per server (the leader included). logTerms.get(i - 1): the term of the leader's entry at index i.
    static int advanceCommit(int[] matchIndex, List<Integer> logTerms, int currentTerm, int commitIndex) {
        int[] sorted = matchIndex.clone();
        Arrays.sort(sorted);                                       // ascending
        int n = sorted[sorted.length - 1 - sorted.length / 2];     // the top size/2 + 1 all hold n or more
        return n > commitIndex && logTerms.get(n - 1) == currentTerm ? n : commitIndex;
    }

    // CHECKS
    public static void main(String[] args) {
        check("five servers - the highest index on three of them commits", 4,
            () -> advanceCommit(new int[] {5, 4, 4, 2, 1}, List.of(3, 3, 3, 3, 3), 3, 1));
        check("figure 8 (c) - an old-term entry on a majority is not committed", 1,
            () -> advanceCommit(new int[] {3, 2, 2, 1, 1}, List.of(1, 2, 4), 4, 1));
        check("figure 8 (e) - a current-term entry commits everything before it too", 3,
            () -> advanceCommit(new int[] {3, 3, 3, 1, 1}, List.of(1, 2, 4), 4, 1));
        check("four servers need three copies", 5,
            () -> advanceCommit(new int[] {7, 5, 3, 9}, List.of(2, 2, 2, 2, 2, 2, 2, 2, 2), 2, 0));
        check("the commit index never goes backwards", 6,
            () -> advanceCommit(new int[] {6, 3, 3, 0, 0}, List.of(1, 1, 1, 1, 1, 1), 1, 6));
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
