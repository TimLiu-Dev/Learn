import java.util.Locale
import kotlin.math.acos
import kotlin.math.sqrt

fun dot(a: DoubleArray, b: DoubleArray): Double {
    require(a.size == b.size) { "sizes differ: ${a.size} vs ${b.size}" }
    var sum = 0.0
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

fun norm(a: DoubleArray) = sqrt(dot(a, a))                       // length |a|
fun cosine(a: DoubleArray, b: DoubleArray) = dot(a, b) / (norm(a) * norm(b))
fun scale(k: Double, a: DoubleArray) = DoubleArray(a.size) { k * a[it] }
fun minus(a: DoubleArray, b: DoubleArray) = DoubleArray(a.size) { a[it] - b[it] }
fun normalize(a: DoubleArray) = scale(1 / norm(a), a)            // same direction, length 1
fun project(a: DoubleArray, b: DoubleArray) = scale(dot(a, b) / dot(b, b), b)  // the part of a along b

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)
fun show(a: DoubleArray) = a.joinToString(", ", "(", ")") { f(it) }

fun main() {
    val a = doubleArrayOf(3.0, 4.0)
    val b = doubleArrayOf(4.0, 3.0)
    println("a·b = ${f(dot(a, b))}   |a| = ${f(norm(a))}   |b| = ${f(norm(b))}")
    val c = cosine(a, b)
    println("cos = ${f(c)}   angle = ${f(Math.toDegrees(acos(c)))} degrees")
    val p = project(a, b)
    val rest = minus(a, p)
    println("a along b = ${show(p)}   the rest = ${show(rest)}   rest·b = ${f(dot(rest, b))}")
    println("cos with (-4, 3) = ${f(cosine(a, doubleArrayOf(-4.0, 3.0)))}   cos with -a = ${f(cosine(a, scale(-1.0, a)))}")

    // Word counts for the words [kotlin, java, coffee, island]
    val names = listOf("Kotlin vs Java note", "Java travel guide", "coffee blog")
    val docs = listOf(
        doubleArrayOf(3.0, 3.0, 0.0, 0.0),
        doubleArrayOf(0.0, 8.0, 2.0, 30.0),
        doubleArrayOf(0.0, 5.0, 40.0, 0.0),
    )
    val query = doubleArrayOf(1.0, 1.0, 0.0, 0.0)                // "kotlin java"
    println("query \"kotlin java\":      dot    cosine")
    for (i in docs.indices)
        println(String.format(Locale.ROOT, "  %-20s %7.4f %7.4f", names[i], dot(query, docs[i]), cosine(query, docs[i])))
    val unit = docs.map { normalize(it) }                       // normalise once, up front...
    val q = normalize(query)
    println("normalised, then dot:   " + unit.joinToString("  ") { f(dot(q, it)) })  // ...then dot IS cosine

    val v = doubleArrayOf(1.0, 1.0, 1.0)
    println("cosine(v, v) = ${cosine(v, v)}   acos = ${acos(cosine(v, v))}   clamped acos = ${acos(cosine(v, v).coerceIn(-1.0, 1.0))}")
}
