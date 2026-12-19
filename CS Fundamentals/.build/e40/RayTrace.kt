import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*

class Vec(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = Vec(x * k, y * k, z * k)
    operator fun times(o: Vec) = Vec(x * o.x, y * o.y, z * o.z)          // colour times colour
    infix fun dot(o: Vec) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec) = Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun unit() = this * (1 / sqrt(this dot this))
}

class Sphere(val c: Vec, val r: Double, val color: Vec, val mirror: Double)

// Nearest t > tMin where o + t*d meets the sphere, or -1.0 for a miss. d must be a unit vector.
fun hitSphere(o: Vec, d: Vec, s: Sphere, tMin: Double): Double {
    val oc = o - s.c
    val b = oc dot d; val c = (oc dot oc) - s.r * s.r
    val disc = b * b - c                                 // from |o + t*d - centre|² = r², i.e. t² + 2bt + c = 0
    if (disc < 0) return -1.0
    val sq = sqrt(disc)
    if (-b - sq > tMin) return -b - sq                   // the near side
    if (-b + sq > tMin) return -b + sq                   // the far side: o is inside the sphere
    return -1.0
}

val spheres = listOf(
    Sphere(Vec(-1.3, 0.6, 0.2), 0.6, Vec(0.9, 0.25, 0.2), 0.0),     // red, matte
    Sphere(Vec(0.2, 0.8, -0.7), 0.8, Vec(0.9, 0.9, 0.9), 0.8),      // a mirror
    Sphere(Vec(1.5, 0.4, 0.7), 0.4, Vec(0.2, 0.4, 0.9), 0.0))       // blue, matte
val light = Vec(-3.0, 5.0, 4.0)
var shadowRays = 0; var reflectionRays = 0

class Hit(val t: Double, val n: Vec, val color: Vec, val mirror: Double)

fun nearest(o: Vec, d: Vec, tMin: Double): Hit? {
    var best: Hit? = null
    for (s in spheres) {
        val t = hitSphere(o, d, s, tMin)
        if (t > 0 && (best == null || t < best.t)) best = Hit(t, (o + d * t - s.c) * (1 / s.r), s.color, s.mirror)
    }
    if (d.y != 0.0) {                                     // the floor, the plane y = 0
        val t = -o.y / d.y
        if (t > tMin && (best == null || t < best.t)) {
            val p = o + d * t
            val pale = (floor(p.x) + floor(p.z)).toInt() % 2 == 0
            best = Hit(t, Vec(0.0, 1.0, 0.0), if (pale) Vec(0.85, 0.85, 0.8) else Vec(0.35, 0.35, 0.4), 0.0)
        }
    }
    return best
}

// Returns the colour seen along the ray, and whether its first hit is in shadow.
fun trace(o: Vec, d: Vec, depth: Int, eps: Double, inShadow: BooleanArray): Vec {
    val hit = nearest(o, d, if (depth == 0) 0.0 else eps) ?: return Vec(0.55, 0.7, 0.95) * (0.7 + 0.3 * max(0.0, d.y))
    val p = o + d * hit.t
    val toLight = light - p; val dist = sqrt(toLight dot toLight); val l = toLight * (1 / dist)
    shadowRays++
    val blocker = nearest(p, l, eps)
    val lit = blocker == null || blocker.t > dist
    if (depth == 0) inShadow[0] = !lit
    var color = hit.color * 0.1                                         // ambient: a little light everywhere
    if (lit) {
        val diffuse = max(0.0, hit.n dot l)                               // Lambert: cos of the angle to the light
        val r = hit.n * (2 * (hit.n dot l)) - l                           // the light's mirror direction
        val specular = Math.pow(max(0.0, r dot (d * -1.0)), 32.0)        // Phong highlight
        color = color + hit.color * (0.9 * diffuse) + Vec(1.0, 1.0, 1.0) * (0.5 * specular)
    }
    if (hit.mirror > 0 && depth < 3) {
        reflectionRays++
        val rd = d - hit.n * (2 * (d dot hit.n))
        color = color * (1 - hit.mirror) + trace(p, rd, depth + 1, eps, BooleanArray(1)) * hit.mirror
    }
    return color
}

fun render(w: Int, h: Int, eps: Double, file: String): Int {
    val eye = Vec(0.0, 1.2, 4.5); val f = (Vec(0.0, 0.6, 0.0) - eye).unit()
    val r = f.cross(Vec(0.0, 1.0, 0.0)).unit(); val u = r.cross(f)
    val tanHalf = tan(Math.toRadians(45.0) / 2); val aspect = w.toDouble() / h
    val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    var shadowed = 0; var sum = 0L
    for (y in 0 until h) for (x in 0 until w) {
        val sx = ((x + 0.5) / w * 2 - 1) * tanHalf * aspect; val sy = (1 - (y + 0.5) / h * 2) * tanHalf
        val flag = BooleanArray(1)
        val c = trace(eye, (r * sx + u * sy + f).unit(), 0, eps, flag)
        if (flag[0]) shadowed++
        val rgb = (channel(c.x) shl 16) or (channel(c.y) shl 8) or channel(c.z)
        img.setRGB(x, y, rgb); sum = sum * 31 + rgb
    }
    ImageIO.write(img, "png", File(file))
    println(String.format("%s: tMin %s, %d pixels in shadow, checksum %016x", file, eps, shadowed, sum))
    return shadowed
}
fun channel(v: Double) = (min(1.0, max(0.0, v)) * 255 + 0.5).toInt()

fun main() {
    render(320, 200, 0.0, "acne.png")
    shadowRays = 0; reflectionRays = 0
    render(320, 200, 1e-4, "raytrace.png")
    println("rays: " + 320 * 200 + " primary, " + shadowRays + " shadow, " + reflectionRays + " reflection")
}
