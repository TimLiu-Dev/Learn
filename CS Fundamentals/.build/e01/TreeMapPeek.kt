import java.lang.reflect.Field
import java.util.Collections
import java.util.Random
import java.util.TreeMap

// Peek inside java.util.TreeMap's private red-black tree. Build a jar, then run with:
//   java --add-opens java.base/java.util=ALL-UNNAMED -jar TreeMapPeek.jar
val root: Field = TreeMap::class.java.getDeclaredField("root")
val entry: Class<*> = Class.forName("java.util.TreeMap\$Entry")
val left: Field = entry.getDeclaredField("left")
val right: Field = entry.getDeclaredField("right")
val color: Field = entry.getDeclaredField("color")
val key: Field = entry.getDeclaredField("key")

fun shape(e: Any?): String {                                   // red nodes get a *, as in (1 2 3*)
    if (e == null) return "."
    val k = "${key.get(e)}" + if (color.get(e) as Boolean) "" else "*"   // TreeMap: BLACK = true, RED = false
    val l = left.get(e); val r = right.get(e)
    return if (l == null && r == null) k else "(${shape(l)} $k ${shape(r)})"
}

fun height(e: Any?): Int = if (e == null) 0 else 1 + maxOf(height(left.get(e)), height(right.get(e)))

fun main() {
    listOf(root, left, right, color, key).forEach { it.isAccessible = true }
    for (n in listOf(2, 3, 7)) {
        val m = TreeMap<Int, String>()
        for (k in 1..n) m[k] = "v"
        println("TreeMap 1..$n: ${shape(root.get(m))}")
    }
    for (n in listOf(1_000, 1_000_000)) {
        val m = TreeMap<Int, String>()
        for (k in 1..n) m[k] = "v"
        println("TreeMap sorted 1..$n: height ${height(root.get(m))}")
    }
    val m = TreeMap<Int, String>()
    for (k in (1..1_000_000).toMutableList().also { Collections.shuffle(it, Random(42)) }) m[k] = "v"
    println("TreeMap shuffled 1..1000000: height ${height(root.get(m))}")
}
