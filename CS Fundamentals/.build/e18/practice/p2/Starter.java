import java.util.Objects;

public class Practice {
    static int laneCount(int vectorBits, int elementBits) {
        throw new UnsupportedOperationException("TODO: elements per vector");
    }

    static int loopBound(int length, int lanes) {
        throw new UnsupportedOperationException("TODO: largest multiple of lanes <= length");
    }

    static float sequentialSum(float[] a) {
        float sum = 0f;
        for (float x : a) sum += x;
        return sum;
    }

    static float vectorSum(float[] a, int lanes) {
        float[] acc = new float[lanes];      // one running sum per lane
        throw new UnsupportedOperationException("TODO: vector part into acc, reduce the lanes in order, then the tail");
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
