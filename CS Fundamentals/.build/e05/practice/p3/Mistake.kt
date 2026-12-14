import kotlin.math.E
import kotlin.math.ceil
import kotlin.math.ln

fun hash64(s: String): Long {                               // FNV-1a, then fmix64 (L56)
    var h = 0xcbf29ce484222325uL.toLong()
    for (b in s.toByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
    h = h xor (h ushr 33); h *= 0xff51afd7ed558ccduL.toLong()
    h = h xor (h ushr 33); h *= 0xc4ceb9fe1a85ec53uL.toLong()
    return h xor (h ushr 33)
}

class CountMin(epsilon: Double, delta: Double) {
    val w = ceil(E / epsilon).toInt()
    val d = ceil(ln(1 / delta)).toInt()
    val table = Array(d) { IntArray(w) }

    // The key's counter in this row: h1 + row * h2 (Kirsch & Mitzenmacher).
    fun column(row: Int, key: String): Int {
        val h = hash64(key)
        return Math.floorMod(h.toInt() + row * (h ushr 32).toInt(), w)
    }

    fun add(key: String) {
        for (row in 0 until d) table[row][column(row, key)]++
    }

    // The largest counter instead of the smallest: still never under, but far too high.
    fun estimate(key: String): Int = (0 until d).maxOf { row -> table[row][column(row, key)] }
}
