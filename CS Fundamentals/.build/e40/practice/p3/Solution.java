import java.util.Objects;

public class Practice {
    record V(double x, double y, double z) {
        V plus(V o) { return new V(x + o.x, y + o.y, z + o.z); }
        V minus(V o) { return new V(x - o.x, y - o.y, z - o.z); }
        V times(double k) { return new V(x * k, y * k, z * k); }
        double dot(V o) { return x * o.x + y * o.y + z * o.z; }
    }

    static final double T_MIN = 1e-4;   // ignore hits closer than this: rounding puts new rays just under the surface

    // The nearest t > T_MIN, or -1.0 for a miss.
    static double hit(V o, V d, V centre, double r) {
        V oc = o.minus(centre);
        double b = oc.dot(d), c = oc.dot(oc) - r * r, disc = b * b - c;
        if (disc < 0) return -1.0;                      // the line misses the sphere
        double sq = Math.sqrt(disc);
        if (-b - sq > T_MIN) return -b - sq;            // the near side, in front of us
        if (-b + sq > T_MIN) return -b + sq;            // we're inside: the far side
        return -1.0;                                    // both behind us (or at t ≈ 0)
    }

    static V reflect(V d, V n) {
        return d.minus(n.times(2 * d.dot(n)));
    }

    // CHECKS
    public static void main(String[] args) {
        V ahead = new V(0, 0, -1), ball = new V(0, 0, -5);
        check("a ray straight at the sphere hits its near side", 4.0, () -> hit(new V(0, 0, 0), ahead, ball, 1));
        check("a ray that passes beside the sphere misses", -1.0, () -> hit(new V(2, 0, 0), ahead, ball, 1));
        check("a sphere behind the ray is not hit", -1.0, () -> hit(new V(0, 0, 0), new V(0, 0, 1), ball, 1));
        check("a ray starting inside hits the far side", 1.0, () -> hit(new V(0, 0, -5), ahead, ball, 1));
        check("a ray leaving the surface does not hit it again", -1.0, () -> hit(new V(0, 0, -4 - 1e-12), new V(0, 0, 1), ball, 1));
        check("reflect bounces off a floor", new V(0.6, 0.8, 0.0), () -> reflect(new V(0.6, -0.8, 0), new V(0, 1, 0)));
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
