import java.util.*;

public class Practice {
    record Sale(String country, String type, long amount) {}

    record Columns(int[] country, int[] type, long[] amount, List<String> countries, List<String> types) {}

    static Columns toColumns(List<Sale> rows) {
        throw new UnsupportedOperationException("TODO: dictionary codes in first-seen order, plus the amount column");
    }

    static int[] select(int[] col, int code) {
        throw new UnsupportedOperationException("TODO: positions where col[i] == code");
    }

    static int[] refine(int[] col, int[] positions, int code) {
        throw new UnsupportedOperationException("TODO: the positions whose col value matches");
    }

    static long sumWhere(Columns c, String country, String type) {
        throw new UnsupportedOperationException("TODO: codes, select, refine, then sum amount");
    }

    // CHECKS
    static final List<Sale> ROWS = List.of(
        new Sale("NZ", "view", 0), new Sale("US", "purchase", 500), new Sale("NZ", "purchase", 120),
        new Sale("DE", "view", 0), new Sale("NZ", "purchase", 80), new Sale("US", "view", 0));

    public static void main(String[] args) {
        check("codes are given in first-seen order", "[NZ, US, DE] [0, 1, 0, 2, 0, 1] [0, 1, 1, 0, 1, 0] [0, 500, 120, 0, 80, 0]", () -> {
            Columns c = toColumns(ROWS);
            return c.countries() + " " + Arrays.toString(c.country()) + " " + Arrays.toString(c.type()) + " " + Arrays.toString(c.amount());
        });
        check("select returns ascending positions", "[0, 2, 4] []",
            () -> Arrays.toString(select(new int[] {0, 1, 0, 2, 0, 1}, 0)) + " " + Arrays.toString(select(new int[] {0, 1}, 7)));
        check("refine only looks at the positions it is given", "[2, 4]",
            () -> Arrays.toString(refine(new int[] {0, 1, 1, 0, 1, 0}, new int[] {0, 2, 4}, 1)));
        check("sumWhere adds amount only for rows matching both", List.of(200L, 500L),
            () -> List.of(sumWhere(toColumns(ROWS), "NZ", "purchase"), sumWhere(toColumns(ROWS), "US", "purchase")));
        check("a value that never occurs matches nothing", List.of(0L, 0L),
            () -> List.of(sumWhere(toColumns(ROWS), "FR", "purchase"), sumWhere(toColumns(ROWS), "NZ", "refund")));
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
