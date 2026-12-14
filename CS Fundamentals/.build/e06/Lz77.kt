import java.io.File

sealed interface Token
data class Lit(val b: Byte) : Token { override fun toString() = (b.toInt() and 0xFF).toChar().toString() }
data class Match(val len: Int, val dist: Int) : Token { override fun toString() = "($len,$dist)" }

const val WINDOW = 32768   // DEFLATE's limits (RFC 1951 §2): distances up to 32K,
const val MIN_LEN = 3      // lengths 3..258
const val MAX_LEN = 258
const val CHAIN = 64       // how many earlier positions we try per step

fun key(d: ByteArray, i: Int) = ((d[i].toInt() and 0xFF) shl 16) or ((d[i + 1].toInt() and 0xFF) shl 8) or (d[i + 2].toInt() and 0xFF)

// Greedy LZ77 with hash chains, the way RFC 1951 §4 describes zlib: positions indexed by their next 3 bytes.
fun compress(data: ByteArray): List<Token> {
    val chains = HashMap<Int, MutableList<Int>>()
    fun remember(i: Int) { if (i + MIN_LEN <= data.size) chains.getOrPut(key(data, i)) { mutableListOf() }.add(i) }
    val out = mutableListOf<Token>()
    var i = 0
    while (i < data.size) {
        var bestLen = 0; var bestDist = 0
        val candidates = if (i + MIN_LEN <= data.size) chains[key(data, i)] else null
        if (candidates != null) {
            for (k in candidates.size - 1 downTo maxOf(0, candidates.size - CHAIN)) {   // newest first
                val p = candidates[k]
                if (i - p > WINDOW) break
                var len = 0
                while (len < MAX_LEN && i + len < data.size && data[p + len] == data[i + len]) len++
                if (len > bestLen) { bestLen = len; bestDist = i - p }
            }
        }
        if (bestLen >= MIN_LEN) {
            out += Match(bestLen, bestDist)
            repeat(bestLen) { remember(i + it) }
            i += bestLen
        } else {
            out += Lit(data[i]); remember(i); i++
        }
    }
    return out
}

// Copy byte by byte: a match may overlap the bytes it is producing (RFC 1951 §3.2.3).
fun decompress(tokens: List<Token>): ByteArray {
    val out = mutableListOf<Byte>()
    for (t in tokens) when (t) {
        is Lit -> out += t.b
        is Match -> repeat(t.len) { out += out[out.size - t.dist] }
    }
    return out.toByteArray()
}

fun main(args: Array<String>) {
    println(compress("abcabcabcabcX".toByteArray()))
    println(String(decompress(listOf(Lit('X'.code.toByte()), Lit('Y'.code.toByte()), Match(5, 2)))))

    val text = File(args.getOrElse(0) { "rfc1951.txt" }).readBytes()
    val start = System.nanoTime()
    val tokens = compress(text)
    val ms = (System.nanoTime() - start) / 1_000_000
    val matches = tokens.filterIsInstance<Match>()
    println("rfc1951.txt: %d bytes -> %d tokens (%d literals, %d matches, avg length %.1f) in %d ms"
        .format(text.size, tokens.size, tokens.size - matches.size, matches.size, matches.sumOf { it.len }.toDouble() / matches.size, ms))
    println("bytes covered by matches: %.1f%%".format(100.0 * matches.sumOf { it.len } / text.size))
    println("round trip ok: " + decompress(tokens).contentEquals(text))
}
