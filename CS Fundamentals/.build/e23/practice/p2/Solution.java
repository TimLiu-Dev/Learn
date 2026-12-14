import java.util.*;

public class Practice {
    // A run is {value, count}.
    static List<int[]> rle(int[] values) {
        List<int[]> runs = new ArrayList<>();
        int i = 0;
        while (i < values.length) {
            int j = i;
            while (j < values.length && values[j] == values[i]) j++;
            runs.add(new int[] {values[i], j - i});
            i = j;
        }
        return runs;
    }

    static int[] unrle(List<int[]> runs) {
        int n = 0;
        for (int[] r : runs) n += r[1];
        int[] out = new int[n];
        int k = 0;
        for (int[] r : runs) for (int c = 0; c < r[1]; c++) out[k++] = r[0];
        return out;
    }

    static int bitsNeeded(long max) { return 64 - Long.numberOfLeadingZeros(max); }

    // Returns {min, bits}.
    static long[] frameOfReference(long[] values) {
        long min = Arrays.stream(values).min().getAsLong(), max = Arrays.stream(values).max().getAsLong();
        return new long[] {min, bitsNeeded(max - min)};
    }

    static long packedBytes(long[] values) {
        long bits = frameOfReference(values)[1];
        return 8 + 1 + (values.length * bits + 7) / 8;
    }

    // CHECKS
    public static void main(String[] args) {
        check("runs of equal neighbours", "[[1, 2], [2, 3], [1, 1]] []",
            () -> show(rle(new int[] {1, 1, 2, 2, 2, 1})) + " " + show(rle(new int[] {})));
        check("unrle undoes rle", "[3, 3, 3, 0, 7, 7, 3]", () -> Arrays.toString(unrle(rle(new int[] {3, 3, 3, 0, 7, 7, 3}))));
        check("sorting turns many runs into few", "8 3", () -> {
            int[] column = {2, 0, 1, 0, 2, 1, 0, 2};
            int[] sorted = column.clone();
            Arrays.sort(sorted);
            return rle(column).size() + " " + rle(sorted).size();
        });
        check("bit widths at the edges", List.of(0, 1, 2, 8, 9, 17),
            () -> List.of(bitsNeeded(0), bitsNeeded(1), bitsNeeded(3), bitsNeeded(255), bitsNeeded(256), bitsNeeded(100_000)));
        check("frame of reference stores offsets from the block minimum", "1000/4 42/0", () -> {
            long[] a = frameOfReference(new long[] {1000, 1003, 1015, 1007}), b = frameOfReference(new long[] {42, 42, 42});
            return a[0] + "/" + a[1] + " " + b[0] + "/" + b[1];
        });
        check("packed size counts the header and rounds up", List.of(11L, 9L, 10L),
            () -> List.of(packedBytes(new long[] {1000, 1003, 1015, 1007}), packedBytes(new long[] {42, 42, 42}), packedBytes(new long[] {5, 6, 5})));
    }

    static String show(List<int[]> runs) {
        StringJoiner j = new StringJoiner(", ", "[", "]");
        for (int[] r : runs) j.add(Arrays.toString(r));
        return j.toString();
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
