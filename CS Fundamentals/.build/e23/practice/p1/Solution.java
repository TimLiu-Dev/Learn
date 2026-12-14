import java.util.*;

public class Practice {
    record Sale(String country, String type, long amount) {}

    record Columns(int[] country, int[] type, long[] amount, List<String> countries, List<String> types) {}

    static Columns toColumns(List<Sale> rows) {
        Map<String, Integer> countries = new LinkedHashMap<>(), types = new LinkedHashMap<>();
        int[] country = new int[rows.size()], type = new int[rows.size()];
        long[] amount = new long[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            Sale s = rows.get(i);
            country[i] = countries.computeIfAbsent(s.country(), k -> countries.size());
            type[i] = types.computeIfAbsent(s.type(), k -> types.size());
            amount[i] = s.amount();
        }
        return new Columns(country, type, amount, new ArrayList<>(countries.keySet()), new ArrayList<>(types.keySet()));
    }

    static int[] select(int[] col, int code) {
        int[] out = new int[col.length];
        int k = 0;
        for (int i = 0; i < col.length; i++) if (col[i] == code) out[k++] = i;
        return Arrays.copyOf(out, k);
    }

    static int[] refine(int[] col, int[] positions, int code) {
        int[] out = new int[positions.length];
        int k = 0;
        for (int p : positions) if (col[p] == code) out[k++] = p;
        return Arrays.copyOf(out, k);
    }

    static long sumWhere(Columns c, String country, String type) {
        int cc = c.countries().indexOf(country), tc = c.types().indexOf(type);
        if (cc < 0 || tc < 0) return 0;                                  // never seen: nothing can match
        long s = 0;
        for (int p : refine(c.type(), select(c.country(), cc), tc)) s += c.amount()[p];
        return s;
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
