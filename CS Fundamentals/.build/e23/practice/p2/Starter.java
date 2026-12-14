import java.util.*;

public class Practice {
    // A run is {value, count}.
    static List<int[]> rle(int[] values) {
        throw new UnsupportedOperationException("TODO: {value, run length} pairs");
    }

    static int[] unrle(List<int[]> runs) {
        throw new UnsupportedOperationException("TODO: expand the runs back into the column");
    }

    static int bitsNeeded(long max) {
        throw new UnsupportedOperationException("TODO: 0 -> 0, 1 -> 1, 255 -> 8, 256 -> 9");
    }

    // Returns {min, bits}.
    static long[] frameOfReference(long[] values) {
        throw new UnsupportedOperationException("TODO: {min, bits needed for max - min}");
    }

    static long packedBytes(long[] values) {
        throw new UnsupportedOperationException("TODO: 8 + 1 + offsets at that width, rounded up to bytes");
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
