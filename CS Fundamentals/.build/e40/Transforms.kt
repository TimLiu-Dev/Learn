import java.util.Locale
import kotlin.math.*

// A 4x4 matrix stored row by row: entry (r, c) is m[4 * r + c].
class Mat4(val m: DoubleArray) {
    operator fun times(o: Mat4) = Mat4(DoubleArray(16) { i ->
        var s = 0.0
        for (k in 0 until 4) s += m[4 * (i / 4) + k] * o.m[4 * k + i % 4]
        s
    })
    operator fun times(v: DoubleArray) = DoubleArray(4) { r ->
        var s = 0.0
        for (k in 0 until 4) s += m[4 * r + k] * v[k]
        s
    }
}

fun translate(x: Double, y: Double, z: Double) = Mat4(doubleArrayOf(1.0, 0.0, 0.0, x, 0.0, 1.0, 0.0, y, 0.0, 0.0, 1.0, z, 0.0, 0.0, 0.0, 1.0))
fun rotateY(deg: Double): Mat4 {
    val c = cos(Math.toRadians(deg)); val s = sin(Math.toRadians(deg))
    return Mat4(doubleArrayOf(c, 0.0, s, 0.0, 0.0, 1.0, 0.0, 0.0, -s, 0.0, c, 0.0, 0.0, 0.0, 0.0, 1.0))
}
fun sub(a: DoubleArray, b: DoubleArray) = DoubleArray(3) { a[it] - b[it] }
fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
fun unit(a: DoubleArray): DoubleArray { val n = sqrt(dot(a, a)); return DoubleArray(3) { a[it] / n } }

// World -> view: the camera sits at the origin looking down -z, with y up.
fun lookAt(eye: DoubleArray, target: DoubleArray, up: DoubleArray): Mat4 {
    val f = unit(sub(target, eye)); val r = unit(cross(f, up)); val u = cross(r, f)
    return Mat4(doubleArrayOf(r[0], r[1], r[2], -dot(r, eye), u[0], u[1], u[2], -dot(u, eye),
        -f[0], -f[1], -f[2], dot(f, eye), 0.0, 0.0, 0.0, 1.0))
}
// View -> clip. After dividing by w, the visible box is -1..1 on every axis.
fun perspective(fovYDeg: Double, aspect: Double, near: Double, far: Double): Mat4 {
    val t = 1 / tan(Math.toRadians(fovYDeg) / 2)
    return Mat4(doubleArrayOf(t / aspect, 0.0, 0.0, 0.0, 0.0, t, 0.0, 0.0,
        0.0, 0.0, (far + near) / (near - far), 2 * far * near / (near - far), 0.0, 0.0, -1.0, 0.0))
}

fun f(x: Double, d: Int = 2): String { val p = 10.0.pow(d); return String.format(Locale.ROOT, "%." + d + "f", Math.round(x * p) / p) }
fun show(v: DoubleArray, d: Int = 2) = v.joinToString(", ", "(", ")") { f(it, d) }

fun main() {
    println("1. Translation needs the 4th coordinate")
    val t = translate(10.0, 0.0, 0.0)
    println("point     (1, 2, 3, w=1) -> " + show(t * doubleArrayOf(1.0, 2.0, 3.0, 1.0), 0))
    println("direction (1, 2, 3, w=0) -> " + show(t * doubleArrayOf(1.0, 2.0, 3.0, 0.0), 0))

    println("2. Order matters: R = rotate 90 deg about y, T = move 10 along x, applied to (1, 0, 0)")
    val p = doubleArrayOf(1.0, 0.0, 0.0, 1.0)
    println("(T*R) p = " + show((t * rotateY(90.0)) * p) + "  rotate in place, then move")
    println("(R*T) p = " + show((rotateY(90.0) * t) * p) + "  move, then swing around the origin")

    println("3. One cube corner through the pipeline (320 x 240 screen)")
    val w = 320; val h = 240
    val model = rotateY(30.0)
    val view = lookAt(doubleArrayOf(0.0, 1.0, 4.0), doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0))
    val proj = perspective(60.0, w.toDouble() / h, 0.1, 100.0)
    val local = doubleArrayOf(0.5, 0.5, 0.5, 1.0)
    val world = model * local; val eye = view * world; val clip = proj * eye
    val ndc = DoubleArray(3) { clip[it] / clip[3] }                    // the perspective divide
    val px = (ndc[0] + 1) / 2 * w; val py = (1 - ndc[1]) / 2 * h        // y grows downwards on screen
    println("local " + show(local)); println("world " + show(world)); println("view  " + show(eye))
    println("clip  " + show(clip)); println("ndc   " + show(ndc, 4)); println("pixel (" + f(px, 1) + ", " + f(py, 1) + ")")
    val mvp = proj * view * model
    println("proj * view * model as one matrix: clip " + show(mvp * local))

    println("4. Farther is smaller: a 1-unit-wide stick straight ahead of the camera")
    for (d in doubleArrayOf(2.0, 4.0, 8.0)) {
        val l = proj * doubleArrayOf(-0.5, 0.0, -d, 1.0); val r = proj * doubleArrayOf(0.5, 0.0, -d, 1.0)
        val width = (r[0] / r[3] - l[0] / l[3]) / 2 * w
        println("distance " + f(d, 0) + ": " + f(width, 1) + " px wide, w = " + f(l[3], 1))
    }

    println("5. Depth precision (near 0.1, far 100): distance -> NDC z")
    for (d in doubleArrayOf(0.1, 0.2, 1.0, 10.0, 50.0, 100.0)) {
        val c = proj * doubleArrayOf(0.0, 0.0, -d, 1.0)
        println("  " + f(d, 1) + " -> " + f(c[2] / c[3], 4))
    }
}
