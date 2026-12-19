import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

public class Scene {
    record Vec(double x, double y, double z) {
        Vec plus(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }
        Vec minus(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
        Vec times(double k) { return new Vec(x * k, y * k, z * k); }
        double dot(Vec o) { return x * o.x + y * o.y + z * o.z; }
        Vec cross(Vec o) { return new Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
        Vec unit() { return times(1 / Math.sqrt(dot(this))); }
    }

    // ---- the scene, shared by both renderers ----
    static final int W = 320, H = 240;
    static final double FOV = 45.0, RADIUS = 1.0;
    static final Vec EYE = new Vec(0, 2, 5), FWD = new Vec(0, 0.8, 0).minus(EYE).unit();
    static final Vec RIGHT = FWD.cross(new Vec(0, 1, 0)).unit(), UP = RIGHT.cross(FWD);
    static final Vec CENTRE = new Vec(0, 1, 0);
    static final Vec TO_SUN = new Vec(-1, 2, 1).unit();                           // a directional light
    static final Vec SPHERE_COLOR = new Vec(0.85, 0.3, 0.25), GROUND_COLOR = new Vec(0.6, 0.65, 0.6), SKY = new Vec(0.55, 0.7, 0.95);
    static Vec lambert(Vec albedo, Vec n, boolean lit) { return albedo.times(0.15 + (lit ? 0.85 * Math.max(0.0, n.dot(TO_SUN)) : 0.0)); }
    static int rgb(Vec c) { return (ch(c.x()) << 16) | (ch(c.y()) << 8) | ch(c.z()); }
    static int ch(double v) { return (int) (Math.min(1.0, Math.max(0.0, v)) * 255 + 0.5); }

    static final class Image {                                                     // what: 0 sky, 1 sphere, 2 ground
        final int[] rgb = new int[W * H], what = new int[W * H];
        Image() { Arrays.fill(rgb, rgb(SKY)); }
    }

    // ---- 1. the rasteriser: triangles -> view -> clip -> screen, z-buffer, per-pixel Lambert ----
    record SV(double x, double y, double z, Vec n) {}                              // a vertex on screen, with its normal

    static SV toScreen(Vec p, Vec n) {
        Vec v = p.minus(EYE);                                                      // world -> view, as lookAt does
        double vx = v.dot(RIGHT), vy = v.dot(UP), vz = -v.dot(FWD);
        double t = 1 / Math.tan(Math.toRadians(FOV) / 2), near = 0.1, far = 100.0;
        double cx = t / ((double) W / H) * vx, cy = t * vy;                        // view -> clip, as perspective() does
        double cz = (far + near) / (near - far) * vz + 2 * far * near / (near - far), cw = -vz;
        return new SV((cx / cw + 1) / 2 * W, (1 - cy / cw) / 2 * H, cz / cw, n);  // divide by w, then the viewport
    }
    static double edge(SV a, SV b, double x, double y) { return (x - a.x()) * (b.y() - a.y()) - (y - a.y()) * (b.x() - a.x()); }
    static boolean owns(double wt, SV u, SV v, double area) {
        return wt > 0 || (wt == 0.0 && (area > 0 ? v.y() > u.y() || (v.y() == u.y() && v.x() < u.x()) : u.y() > v.y() || (u.y() == v.y() && u.x() < v.x())));
    }

    static void rasterise(List<SV[]> tris, List<Vec> albedo, List<Integer> kind, Image img) {
        double[] depth = new double[W * H];
        Arrays.fill(depth, Double.POSITIVE_INFINITY);
        for (int k = 0; k < tris.size(); k++) {
            SV a = tris.get(k)[0], b = tris.get(k)[1], c = tris.get(k)[2];
            double area = edge(a, b, c.x(), c.y());
            if (area == 0.0) continue;
            int x0 = Math.max(0, (int) Math.floor(Math.min(a.x(), Math.min(b.x(), c.x())))), x1 = Math.min(W - 1, (int) Math.ceil(Math.max(a.x(), Math.max(b.x(), c.x()))));
            int y0 = Math.max(0, (int) Math.floor(Math.min(a.y(), Math.min(b.y(), c.y())))), y1 = Math.min(H - 1, (int) Math.ceil(Math.max(a.y(), Math.max(b.y(), c.y()))));
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                double px = x + 0.5, py = y + 0.5;
                double w0 = edge(b, c, px, py) / area, w1 = edge(c, a, px, py) / area, w2 = edge(a, b, px, py) / area;
                if (!(owns(w0, b, c, area) && owns(w1, c, a, area) && owns(w2, a, b, area))) continue;
                double z = w0 * a.z() + w1 * b.z() + w2 * c.z();
                int i = y * W + x;
                if (z >= depth[i]) continue;                                       // something nearer is already there
                depth[i] = z;
                Vec n = a.n().times(w0).plus(b.n().times(w1)).plus(c.n().times(w2)).unit();   // interpolated normal
                img.rgb[i] = rgb(lambert(albedo.get(k), n, true)); img.what[i] = kind.get(k);
            }
        }
    }

    static final int STACKS = 16, SLICES = 24;
    static SV vertex(int i, int j) {
        double th = Math.PI * i / STACKS, ph = 2 * Math.PI * j / SLICES;
        Vec n = new Vec(Math.sin(th) * Math.cos(ph), Math.cos(th), Math.sin(th) * Math.sin(ph));
        return toScreen(CENTRE.plus(n.times(RADIUS)), n);
    }

