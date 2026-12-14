import java.io.ByteArrayOutputStream
import java.io.File
// Exercise check (Part 3): Lucene's doc-delta trick. (gap shl 1) or 1 when freq == 1, else gap shl 1 then freq.
fun vint(out: ByteArrayOutputStream, value: Int) { var v = value; while (v >= 0x80) { out.write((v and 0x7F) or 0x80); v = v ushr 7 }; out.write(v) }
fun encode(docs: List<Pair<Int, Int>>, trick: Boolean): ByteArrayOutputStream {
    val out = ByteArrayOutputStream(); var last = 0
    for ((doc, freq) in docs) {
        val gap = doc - last; last = doc
        if (!trick) { vint(out, gap); vint(out, freq) }
        else if (freq == 1) vint(out, (gap shl 1) or 1) else { vint(out, gap shl 1); vint(out, freq) }
    }
    return out
}
fun main() {
    println("lucene example: " + encode(listOf(7 to 1, 11 to 3), true).toByteArray().joinToString(", "))
    val files = File("../../../projects/m2/corpus").listFiles()!!.filter { it.name.endsWith(".txt") }.sortedBy { it.name }
    val post = java.util.TreeMap<String, MutableList<Pair<Int, Int>>>()
    files.forEachIndexed { d, f -> Analyzer.terms(f.readText()).groupingBy { it }.eachCount().forEach { (t, n) -> post.getOrPut(t) { mutableListOf() } += d to n } }
    val plain = post.values.sumOf { encode(it, false).size() }; val trick = post.values.sumOf { encode(it, true).size() }
    val ones = post.values.sumOf { l -> l.count { it.second == 1 } }; val all = post.values.sumOf { it.size }
    println("doc+freq bytes: plain %d, with the trick %d; %d of %d postings have freq 1".format(plain, trick, ones, all))
}
