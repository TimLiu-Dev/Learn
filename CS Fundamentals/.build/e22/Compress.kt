import java.io.ByteArrayOutputStream
import java.io.File

// VByte, as Lucene's DataOutput.writeVInt: 7 bits per byte, low bits first, high bit = "more follows".
fun writeVInt(out: ByteArrayOutputStream, value: Int) {
    var v = value
    while (v and 0x7F.inv() != 0) { out.write((v and 0x7F) or 0x80); v = v ushr 7 }
    out.write(v)
}

class Reader(private val bytes: ByteArray) {
    var at = 0
    fun readVInt(): Int {
        var shift = 0; var result = 0
        while (true) {
            val b = bytes[at++].toInt()
            result = result or ((b and 0x7F) shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }
}

fun main(args: Array<String>) {
    for (v in listOf(5, 127, 128, 300, 16384)) {
        val out = ByteArrayOutputStream().also { writeVInt(it, v) }
        println("vint %5d -> %s".format(v, out.toByteArray().joinToString(" ") { "%02x".format(it) }))
    }

    // Positional postings for the fables: term -> list of (doc, positions), docs ascending.
    val files = File(args.firstOrNull() ?: "../../projects/m2/corpus").listFiles()!!.filter { it.name.endsWith(".txt") }.sortedBy { it.name }
    val index = java.util.TreeMap<String, MutableList<Pair<Int, MutableList<Int>>>>()
    files.forEachIndexed { doc, f ->
        for ((term, pos) in Analyzer.analyze(f.readText())) {
            val list = index.getOrPut(term) { mutableListOf() }
            if (list.lastOrNull()?.first != doc) list += doc to mutableListOf()
            list.last().second += pos
        }
    }
    println("wolf: " + index.getValue("wolf").take(4).joinToString { (d, p) -> "$d$p" } + " ...")

    // Fixed width: every number is a 4-byte int. Compressed: gaps between neighbours, as VInts.
    var fixed = 0L
    val packed = ByteArrayOutputStream()
    val noGaps = ByteArrayOutputStream()                               // VInts of the raw numbers, for comparison
    for ((_, list) in index) {
        writeVInt(packed, list.size); writeVInt(noGaps, list.size); fixed += 4
        var lastDoc = 0
        for ((doc, positions) in list) {
            writeVInt(packed, doc - lastDoc); lastDoc = doc            // doc gap, not doc id
            writeVInt(packed, positions.size)
            var lastPos = 0
            for (p in positions) { writeVInt(packed, p - lastPos); lastPos = p }   // position gaps
            writeVInt(noGaps, doc); writeVInt(noGaps, positions.size); positions.forEach { writeVInt(noGaps, it) }
            fixed += 4L * (2 + positions.size)
        }
    }
    val bytes = packed.toByteArray()
    println("%d terms: fixed-width %d bytes, vint %d, delta+vint %d (%.1fx smaller)".format(java.util.Locale.ROOT,
        index.size, fixed, noGaps.size(), bytes.size, fixed.toDouble() / bytes.size))

    // Decode everything again and compare: compression that loses a posting is a bug.
    val r = Reader(bytes)
    val ok = index.values.all { list ->
        val n = r.readVInt(); var doc = 0
        n == list.size && list.all { (d, positions) ->
            doc += r.readVInt()
            val count = r.readVInt(); var p = 0
            d == doc && count == positions.size && positions.all { p += r.readVInt(); p == it }
        }
    }
    println("decoded back to the same postings: $ok, ${r.at == bytes.size}")
}
