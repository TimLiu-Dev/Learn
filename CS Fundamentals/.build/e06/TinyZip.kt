import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.PriorityQueue
import java.util.zip.GZIPOutputStream
import kotlin.random.Random

// ---------- Huffman stage (Part 2) ----------
class Node(val weight: Long, val order: Int, val symbol: Int = -1, val left: Node? = null, val right: Node? = null)

fun codeLengths(freq: LongArray): IntArray {
    val heap = PriorityQueue(compareBy<Node>({ it.weight }, { it.order }))
    for (s in freq.indices) if (freq[s] > 0) heap.add(Node(freq[s], s, symbol = s))
    val lengths = IntArray(freq.size)
    if (heap.size == 1) { lengths[heap.poll().symbol] = 1; return lengths }
    var next = freq.size
    while (heap.size > 1) { val a = heap.poll(); val b = heap.poll(); heap.add(Node(a.weight + b.weight, next++, left = a, right = b)) }
    fun walk(n: Node?, depth: Int) {
        if (n == null) return
        if (n.symbol >= 0) lengths[n.symbol] = depth
        walk(n.left, depth + 1); walk(n.right, depth + 1)
    }
    walk(heap.poll(), 0)
    return lengths
}

fun canonicalCodes(lengths: IntArray): IntArray {
    val maxLen = lengths.maxOrNull() ?: 0
    require(maxLen <= 31) { "code length $maxLen does not fit an Int; DEFLATE caps lengths at 15" }
    val blCount = IntArray(maxLen + 1)
    for (len in lengths) if (len > 0) blCount[len]++
    val nextCode = IntArray(maxLen + 1)
    var code = 0
    for (bits in 1..maxLen) { code = (code + blCount[bits - 1]) shl 1; nextCode[bits] = code }
    val codes = IntArray(lengths.size)
    for (n in lengths.indices) if (lengths[n] != 0) codes[n] = nextCode[lengths[n]]++
    return codes
}

class BitWriter(private val out: ByteArrayOutputStream) {
    private var cur = 0
    private var used = 0
    fun write(code: Int, len: Int) {
        for (i in len - 1 downTo 0) {
            cur = (cur shl 1) or ((code ushr i) and 1)
            if (++used == 8) { out.write(cur); cur = 0; used = 0 }
        }
    }
    fun flush() { if (used > 0) { out.write(cur shl (8 - used)); cur = 0; used = 0 } }
}

class BitReader(private val bytes: ByteArray, private var pos: Int) {   // pos counts bits
    fun readBit(): Int = (bytes[pos / 8].toInt() ushr (7 - pos++ % 8)) and 1
}

// ---------- LZ77 stage (Part 3), serialised LZSS-style ----------
const val WINDOW = 32768; const val MIN_LEN = 3; const val MAX_LEN = 258; const val CHAIN = 64

fun key(d: ByteArray, i: Int) = ((d[i].toInt() and 0xFF) shl 16) or ((d[i + 1].toInt() and 0xFF) shl 8) or (d[i + 2].toInt() and 0xFF)

// One flag byte per 8 tokens (bit set = match). Literal: 1 byte. Match: len-3 (1 byte), dist-1 (2 bytes).
fun lzEncode(data: ByteArray): ByteArray {
    val chains = HashMap<Int, MutableList<Int>>()
    fun remember(i: Int) { if (i + MIN_LEN <= data.size) chains.getOrPut(key(data, i)) { mutableListOf() }.add(i) }
    val out = ByteArrayOutputStream()
    val group = ByteArrayOutputStream()
    var flags = 0; var count = 0
    fun endGroup() { out.write(flags); group.writeTo(out); group.reset(); flags = 0; count = 0 }
    var i = 0
    while (i < data.size) {
        var bestLen = 0; var bestDist = 0
        val cands = if (i + MIN_LEN <= data.size) chains[key(data, i)] else null
        if (cands != null) for (k in cands.size - 1 downTo maxOf(0, cands.size - CHAIN)) {
            val p = cands[k]
            if (i - p > WINDOW) break
            var len = 0
            while (len < MAX_LEN && i + len < data.size && data[p + len] == data[i + len]) len++
            if (len > bestLen) { bestLen = len; bestDist = i - p }
        }
        if (bestLen >= MIN_LEN) {
            flags = flags or (1 shl count)
            group.write(bestLen - MIN_LEN); group.write((bestDist - 1) ushr 8); group.write((bestDist - 1) and 0xFF)
            repeat(bestLen) { remember(i + it) }
            i += bestLen
        } else {
            group.write(data[i].toInt()); remember(i); i++
        }
        if (++count == 8) endGroup()
    }
    if (count > 0) endGroup()
    return out.toByteArray()
}

