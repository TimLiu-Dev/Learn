import java.util.Locale;

public class Transforms {
    // A 4x4 matrix stored row by row: entry (r, c) is m[4 * r + c].
    record Mat4(double[] m) {
        Mat4 times(Mat4 o) {
            double[] out = new double[16];
            for (int i = 0; i < 16; i++) {
                double s = 0;
                for (int k = 0; k < 4; k++) s += m[4 * (i / 4) + k] * o.m[4 * k + i % 4];
                out[i] = s;
            }
            return new Mat4(out);
        }
        double[] times(double[] v) {
            double[] out = new double[4];
            for (int r = 0; r < 4; r++) {
                double s = 0;
                for (int k = 0; k < 4; k++) s += m[4 * r + k] * v[k];
                out[r] = s;
            }
            return out;
        }
    }

    static Mat4 translate(double x, double y, double z) { return new Mat4(new double[] {1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1}); }
    static Mat4 rotateY(double deg) {
        double c = Math.cos(Math.toRadians(deg)), s = Math.sin(Math.toRadians(deg));
        return new Mat4(new double[] {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1});
    }
    static double[] sub(double[] a, double[] b) { return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] cross(double[] a, double[] b) { return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    static double[] unit(double[] a) { double n = Math.sqrt(dot(a, a)); return new double[] {a[0] / n, a[1] / n, a[2] / n}; }

    // World -> view: the camera sits at the origin looking down -z, with y up.
    static Mat4 lookAt(double[] eye, double[] target, double[] up) {
        double[] f = unit(sub(target, eye)), r = unit(cross(f, up)), u = cross(r, f);
        return new Mat4(new double[] {r[0], r[1], r[2], -dot(r, eye), u[0], u[1], u[2], -dot(u, eye),
            -f[0], -f[1], -f[2], dot(f, eye), 0, 0, 0, 1});
    }
    // View -> clip. After dividing by w, the visible box is -1..1 on every axis.
    static Mat4 perspective(double fovYDeg, double aspect, double near, double far) {
        double t = 1 / Math.tan(Math.toRadians(fovYDeg) / 2);
        return new Mat4(new double[] {t / aspect, 0, 0, 0, 0, t, 0, 0,
            0, 0, (far + near) / (near - far), 2 * far * near / (near - far), 0, 0, -1, 0});
    }

    static String f(double x, int d) { double p = Math.pow(10, d); return String.format(Locale.ROOT, "%." + d + "f", Math.round(x * p) / p); }
    static String f(double x) { return f(x, 2); }
    static String show(double[] v, int d) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < v.length; i++) sb.append(i > 0 ? ", " : "").append(f(v[i], d));
        return sb.append(")").toString();
    }
    static String show(double[] v) { return show(v, 2); }

    public static void main(String[] args) {
        System.out.println("1. Translation needs the 4th coordinate");
        Mat4 t = translate(10, 0, 0);
        System.out.println("point     (1, 2, 3, w=1) -> " + show(t.times(new double[] {1, 2, 3, 1}), 0));
        System.out.println("direction (1, 2, 3, w=0) -> " + show(t.times(new double[] {1, 2, 3, 0}), 0));

        System.out.println("2. Order matters: R = rotate 90 deg about y, T = move 10 along x, applied to (1, 0, 0)");
        double[] p = {1, 0, 0, 1};
        System.out.println("(T*R) p = " + show(t.times(rotateY(90)).times(p)) + "  rotate in place, then move");
        System.out.println("(R*T) p = " + show(rotateY(90).times(t).times(p)) + "  move, then swing around the origin");

        System.out.println("3. One cube corner through the pipeline (320 x 240 screen)");
        int w = 320, h = 240;
        Mat4 model = rotateY(30);
        Mat4 view = lookAt(new double[] {0, 1, 4}, new double[] {0, 0, 0}, new double[] {0, 1, 0});
        Mat4 proj = perspective(60, (double) w / h, 0.1, 100);
        double[] local = {0.5, 0.5, 0.5, 1};
        double[] world = model.times(local), eye = view.times(world), clip = proj.times(eye);
        double[] ndc = {clip[0] / clip[3], clip[1] / clip[3], clip[2] / clip[3]};   // the perspective divide
        double px = (ndc[0] + 1) / 2 * w, py = (1 - ndc[1]) / 2 * h;                // y grows downwards on screen
        System.out.println("local " + show(local)); System.out.println("world " + show(world)); System.out.println("view  " + show(eye));
        System.out.println("clip  " + show(clip)); System.out.println("ndc   " + show(ndc, 4)); System.out.println("pixel (" + f(px, 1) + ", " + f(py, 1) + ")");
        Mat4 mvp = proj.times(view).times(model);
        System.out.println("proj * view * model as one matrix: clip " + show(mvp.times(local)));

        System.out.println("4. Farther is smaller: a 1-unit-wide stick straight ahead of the camera");
        for (double d : new double[] {2, 4, 8}) {
            double[] l = proj.times(new double[] {-0.5, 0, -d, 1}), r = proj.times(new double[] {0.5, 0, -d, 1});
            double width = (r[0] / r[3] - l[0] / l[3]) / 2 * w;
            System.out.println("distance " + f(d, 0) + ": " + f(width, 1) + " px wide, w = " + f(l[3], 1));
        }

        System.out.println("5. Depth precision (near 0.1, far 100): distance -> NDC z");
        for (double d : new double[] {0.1, 0.2, 1, 10, 50, 100}) {
            double[] c = proj.times(new double[] {0, 0, -d, 1});
            System.out.println("  " + f(d, 1) + " -> " + f(c[2] / c[3], 4));
        }
    }
}
