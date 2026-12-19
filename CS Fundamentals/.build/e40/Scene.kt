import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.*

class Vec(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = Vec(x * k, y * k, z * k)
    infix fun dot(o: Vec) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec) = Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun unit() = this * (1 / sqrt(this dot this))
}

// ---- the scene, shared by both renderers ----
const val W = 320; const val H = 240; const val FOV = 45.0
val eye = Vec(0.0, 2.0, 5.0); val fwd = (Vec(0.0, 0.8, 0.0) - eye).unit()
val right = fwd.cross(Vec(0.0, 1.0, 0.0)).unit(); val up = right.cross(fwd)
val centre = Vec(0.0, 1.0, 0.0); const val RADIUS = 1.0
val toSun = Vec(-1.0, 2.0, 1.0).unit()                          // a directional light
val sphereColor = Vec(0.85, 0.3, 0.25); val groundColor = Vec(0.6, 0.65, 0.6); val sky = Vec(0.55, 0.7, 0.95)
fun lambert(albedo: Vec, n: Vec, lit: Boolean) = albedo * (0.15 + if (lit) 0.85 * max(0.0, n dot toSun) else 0.0)
fun rgb(c: Vec) = (ch(c.x) shl 16) or (ch(c.y) shl 8) or ch(c.z)
fun ch(v: Double) = (min(1.0, max(0.0, v)) * 255 + 0.5).toInt()

class Image(val rgb: IntArray = IntArray(W * H) { rgb(sky) }, val what: IntArray = IntArray(W * H))  // what: 0 sky, 1 sphere, 2 ground

// ---- 1. the rasteriser: triangles -> view -> clip -> screen, z-buffer, per-pixel Lambert ----
class SV(val x: Double, val y: Double, val z: Double, val n: Vec)        // a vertex on screen, with its normal

fun toScreen(p: Vec, n: Vec): SV {
    val v = p - eye                                                       // world -> view, as lookAt does
    val vx = v dot right; val vy = v dot up; val vz = -(v dot fwd)
    val t = 1 / tan(Math.toRadians(FOV) / 2); val near = 0.1; val far = 100.0
    val cx = t / (W.toDouble() / H) * vx; val cy = t * vy                 // view -> clip, as perspective() does
    val cz = (far + near) / (near - far) * vz + 2 * far * near / (near - far); val cw = -vz
    return SV((cx / cw + 1) / 2 * W, (1 - cy / cw) / 2 * H, cz / cw, n)  // divide by w, then the viewport
}
fun edge(a: SV, b: SV, x: Double, y: Double) = (x - a.x) * (b.y - a.y) - (y - a.y) * (b.x - a.x)
fun owns(wt: Double, u: SV, v: SV, area: Double) =
    wt > 0 || (wt == 0.0 && (if (area > 0) v.y > u.y || (v.y == u.y && v.x < u.x) else u.y > v.y || (u.y == v.y && u.x < v.x)))

fun rasterise(tris: List<Array<SV>>, albedo: List<Vec>, kind: List<Int>, img: Image) {
    val depth = DoubleArray(W * H) { Double.POSITIVE_INFINITY }
    for ((k, tri) in tris.withIndex()) {
        val (a, b, c) = tri
        val area = edge(a, b, c.x, c.y)
        if (area == 0.0) continue
        val x0 = max(0, floor(minOf(a.x, b.x, c.x)).toInt()); val x1 = min(W - 1, ceil(maxOf(a.x, b.x, c.x)).toInt())
        val y0 = max(0, floor(minOf(a.y, b.y, c.y)).toInt()); val y1 = min(H - 1, ceil(maxOf(a.y, b.y, c.y)).toInt())
        for (y in y0..y1) for (x in x0..x1) {
            val px = x + 0.5; val py = y + 0.5
            val w0 = edge(b, c, px, py) / area; val w1 = edge(c, a, px, py) / area; val w2 = edge(a, b, px, py) / area
            if (!(owns(w0, b, c, area) && owns(w1, c, a, area) && owns(w2, a, b, area))) continue
            val z = w0 * a.z + w1 * b.z + w2 * c.z
            val i = y * W + x
            if (z >= depth[i]) continue                                   // something nearer is already there
            depth[i] = z
            val n = (a.n * w0 + b.n * w1 + c.n * w2).unit()                 // interpolated normal
            img.rgb[i] = rgb(lambert(albedo[k], n, true)); img.what[i] = kind[k]
        }
    }
}

