// Segment tree: any associative operation (min, max, sum) over a range, with point updates.
// Leaves live at t[n .. 2n-1]; node i combines its children 2i and 2i + 1. Both operations are O(log n).
import java.util.*;
import java.util.function.LongBinaryOperator;

public class SegTree {
    private final int n;
    private final long identity;
    private final LongBinaryOperator op;
    final long[] t;

    SegTree(long[] values, long identity, LongBinaryOperator op) {
        this.n = values.length; this.identity = identity; this.op = op;
        t = new long[2 * n];
        System.arraycopy(values, 0, t, n, n);                // leaves
        for (int i = n - 1; i >= 1; i--) t[i] = op.applyAsLong(t[2 * i], t[2 * i + 1]);   // parents, bottom-up
    }
    void set(int index, long value) {
        int i = index + n;
        t[i] = value;
        while (i > 1) { i /= 2; t[i] = op.applyAsLong(t[2 * i], t[2 * i + 1]); }   // fix the path to the root
    }
    long query(int from, int to) {                           // op over [from, to)
        long res = identity;
        for (int l = from + n, r = to + n; l < r; l /= 2, r /= 2) {   // climb one level per step
            if ((l & 1) == 1) res = op.applyAsLong(res, t[l++]);    // l is a right child: take it, step right
            if ((r & 1) == 1) res = op.applyAsLong(res, t[--r]);    // r is a right child: take its left sibling
        }
        return res;
    }

    static String tree(SegTree s) { return Arrays.toString(Arrays.copyOfRange(s.t, 1, s.t.length)); }

    public static void main(String[] args) {
        long[] a = {5, 2, 8, 6, 1, 9, 3, 7};
        SegTree mins = new SegTree(a, Long.MAX_VALUE, Math::min);
        System.out.println("tree: " + tree(mins));           // t[1] is the root: the minimum of everything
        System.out.println("min [2, 6) = " + mins.query(2, 6));
        mins.set(4, 10);
        System.out.println("after a[4] = 10: min [2, 6) = " + mins.query(2, 6) + ", tree: " + tree(mins));

        Random rnd = new Random(20);
        record Op(String name, long id, LongBinaryOperator f) {}
        for (Op o : List.of(new Op("min", Long.MAX_VALUE, Math::min), new Op("sum", 0L, Long::sum))) {
            for (int trial = 0; trial < 200; trial++) {
                int n = rnd.nextInt(1, 40);
                long[] arr = new long[n];
                for (int k = 0; k < n; k++) arr[k] = rnd.nextLong(-50, 51);
                SegTree st = new SegTree(arr, o.id(), o.f());
                for (int step = 0; step < 200; step++) {
                    if (rnd.nextBoolean()) {
                        int k = rnd.nextInt(n); long v = rnd.nextLong(-50, 51);
                        st.set(k, v); arr[k] = v;
                    } else {
                        int from = rnd.nextInt(0, n + 1), to = rnd.nextInt(from, n + 1);
                        long expected = o.id();
                        for (int k = from; k < to; k++) expected = o.f().applyAsLong(expected, arr[k]);
                        if (st.query(from, to) != expected) throw new AssertionError(o.name() + " [" + from + ", " + to + ")");
                    }
                }
            }
            System.out.println(o.name() + ": 40,000 random updates and queries agree with a plain array");
        }
    }
}
