import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;

public class RayTrace {
    record Vec(double x, double y, double z) {
        Vec plus(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }
        Vec minus(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
        Vec times(double k) { return new Vec(x * k, y * k, z * k); }
        Vec times(Vec o) { return new Vec(x * o.x, y * o.y, z * o.z); }        // colour times colour
        double dot(Vec o) { return x * o.x + y * o.y + z * o.z; }
        Vec cross(Vec o) { return new Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
        Vec unit() { return times(1 / Math.sqrt(dot(this))); }
    }

    record Sphere(Vec c, double r, Vec color, double mirror) {}
    record Hit(double t, Vec n, Vec color, double mirror) {}

    // Nearest t > tMin where o + t*d meets the sphere, or -1.0 for a miss. d must be a unit vector.
    static double hitSphere(Vec o, Vec d, Sphere s, double tMin) {
        Vec oc = o.minus(s.c());
        double b = oc.dot(d), c = oc.dot(oc) - s.r() * s.r();
        double disc = b * b - c;                           // from |o + t*d - centre|² = r², i.e. t² + 2bt + c = 0
        if (disc < 0) return -1.0;
        double sq = Math.sqrt(disc);
        if (-b - sq > tMin) return -b - sq;                // the near side
        if (-b + sq > tMin) return -b + sq;                // the far side: o is inside the sphere
        return -1.0;
    }

    static final List<Sphere> SPHERES = List.of(
        new Sphere(new Vec(-1.3, 0.6, 0.2), 0.6, new Vec(0.9, 0.25, 0.2), 0.0),     // red, matte
        new Sphere(new Vec(0.2, 0.8, -0.7), 0.8, new Vec(0.9, 0.9, 0.9), 0.8),      // a mirror
        new Sphere(new Vec(1.5, 0.4, 0.7), 0.4, new Vec(0.2, 0.4, 0.9), 0.0));      // blue, matte
    static final Vec LIGHT = new Vec(-3, 5, 4);
    static int shadowRays = 0, reflectionRays = 0;

    static Hit nearest(Vec o, Vec d, double tMin) {
        Hit best = null;
        for (Sphere s : SPHERES) {
            double t = hitSphere(o, d, s, tMin);
            if (t > 0 && (best == null || t < best.t())) best = new Hit(t, o.plus(d.times(t)).minus(s.c()).times(1 / s.r()), s.color(), s.mirror());
        }
        if (d.y() != 0.0) {                                 // the floor, the plane y = 0
            double t = -o.y() / d.y();
            if (t > tMin && (best == null || t < best.t())) {
                Vec p = o.plus(d.times(t));
                boolean pale = (int) (Math.floor(p.x()) + Math.floor(p.z())) % 2 == 0;
                best = new Hit(t, new Vec(0, 1, 0), pale ? new Vec(0.85, 0.85, 0.8) : new Vec(0.35, 0.35, 0.4), 0.0);
            }
        }
        return best;
    }

    // Returns the colour seen along the ray, and whether its first hit is in shadow.
    static Vec trace(Vec o, Vec d, int depth, double eps, boolean[] inShadow) {
        Hit hit = nearest(o, d, depth == 0 ? 0.0 : eps);
        if (hit == null) return new Vec(0.55, 0.7, 0.95).times(0.7 + 0.3 * Math.max(0.0, d.y()));
        Vec p = o.plus(d.times(hit.t()));
        Vec toLight = LIGHT.minus(p);
        double dist = Math.sqrt(toLight.dot(toLight));
        Vec l = toLight.times(1 / dist);
        shadowRays++;
        Hit blocker = nearest(p, l, eps);
        boolean lit = blocker == null || blocker.t() > dist;
        if (depth == 0) inShadow[0] = !lit;
        Vec color = hit.color().times(0.1);                                    // ambient: a little light everywhere
        if (lit) {
            double diffuse = Math.max(0.0, hit.n().dot(l));                     // Lambert: cos of the angle to the light
            Vec r = hit.n().times(2 * hit.n().dot(l)).minus(l);                 // the light's mirror direction
            double specular = Math.pow(Math.max(0.0, r.dot(d.times(-1.0))), 32.0);   // Phong highlight
            color = color.plus(hit.color().times(0.9 * diffuse)).plus(new Vec(1, 1, 1).times(0.5 * specular));
        }
        if (hit.mirror() > 0 && depth < 3) {
            reflectionRays++;
            Vec rd = d.minus(hit.n().times(2 * d.dot(hit.n())));
            color = color.times(1 - hit.mirror()).plus(trace(p, rd, depth + 1, eps, new boolean[1]).times(hit.mirror()));
        }
        return color;
    }

    static int channel(double v) { return (int) (Math.min(1.0, Math.max(0.0, v)) * 255 + 0.5); }

    static int render(int w, int h, double eps, String file) throws IOException {
        Vec eye = new Vec(0, 1.2, 4.5), f = new Vec(0, 0.6, 0).minus(eye).unit();
        Vec r = f.cross(new Vec(0, 1, 0)).unit(), u = r.cross(f);
        double tanHalf = Math.tan(Math.toRadians(45.0) / 2), aspect = (double) w / h;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int shadowed = 0;
        long sum = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double sx = ((x + 0.5) / w * 2 - 1) * tanHalf * aspect, sy = (1 - (y + 0.5) / h * 2) * tanHalf;
            boolean[] flag = new boolean[1];
            Vec c = trace(eye, r.times(sx).plus(u.times(sy)).plus(f).unit(), 0, eps, flag);
            if (flag[0]) shadowed++;
            int rgb = (channel(c.x()) << 16) | (channel(c.y()) << 8) | channel(c.z());
            img.setRGB(x, y, rgb);
            sum = sum * 31 + rgb;
        }
        ImageIO.write(img, "png", new File(file));
        System.out.println(String.format("%s: tMin %s, %d pixels in shadow, checksum %016x", file, eps, shadowed, sum));
        return shadowed;
    }

    public static void main(String[] args) throws IOException {
        render(320, 200, 0.0, "acne.png");
        shadowRays = 0; reflectionRays = 0;
        render(320, 200, 1e-4, "raytrace.png");
        System.out.println("rays: " + 320 * 200 + " primary, " + shadowRays + " shadow, " + reflectionRays + " reflection");
    }
}