fun lzDecode(enc: ByteArray, size: Int): ByteArray {
    val out = ByteArray(size)
    var o = 0; var p = 0
    while (o < size) {
        val flags = enc[p++].toInt()
        for (bit in 0 until 8) {
            if (o >= size) break
            if (flags and (1 shl bit) != 0) {
                val len = (enc[p].toInt() and 0xFF) + MIN_LEN
                val dist = (((enc[p + 1].toInt() and 0xFF) shl 8) or (enc[p + 2].toInt() and 0xFF)) + 1
                p += 3
                repeat(len) { out[o] = out[o - dist]; o++ }   // byte by byte: matches may overlap
            } else out[o++] = enc[p++]
        }
    }
    return out
}

// ---------- the container ----------
// "TZ", mode (0 = Huffman, 1 = LZ77 + Huffman), original size, Huffman input size, 256 code lengths, bits.
fun compress(data: ByteArray, lz77: Boolean): ByteArray {
    val stage = if (lz77) lzEncode(data) else data
    val freq = LongArray(256).also { f -> stage.forEach { f[it.toInt() and 0xFF]++ } }
    val lengths = codeLengths(freq)
    val codes = canonicalCodes(lengths)
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).run {
        writeBytes("TZ"); writeByte(if (lz77) 1 else 0); writeInt(data.size); writeInt(stage.size)
        lengths.forEach { writeByte(it) }
        flush()
    }
    val w = BitWriter(bytes)
    for (b in stage) { val s = b.toInt() and 0xFF; w.write(codes[s], lengths[s]) }
    w.flush()
    return bytes.toByteArray()
}

fun decompress(packed: ByteArray): ByteArray {
    val inp = DataInputStream(ByteArrayInputStream(packed))
    check(inp.readByte() == 'T'.code.toByte() && inp.readByte() == 'Z'.code.toByte()) { "not a TinyZip file" }
    val lz77 = inp.readByte().toInt() == 1
    val size = inp.readInt(); val stageSize = inp.readInt()
    val lengths = IntArray(256) { inp.readUnsignedByte() }
    val codes = canonicalCodes(lengths)
    val table = HashMap<Pair<Int, Int>, Int>()
    for (s in 0 until 256) if (lengths[s] > 0) table[lengths[s] to codes[s]] = s
    val r = BitReader(packed, (packed.size - inp.available()) * 8)
    val stage = ByteArray(stageSize)
    for (i in 0 until stageSize) {
        var code = 0; var len = 0
        while (true) {
            code = (code shl 1) or r.readBit(); len++
            val s = table[len to code] ?: continue
            stage[i] = s.toByte(); break
        }
    }
    return if (lz77) lzDecode(stage, size) else stage
}

// ---------- property tests and the size report ----------
fun randomInput(rnd: Random): ByteArray {
    val alphabet = listOf(1, 2, 4, 16, 256).random(rnd)
    val out = ByteArrayOutputStream()
    val size = rnd.nextInt(0, 3000)
    while (out.size() < size) {
        val sofar = out.toByteArray()
        if (sofar.size > 4 && rnd.nextBoolean()) {             // repeat an earlier slice, so LZ77 has work
            val from = rnd.nextInt(sofar.size); val len = rnd.nextInt(1, 300)
            for (k in 0 until len) out.write(sofar[from + k % (sofar.size - from)].toInt())
        } else out.write(rnd.nextInt(alphabet))
    }
    return out.toByteArray()
}

fun main(args: Array<String>) {
    val edge = listOf(ByteArray(0), byteArrayOf(7), ByteArray(1000), ByteArray(256) { it.toByte() }, "ab".repeat(500).toByteArray())
    val rnd = Random(2026)
    val cases = edge + List(500) { randomInput(rnd) }
    var failures = 0
    for (data in cases) for (lz in listOf(false, true)) {
        val ok = runCatching { decompress(compress(data, lz)).contentEquals(data) }.getOrDefault(false)
        if (!ok && failures++ == 0) println("first failure: ${data.size} bytes, lz77=$lz")
    }
    println("round trips: ${cases.size * 2} checked, $failures failed")

    val files = (if (args.isEmpty()) listOf("rfc1951.txt", "/usr/share/dict/words") else args.toList())
        .map { File(it).name to File(it).readBytes() } + ("random 100 KB" to Random(1).nextBytes(100_000))
    println("%-14s %9s %9s %9s %9s".format("input", "bytes", "huffman", "lz+huff", "gzip"))
    for ((name, data) in files) {
        val gz = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(data) } }.size()
        println("%-14s %9d %9d %9d %9d".format(name, data.size, compress(data, false).size, compress(data, true).size, gz))
    }
}
