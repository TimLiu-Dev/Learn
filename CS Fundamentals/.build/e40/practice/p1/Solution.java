import java.util.Arrays;
import java.util.Objects;

public class Practice {
    // m is a 4x4 matrix stored row by row: entry (r, c) is m[4 * r + c].
    static double[] transform(double[] m, double[] v) {
        double[] out = new double[4];
        for (int r = 0; r < 4; r++)
            for (int k = 0; k < 4; k++) out[r] += m[4 * r + k] * v[k];
        return out;
    }

    static double[] translate(double x, double y, double z) {
        return new double[] {1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1};
    }

    // Clip space -> pixel {x, y}. null if the point is behind the camera (w <= 0).
    static double[] toPixel(double[] clip, int width, int height) {
        double w = clip[3];
        if (w <= 0) return null;
        double nx = clip[0] / w, ny = clip[1] / w;                  // the perspective divide
        return new double[] {(nx + 1) / 2 * width, (1 - ny) / 2 * height};   // flip y: screen rows go down
    }

    // CHECKS
    public static void main(String[] args) {
        double[] id = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
        check("the identity leaves a vector alone", "[1.0, 2.0, 3.0, 1.0]", () -> Arrays.toString(transform(id, new double[] {1, 2, 3, 1})));
        check("translate moves a point", "[11.0, 0.0, 3.5, 1.0]", () -> Arrays.toString(transform(translate(10, -2, 0.5), new double[] {1, 2, 3, 1})));
        check("translate leaves a direction alone", "[1.0, 2.0, 3.0, 0.0]", () -> Arrays.toString(transform(translate(10, -2, 0.5), new double[] {1, 2, 3, 0})));
        check("centre of clip space is the centre of the screen", "[160.0, 120.0]", () -> Arrays.toString(toPixel(new double[] {0, 0, 0, 1}, 320, 240)));
        check("top right (y = +1 is the top row)", "[320.0, 0.0]", () -> Arrays.toString(toPixel(new double[] {1, 1, 0, 1}, 320, 240)));
        check("dividing by w makes farther points closer to the centre", "[240.0, 120.0]", () -> Arrays.toString(toPixel(new double[] {2, 0, 0, 4}, 320, 240)));
        check("a point behind the camera has no pixel", "null null", () -> toPixel(new double[] {0.5, 0.5, 0, -2}, 320, 240) + " " + toPixel(new double[] {0.5, 0.5, 0, 0}, 320, 240));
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
