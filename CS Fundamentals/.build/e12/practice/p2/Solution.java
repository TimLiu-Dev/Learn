import java.util.*;

public class Practice {
    static int signature(double[] v, List<double[]> planes) {
        int sig = 0;
        for (int i = 0; i < planes.size(); i++) {
            double d = 0;
            for (int j = 0; j < v.length; j++) d += planes.get(i)[j] * v[j];
            if (d >= 0) sig |= 1 << i;                          // the side of hyperplane i
        }
        return sig;
    }

    static int hamming(int a, int b) { return Integer.bitCount(a ^ b); }   // xor marks the differing bits

    static double estimateAngle(int a, int b, int bits) { return (double) hamming(a, b) / bits * 180; }

    // CHECKS
    public static void main(String[] args) {
        List<double[]> planes = List.of(new double[] {1, 0}, new double[] {0, 1}, new double[] {1, 1});
        check("each plane sets one bit", 0b111, () -> signature(new double[] {2, 3}, planes));
        check("only plane 1 is on the positive side", 0b010, () -> signature(new double[] {-2, 1}, planes));
        check("a point exactly on a plane counts as positive", 0b111, () -> signature(new double[] {0, 1}, planes));
        check("hamming of equal signatures is 0", 0, () -> hamming(0b1011, 0b1011));
        check("hamming counts differing bits", 3, () -> hamming(0b1011, 0b0110));
        check("the estimate is the differing fraction of 180 degrees", 135.0, () -> estimateAngle(0b1011, 0b0110, 4));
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
