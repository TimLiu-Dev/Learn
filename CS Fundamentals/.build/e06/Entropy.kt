import java.io.File
import java.util.zip.Deflater
import kotlin.math.log2
import kotlin.random.Random

// Shannon entropy of the byte distribution, in bits per byte (order 0: each byte on its own).
fun entropy(data: ByteArray): Double {
    if (data.isEmpty()) return 0.0
    val counts = IntArray(256)
    for (b in data) counts[b.toInt() and 0xFF]++
    var h = 0.0
    for (c in counts) {
        if (c == 0) continue
        val p = c.toDouble() / data.size
        h -= p * log2(p)
    }
    return h
}

// The real thing, for comparison: zlib's DEFLATE at its best level, no header.
fun deflatedSize(data: ByteArray): Int {
    val d = Deflater(Deflater.BEST_COMPRESSION, true)
    d.setInput(data)
    d.finish()
    val buf = ByteArray(data.size + 1024)
    var total = 0
    while (!d.finished()) total += d.deflate(buf)
    d.end()
    return total
}

fun main(args: Array<String>) {
    val text = File(args.getOrElse(0) { "rfc1951.txt" }).readBytes()
    val inputs = listOf(
        "64 x 'a'" to "a".repeat(64).toByteArray(),
        "'ab' x 32" to "ab".repeat(32).toByteArray(),
        "rfc1951.txt" to text,
        "random bytes" to Random(42).nextBytes(text.size),
    )
    println("%-13s %6s %9s %10s %8s".format("input", "bytes", "H bits/B", "H*n/8 (B)", "deflate"))
    for ((name, data) in inputs) {
        val h = entropy(data)
        println("%-13s %6d %9.3f %10.0f %8d".format(name, data.size, h, h * data.size / 8, deflatedSize(data)))
    }
}
