import java.util.Objects;

public class Practice {
    // Positive on one side of the line a -> b, negative on the other, 0 exactly on it.
    static double edge(double ax, double ay, double bx, double by, double px, double py) {
        throw new UnsupportedOperationException("TODO: (px - ax) * (by - ay) - (py - ay) * (bx - ax)");
    }

    // For a triangle with positive area, true if a -> b is a top or a left edge.
    static boolean isTopLeft(double ax, double ay, double bx, double by) { return by > ay || (by == ay && bx < ax); }

    // t = x0, y0, x1, y1, x2, y2 (either winding). Is the centre of pixel (x, y) inside?
    static boolean covers(double[] t, int x, int y) {
        throw new UnsupportedOperationException("TODO: three edge tests; on an edge, only top-left edges count");
    }

    // CHECKS
    static String counts(int w, int h, double[]... tris) {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            if (y > 0) sb.append('/');
            for (int x = 0; x < w; x++) { int c = 0; for (double[] t : tris) if (covers(t, x, y)) c++; sb.append(c); }
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        check("edge is positive, negative or zero", "4.0 -4.0 0.0", () -> edge(0, 0, 0, 4, 1, 2) + " " + edge(0, 0, 0, 4, -1, 2) + " " + edge(0, 0, 4, 4, 2, 2));
        double[] a = {0, 0, 8, 0, 0, 8}, b = {0, 0, 0, 8, 8, 0};
        check("inside and outside, in either winding", "true true false false", () -> covers(a, 1, 1) + " " + covers(b, 1, 1) + " " + covers(a, 6, 6) + " " + covers(b, 6, 6));
        check("a square cut along its diagonal draws every pixel exactly once", "1111/1111/1111/1111",
            () -> counts(4, 4, new double[] {0, 0, 4, 0, 4, 4}, new double[] {0, 0, 4, 4, 0, 4}));
        check("the same with the other winding", "1111/1111/1111/1111",
            () -> counts(4, 4, new double[] {0, 0, 4, 4, 4, 0}, new double[] {0, 0, 4, 4, 0, 4}));
        check("a shared horizontal edge through pixel centres is drawn exactly once", "11111111",
            () -> counts(8, 5, new double[] {0, 2.5, 8, 2.5, 4, -6}, new double[] {0, 2.5, 8, 2.5, 4, 11}).split("/")[2]);
        check("a flat triangle covers nothing", "000/000/000", () -> counts(3, 3, new double[] {0, 0, 1.5, 1.5, 3, 3}));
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
