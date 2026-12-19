import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.*

class P(val x: Double, val y: Double, val z: Double)   // screen position (pixels, y down) and depth

// Positive on one side of the line a -> b, negative on the other, 0 exactly on it.
fun edge(a: P, b: P, x: Double, y: Double) = (x - a.x) * (b.y - a.y) - (y - a.y) * (b.x - a.x)

// For a triangle with positive area, the edges that own the pixel centres lying exactly on them.
fun topLeft(a: P, b: P) = b.y > a.y || (b.y == a.y && b.x < a.x)

fun accept(wt: Double, u: P, v: P, area: Double, rule: String) = when (rule) {
    "naive" -> wt >= 0
    "strict" -> wt > 0
    else -> wt > 0 || (wt == 0.0 && (if (area > 0) topLeft(u, v) else topLeft(v, u)))
}

// Calls plot for every pixel whose centre is inside triangle abc, with barycentric weights for a, b, c.
fun raster(a: P, b: P, c: P, w: Int, h: Int, rule: String, plot: (Int, Int, Double, Double, Double) -> Unit) {
    val area = edge(a, b, c.x, c.y)
    if (area == 0.0) return                                       // a flat triangle covers nothing
    val x0 = max(0, floor(minOf(a.x, b.x, c.x)).toInt()); val x1 = min(w - 1, ceil(maxOf(a.x, b.x, c.x)).toInt())
    val y0 = max(0, floor(minOf(a.y, b.y, c.y)).toInt()); val y1 = min(h - 1, ceil(maxOf(a.y, b.y, c.y)).toInt())
    for (y in y0..y1) for (x in x0..x1) {
        val px = x + 0.5; val py = y + 0.5                        // sample at the pixel centre
        val w0 = edge(b, c, px, py) / area; val w1 = edge(c, a, px, py) / area; val w2 = edge(a, b, px, py) / area
        if (accept(w0, b, c, area, rule) && accept(w1, c, a, area, rule) && accept(w2, a, b, area, rule)) plot(x, y, w0, w1, w2)
    }
}

fun main() {
    println("1. Shared edges: 4 triangles fanned around the centre of an 8 x 8 square")
    val m = P(4.0, 4.0, 0.0)
    val corners = listOf(P(0.0, 0.0, 0.0), P(8.0, 0.0, 0.0), P(8.0, 8.0, 0.0), P(0.0, 8.0, 0.0))
    for (rule in listOf("naive", "strict", "top-left")) {
        val count = IntArray(64)
        for (i in 0 until 4) raster(corners[i], corners[(i + 1) % 4], m, 8, 8, rule) { x, y, _, _, _ -> count[8 * y + x]++ }
        println(String.format(Locale.ROOT, "%-8s: %d drawn once, %d drawn twice, %d never drawn",
            rule, count.count { it == 1 }, count.count { it == 2 }, count.count { it == 0 }))
    }

    println("2. Two triangles that pass through each other, 160 x 120")
    val w = 160; val h = 120
    val a = listOf(P(8.0, 12.0, 0.2), P(152.0, 40.0, 0.8), P(24.0, 112.0, 0.2))      // near on the left
    val b = listOf(P(10.0, 60.0, 0.9), P(150.0, 8.0, 0.1), P(150.0, 114.0, 0.1))     // near on the right
    val colA = listOf(doubleArrayOf(1.0, 0.2, 0.2), doubleArrayOf(0.2, 1.0, 0.2), doubleArrayOf(0.2, 0.3, 1.0))
    fun shadeA(b0: Double, b1: Double, b2: Double) = (0 until 3).map { (255 * (b0 * colA[0][it] + b1 * colA[1][it] + b2 * colA[2][it]) + 0.5).toInt() }
        .let { (r, g, bl) -> (r shl 16) or (g shl 8) or bl }
    val colB = (230 shl 16) or (200 shl 8) or 60

    fun render(zTest: Boolean, aFirst: Boolean): IntArray {
        val rgb = IntArray(w * h) { 0x202428 }
        val depth = DoubleArray(w * h) { Double.POSITIVE_INFINITY }   // the z-buffer: nearest depth so far
        fun draw(t: List<P>, isA: Boolean) = raster(t[0], t[1], t[2], w, h, "top-left") { x, y, b0, b1, b2 ->
            val z = b0 * t[0].z + b1 * t[1].z + b2 * t[2].z
            val i = y * w + x
            if (!zTest || z < depth[i]) { depth[i] = z; rgb[i] = if (isA) shadeA(b0, b1, b2) else colB }
        }
        if (aFirst) { draw(a, true); draw(b, false) } else { draw(b, false); draw(a, true) }
        return rgb
    }
    val zbuf = render(zTest = true, aFirst = true)
    val zbufOtherOrder = render(zTest = true, aFirst = false)
    println("z-buffer, A then B vs B then A: " + (if (zbuf.contentEquals(zbufOtherOrder)) "identical" else "different"))
    for (aFirst in listOf(true, false)) {
        val painter = render(zTest = false, aFirst = aFirst)
        println("painter's algorithm, " + (if (aFirst) "A then B" else "B then A") + ": " + painter.indices.count { painter[it] != zbuf[it] } + " pixels wrong")
    }
    val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    var sum = 0L
    for (y in 0 until h) for (x in 0 until w) { img.setRGB(x, y, zbuf[y * w + x]); sum = sum * 31 + zbuf[y * w + x] }
    ImageIO.write(img, "png", File("raster.png"))
    println(String.format("wrote raster.png, pixel checksum %016x", sum))
}
