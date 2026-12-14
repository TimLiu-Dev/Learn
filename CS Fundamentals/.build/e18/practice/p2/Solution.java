import java.util.Objects;

public class Practice {
    static int laneCount(int vectorBits, int elementBits) {
        return vectorBits / elementBits;
    }

    static int loopBound(int length, int lanes) {
        return length - length % lanes;
    }

    static float sequentialSum(float[] a) {
        float sum = 0f;
        for (float x : a) sum += x;
        return sum;
    }

    static float vectorSum(float[] a, int lanes) {
        float[] acc = new float[lanes];      // one running sum per lane
        int bound = loopBound(a.length, lanes);
        int i = 0;
        for (; i < bound; i += lanes) {      // one "vector add" per step: every lane at once
            for (int lane = 0; lane < lanes; lane++) acc[lane] += a[i + lane];
        }
        float sum = 0f;
        for (int lane = 0; lane < lanes; lane++) sum += acc[lane];   // reduceLanes(ADD)
        for (; i < a.length; i++) sum += a[i];                       // the tail
        return sum;
    }

    // CHECKS
    public static void main(String[] args) {
        check("128-bit NEON holds 4 floats", 4, () -> laneCount(128, 32));
        check("512-bit AVX-512 holds 64 bytes", 64, () -> laneCount(512, 8));
        check("loopBound(10, 4)", 8, () -> loopBound(10, 4));
        check("loopBound(3, 4): no vector steps", 0, () -> loopBound(3, 4));
        check("vector sum of 1..10 with 4 lanes", 55f, () -> {
            float[] a = new float[10];
            for (int i = 0; i < 10; i++) a[i] = i + 1;
            return vectorSum(a, 4);
        });
        check("all tail", 6f, () -> vectorSum(new float[] {1f, 2f, 3f}, 4));
        check("sequential float sum rounds", 1f, () -> sequentialSum(new float[] {1e8f, 1f, -1e8f, 1f}));
        check("two lanes give a different float answer", 2f, () -> vectorSum(new float[] {1e8f, 1f, -1e8f, 1f}, 2));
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
