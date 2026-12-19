import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;

public class Raster {
    record P(double x, double y, double z) {}   // screen position (pixels, y down) and depth

    interface Plot { void at(int x, int y, double b0, double b1, double b2); }

    // Positive on one side of the line a -> b, negative on the other, 0 exactly on it.
    static double edge(P a, P b, double x, double y) { return (x - a.x()) * (b.y() - a.y()) - (y - a.y()) * (b.x() - a.x()); }

    // For a triangle with positive area, the edges that own the pixel centres lying exactly on them.
    static boolean topLeft(P a, P b) { return b.y() > a.y() || (b.y() == a.y() && b.x() < a.x()); }

    static boolean accept(double wt, P u, P v, double area, String rule) {
        return switch (rule) {
            case "naive" -> wt >= 0;
            case "strict" -> wt > 0;
            default -> wt > 0 || (wt == 0.0 && (area > 0 ? topLeft(u, v) : topLeft(v, u)));
        };
    }

    // Calls plot for every pixel whose centre is inside triangle abc, with barycentric weights for a, b, c.
    static void raster(P a, P b, P c, int w, int h, String rule, Plot plot) {
        double area = edge(a, b, c.x(), c.y());
        if (area == 0.0) return;                                      // a flat triangle covers nothing
        int x0 = Math.max(0, (int) Math.floor(Math.min(a.x(), Math.min(b.x(), c.x())))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(a.x(), Math.max(b.x(), c.x()))));
        int y0 = Math.max(0, (int) Math.floor(Math.min(a.y(), Math.min(b.y(), c.y())))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(a.y(), Math.max(b.y(), c.y()))));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            double px = x + 0.5, py = y + 0.5;                        // sample at the pixel centre
            double w0 = edge(b, c, px, py) / area, w1 = edge(c, a, px, py) / area, w2 = edge(a, b, px, py) / area;
            if (accept(w0, b, c, area, rule) && accept(w1, c, a, area, rule) && accept(w2, a, b, area, rule)) plot.at(x, y, w0, w1, w2);
        }
    }

    static final int W = 160, H = 120;
    static final P[] A = {new P(8, 12, 0.2), new P(152, 40, 0.8), new P(24, 112, 0.2)};     // near on the left
    static final P[] B = {new P(10, 60, 0.9), new P(150, 8, 0.1), new P(150, 114, 0.1)};    // near on the right
    static final double[][] COL_A = {{1, 0.2, 0.2}, {0.2, 1, 0.2}, {0.2, 0.3, 1}};
    static final int COL_B = (230 << 16) | (200 << 8) | 60;

    static int shadeA(double b0, double b1, double b2) {
        int[] c = new int[3];
        for (int k = 0; k < 3; k++) c[k] = (int) (255 * (b0 * COL_A[0][k] + b1 * COL_A[1][k] + b2 * COL_A[2][k]) + 0.5);
        return (c[0] << 16) | (c[1] << 8) | c[2];
    }

    static int[] render(boolean zTest, boolean aFirst) {
        int[] rgb = new int[W * H];
        Arrays.fill(rgb, 0x202428);
        double[] depth = new double[W * H];
        Arrays.fill(depth, Double.POSITIVE_INFINITY);                // the z-buffer: nearest depth so far
        for (int pass = 0; pass < 2; pass++) {
            boolean isA = (pass == 0) == aFirst;
            P[] t = isA ? A : B;
            raster(t[0], t[1], t[2], W, H, "top-left", (x, y, b0, b1, b2) -> {
                double z = b0 * t[0].z() + b1 * t[1].z() + b2 * t[2].z();
                int i = y * W + x;
                if (!zTest || z < depth[i]) { depth[i] = z; rgb[i] = isA ? shadeA(b0, b1, b2) : COL_B; }
            });
        }
        return rgb;
    }

    public static void main(String[] args) throws IOException {
        System.out.println("1. Shared edges: 4 triangles fanned around the centre of an 8 x 8 square");
        P m = new P(4, 4, 0);
        P[] corners = {new P(0, 0, 0), new P(8, 0, 0), new P(8, 8, 0), new P(0, 8, 0)};
        for (String rule : new String[] {"naive", "strict", "top-left"}) {
            int[] count = new int[64];
            for (int i = 0; i < 4; i++) raster(corners[i], corners[(i + 1) % 4], m, 8, 8, rule, (x, y, b0, b1, b2) -> count[8 * y + x]++);
            int once = 0, twice = 0, never = 0;
            for (int c : count) { if (c == 1) once++; if (c == 2) twice++; if (c == 0) never++; }
            System.out.println(String.format(Locale.ROOT, "%-8s: %d drawn once, %d drawn twice, %d never drawn", rule, once, twice, never));
        }

        System.out.println("2. Two triangles that pass through each other, 160 x 120");
        int[] zbuf = render(true, true), zbufOtherOrder = render(true, false);
        System.out.println("z-buffer, A then B vs B then A: " + (Arrays.equals(zbuf, zbufOtherOrder) ? "identical" : "different"));
        for (boolean aFirst : new boolean[] {true, false}) {
            int[] painter = render(false, aFirst);
            int wrong = 0;
            for (int i = 0; i < painter.length; i++) if (painter[i] != zbuf[i]) wrong++;
            System.out.println("painter's algorithm, " + (aFirst ? "A then B" : "B then A") + ": " + wrong + " pixels wrong");
        }
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        long sum = 0;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { img.setRGB(x, y, zbuf[y * W + x]); sum = sum * 31 + zbuf[y * W + x]; }
        ImageIO.write(img, "png", new File("raster.png"));
        System.out.println(String.format("wrote raster.png, pixel checksum %016x", sum));
    }
}
