import java.io.ByteArrayOutputStream
import java.io.File
import java.util.PriorityQueue
import kotlin.math.log2

// A Huffman tree node. Leaves carry a symbol (0..255); `order` breaks weight ties the same way every run.
class Node(val weight: Long, val order: Int, val symbol: Int = -1, val left: Node? = null, val right: Node? = null)

// Greedy (L49): repeatedly merge the two lightest trees, using L20's min-heap.
fun codeLengths(freq: LongArray): IntArray {
    val heap = PriorityQueue(compareBy<Node>({ it.weight }, { it.order }))
    for (s in freq.indices) if (freq[s] > 0) heap.add(Node(freq[s], s, symbol = s))
    val lengths = IntArray(freq.size)
    if (heap.size == 1) { lengths[heap.poll().symbol] = 1; return lengths }   // one symbol still needs 1 bit
    var next = freq.size
    while (heap.size > 1) {
        val a = heap.poll(); val b = heap.poll()
        heap.add(Node(a.weight + b.weight, next++, left = a, right = b))
    }
    fun walk(n: Node?, depth: Int) {
        if (n == null) return
        if (n.symbol >= 0) lengths[n.symbol] = depth
        walk(n.left, depth + 1); walk(n.right, depth + 1)
    }
    walk(heap.poll(), 0)
    return lengths
}

// RFC 1951 §3.2.2: the code lengths alone determine every code.
fun canonicalCodes(lengths: IntArray): IntArray {
    val maxLen = lengths.maxOrNull() ?: 0
    val blCount = IntArray(maxLen + 1)
    for (len in lengths) if (len > 0) blCount[len]++
    val nextCode = IntArray(maxLen + 1)
    var code = 0
    for (bits in 1..maxLen) {
        code = (code + blCount[bits - 1]) shl 1
        nextCode[bits] = code
    }
    val codes = IntArray(lengths.size)
    for (n in lengths.indices) if (lengths[n] != 0) codes[n] = nextCode[lengths[n]]++
    return codes
}

// Writes bits most-significant first and pads the last byte with zeros.
class BitWriter {
    private val out = ByteArrayOutputStream()
    private var cur = 0
    private var used = 0
    fun write(code: Int, len: Int) {
        for (i in len - 1 downTo 0) {
            cur = (cur shl 1) or ((code ushr i) and 1)
            if (++used == 8) { out.write(cur); cur = 0; used = 0 }
        }
    }
    fun toByteArray(): ByteArray {
        if (used > 0) { out.write(cur shl (8 - used)); cur = 0; used = 0 }
        return out.toByteArray()
    }
}

class BitReader(private val bytes: ByteArray) {
    private var pos = 0   // bit position
    fun readBit(): Int = (bytes[pos / 8].toInt() ushr (7 - pos++ % 8)) and 1
}

fun encode(data: ByteArray, lengths: IntArray): ByteArray {
    val codes = canonicalCodes(lengths)
    val w = BitWriter()
    for (b in data) { val s = b.toInt() and 0xFF; w.write(codes[s], lengths[s]) }
    return w.toByteArray()
}

// Read one bit at a time until (length, code) names a symbol. Prefix-free, so the first hit is the answer.
fun decode(bits: ByteArray, lengths: IntArray, count: Int): ByteArray {
    val codes = canonicalCodes(lengths)
    val table = HashMap<Pair<Int, Int>, Int>()
    for (s in lengths.indices) if (lengths[s] > 0) table[lengths[s] to codes[s]] = s
    val r = BitReader(bits)
    val out = ByteArray(count)
    for (i in 0 until count) {
        var code = 0; var len = 0
        while (true) {
            code = (code shl 1) or r.readBit(); len++
            val s = table[len to code]
            if (s != null) { out[i] = s.toByte(); break }
        }
    }
    return out
}

fun bitString(code: Int, len: Int) = Integer.toBinaryString(code).padStart(len, '0')

fun main(args: Array<String>) {
    // The worked example from RFC 1951 §3.2.2: lengths (3, 3, 3, 3, 3, 2, 4, 4) for A..H.
    val rfc = intArrayOf(3, 3, 3, 3, 3, 2, 4, 4)
    val rc = canonicalCodes(rfc)
    println("RFC example: " + rfc.indices.joinToString(" ") { "${'A' + it}=${bitString(rc[it], rfc[it])}" })

    val word = "abracadabra".toByteArray()
    val freq = LongArray(256).also { f -> word.forEach { f[it.toInt()]++ } }
    val lens = codeLengths(freq)
    val codes = canonicalCodes(lens)
    println("abracadabra: " + "abcdr".map { c -> "$c=${bitString(codes[c.code], lens[c.code])}" }.joinToString(" "))

    val text = File(args.getOrElse(0) { "rfc1951.txt" }).readBytes()
    val tf = LongArray(256).also { f -> text.forEach { f[it.toInt() and 0xFF]++ } }
    val tl = codeLengths(tf)
    val packed = encode(text, tl)
    val h = tf.filter { it > 0 }.sumOf { val p = it.toDouble() / text.size; -p * log2(p) }
    val avg = text.sumOf { tl[it.toInt() and 0xFF].toLong() }.toDouble() / text.size
    println("rfc1951.txt: %d bytes -> %d bytes, entropy %.3f, Huffman %.3f bits/byte, longest code %d"
        .format(text.size, packed.size, h, avg, tl.max()))
    println("round trip ok: " + decode(packed, tl, text.size).contentEquals(text))
}