fun rasterScene(): Pair<Image, Int> {
    val tris = ArrayList<Array<SV>>(); val albedo = ArrayList<Vec>(); val kind = ArrayList<Int>()
    val stacks = 16; val slices = 24
    fun vertex(i: Int, j: Int): SV {
        val th = PI * i / stacks; val ph = 2 * PI * j / slices
        val n = Vec(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
        return toScreen(centre + n * RADIUS, n)
    }
    for (i in 0 until stacks) for (j in 0 until slices) {               // each patch of the sphere is 2 triangles
        tris.add(arrayOf(vertex(i, j), vertex(i + 1, j), vertex(i + 1, j + 1)))
        tris.add(arrayOf(vertex(i, j), vertex(i + 1, j + 1), vertex(i, j + 1)))
        repeat(2) { albedo.add(sphereColor); kind.add(1) }
    }
    val g = Vec(0.0, 1.0, 0.0)
    val q = listOf(Vec(-3.0, 0.0, -4.0), Vec(3.0, 0.0, -4.0), Vec(3.0, 0.0, 2.0), Vec(-3.0, 0.0, 2.0)).map { toScreen(it, g) }
    tris.add(arrayOf(q[0], q[1], q[2])); tris.add(arrayOf(q[0], q[2], q[3]))
    repeat(2) { albedo.add(groundColor); kind.add(2) }
    val img = Image()
    rasterise(tris, albedo, kind, img)
    return Pair(img, tris.size)
}

// ---- 2. the ray tracer: one ray per pixel, exact sphere, a shadow ray to the sun ----
fun hitSphere(o: Vec, d: Vec, tMin: Double): Double {
    val oc = o - centre; val b = oc dot d; val c = (oc dot oc) - RADIUS * RADIUS
    val disc = b * b - c
    if (disc < 0) return -1.0
    val sq = sqrt(disc)
    return if (-b - sq > tMin) -b - sq else if (-b + sq > tMin) -b + sq else -1.0
}
fun hitGround(o: Vec, d: Vec, tMin: Double): Double {
    if (d.y == 0.0) return -1.0
    val t = -o.y / d.y; val p = o + d * t
    return if (t > tMin && p.x >= -3 && p.x <= 3 && p.z >= -4 && p.z <= 2) t else -1.0
}

fun traceScene(): Pair<Image, Int> {
    val img = Image(); var shadowRays = 0
    val tanHalf = tan(Math.toRadians(FOV) / 2); val aspect = W.toDouble() / H
    for (y in 0 until H) for (x in 0 until W) {
        val sx = ((x + 0.5) / W * 2 - 1) * tanHalf * aspect; val sy = (1 - (y + 0.5) / H * 2) * tanHalf
        val d = (right * sx + up * sy + fwd).unit()
        val ts = hitSphere(eye, d, 0.0); val tg = hitGround(eye, d, 0.0)
        val onSphere = ts > 0 && (tg < 0 || ts < tg)
        if (!onSphere && tg < 0) continue                                  // sky
        val t = if (onSphere) ts else tg; val p = eye + d * t
        val n = if (onSphere) (p - centre) * (1 / RADIUS) else Vec(0.0, 1.0, 0.0)
        shadowRays++
        val lit = hitSphere(p, toSun, 1e-4) < 0 && hitGround(p, toSun, 1e-4) < 0
        val i = y * W + x
        img.rgb[i] = rgb(lambert(if (onSphere) sphereColor else groundColor, n, lit)); img.what[i] = if (onSphere) 1 else 2
    }
    return Pair(img, shadowRays)
}

fun save(img: Image, file: String) {
    val out = BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); var sum = 0L
    for (y in 0 until H) for (x in 0 until W) { out.setRGB(x, y, img.rgb[y * W + x]); sum = sum * 31 + img.rgb[y * W + x] }
    ImageIO.write(out, "png", File(file))
    println(String.format("wrote %s, pixel checksum %016x", file, sum))
}

fun main() {
    val (ras, triangles) = rasterScene()
    val (ray, shadowRays) = traceScene()
    println("rasteriser: $triangles triangles; ray tracer: ${W * H} primary rays + $shadowRays shadow rays")
    save(ras, "final_raster.png"); save(ray, "final_rt.png")
    var same = 0; var onlyRay = 0; var onlyRas = 0; var both = 0; var diff = 0L; var maxDiff = 0; var shadowOnly = 0
    for (i in 0 until W * H) {
        if (ras.what[i] == ray.what[i]) same++
        if (ray.what[i] == 1 && ras.what[i] != 1) onlyRay++
        if (ras.what[i] == 1 && ray.what[i] != 1) onlyRas++
        if (ras.what[i] == 1 && ray.what[i] == 1) {
            both++
            val d = abs((ras.rgb[i] shr 16 and 255) - (ray.rgb[i] shr 16 and 255))   // compare the red channel
            diff += d; maxDiff = max(maxDiff, d)
        }
        if (ras.what[i] == 2 && ray.what[i] == 2 && ras.rgb[i] != ray.rgb[i]) shadowOnly++
    }
    println("same object seen: $same of ${W * H} pixels")
    println("sphere: $both pixels in both, $onlyRay only in the ray tracer, $onlyRas only in the rasteriser")
    println(String.format(Locale.ROOT, "sphere shading, red channel: mean difference %.2f, max %d (of 255)", diff.toDouble() / both, maxDiff))
    println("ground pixels that differ (the ray tracer's shadow): $shadowOnly")
}