    static int rasterScene(Image img) {
        List<SV[]> tris = new ArrayList<>(); List<Vec> albedo = new ArrayList<>(); List<Integer> kind = new ArrayList<>();
        for (int i = 0; i < STACKS; i++) for (int j = 0; j < SLICES; j++) {      // each patch of the sphere is 2 triangles
            tris.add(new SV[] {vertex(i, j), vertex(i + 1, j), vertex(i + 1, j + 1)});
            tris.add(new SV[] {vertex(i, j), vertex(i + 1, j + 1), vertex(i, j + 1)});
            for (int r = 0; r < 2; r++) { albedo.add(SPHERE_COLOR); kind.add(1); }
        }
        Vec g = new Vec(0, 1, 0);
        SV[] q = {toScreen(new Vec(-3, 0, -4), g), toScreen(new Vec(3, 0, -4), g), toScreen(new Vec(3, 0, 2), g), toScreen(new Vec(-3, 0, 2), g)};
        tris.add(new SV[] {q[0], q[1], q[2]}); tris.add(new SV[] {q[0], q[2], q[3]});
        for (int r = 0; r < 2; r++) { albedo.add(GROUND_COLOR); kind.add(2); }
        rasterise(tris, albedo, kind, img);
        return tris.size();
    }

    // ---- 2. the ray tracer: one ray per pixel, exact sphere, a shadow ray to the sun ----
    static double hitSphere(Vec o, Vec d, double tMin) {
        Vec oc = o.minus(CENTRE);
        double b = oc.dot(d), c = oc.dot(oc) - RADIUS * RADIUS, disc = b * b - c;
        if (disc < 0) return -1.0;
        double sq = Math.sqrt(disc);
        return -b - sq > tMin ? -b - sq : -b + sq > tMin ? -b + sq : -1.0;
    }
    static double hitGround(Vec o, Vec d, double tMin) {
        if (d.y() == 0.0) return -1.0;
        double t = -o.y() / d.y();
        Vec p = o.plus(d.times(t));
        return t > tMin && p.x() >= -3 && p.x() <= 3 && p.z() >= -4 && p.z() <= 2 ? t : -1.0;
    }

    static int traceScene(Image img) {
        int shadowRays = 0;
        double tanHalf = Math.tan(Math.toRadians(FOV) / 2), aspect = (double) W / H;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double sx = ((x + 0.5) / W * 2 - 1) * tanHalf * aspect, sy = (1 - (y + 0.5) / H * 2) * tanHalf;
            Vec d = RIGHT.times(sx).plus(UP.times(sy)).plus(FWD).unit();
            double ts = hitSphere(EYE, d, 0.0), tg = hitGround(EYE, d, 0.0);
            boolean onSphere = ts > 0 && (tg < 0 || ts < tg);
            if (!onSphere && tg < 0) continue;                                     // sky
            Vec p = EYE.plus(d.times(onSphere ? ts : tg));
            Vec n = onSphere ? p.minus(CENTRE).times(1 / RADIUS) : new Vec(0, 1, 0);
            shadowRays++;
            boolean lit = hitSphere(p, TO_SUN, 1e-4) < 0 && hitGround(p, TO_SUN, 1e-4) < 0;
            int i = y * W + x;
            img.rgb[i] = rgb(lambert(onSphere ? SPHERE_COLOR : GROUND_COLOR, n, lit)); img.what[i] = onSphere ? 1 : 2;
        }
        return shadowRays;
    }

    static void save(Image img, String file) throws IOException {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        long sum = 0;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { out.setRGB(x, y, img.rgb[y * W + x]); sum = sum * 31 + img.rgb[y * W + x]; }
        ImageIO.write(out, "png", new File(file));
        System.out.println(String.format("wrote %s, pixel checksum %016x", file, sum));
    }

    public static void main(String[] args) throws IOException {
        Image ras = new Image(), ray = new Image();
        int triangles = rasterScene(ras), shadowRays = traceScene(ray);
        System.out.println("rasteriser: " + triangles + " triangles; ray tracer: " + W * H + " primary rays + " + shadowRays + " shadow rays");
        save(ras, "final_raster.png"); save(ray, "final_rt.png");
        int same = 0, onlyRay = 0, onlyRas = 0, both = 0, maxDiff = 0, shadowOnly = 0;
        long diff = 0;
        for (int i = 0; i < W * H; i++) {
            if (ras.what[i] == ray.what[i]) same++;
            if (ray.what[i] == 1 && ras.what[i] != 1) onlyRay++;
            if (ras.what[i] == 1 && ray.what[i] != 1) onlyRas++;
            if (ras.what[i] == 1 && ray.what[i] == 1) {
                both++;
                int d = Math.abs((ras.rgb[i] >> 16 & 255) - (ray.rgb[i] >> 16 & 255));   // compare the red channel
                diff += d; maxDiff = Math.max(maxDiff, d);
            }
            if (ras.what[i] == 2 && ray.what[i] == 2 && ras.rgb[i] != ray.rgb[i]) shadowOnly++;
        }
        System.out.println("same object seen: " + same + " of " + W * H + " pixels");
        System.out.println("sphere: " + both + " pixels in both, " + onlyRay + " only in the ray tracer, " + onlyRas + " only in the rasteriser");
        System.out.println(String.format(Locale.ROOT, "sphere shading, red channel: mean difference %.2f, max %d (of 255)", (double) diff / both, maxDiff));
        System.out.println("ground pixels that differ (the ray tracer's shadow): " + shadowOnly);
    }
}
