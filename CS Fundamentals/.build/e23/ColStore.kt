import java.io.*
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardOpenOption.READ
import java.util.Locale

// colstore gen <csv> <rows>                      write a seeded CSV of events
// colstore load <csv> <file>                     encode it into one column file (a Parquet-shaped toy)
// colstore query <file> <country|event_type> [fromTs toTs]
//     SELECT g, COUNT(*), SUM(amount) WHERE ts BETWEEN from AND to GROUP BY g ORDER BY g
// File: "CST1" | column chunks, row group by row group | footer | footer length (int) | "CST1"
const val MAGIC = 0x43535431                                          // "CST1"
val COLUMNS = listOf("ts", "user_id", "country", "event_type", "amount")
const val GROUP = 65_536                                              // rows per row group

// One chunk: base value, bit width, bit-packed offsets. ts stores deltas from the previous row instead.
fun writeChunk(out: DataOutputStream, values: LongArray, delta: Boolean) {
    val v = if (delta) LongArray(values.size) { if (it == 0) 0 else values[it] - values[it - 1] } else values
    val base = if (delta) values[0] else v.min()
    val offsets = if (delta) v else LongArray(v.size) { v[it] - base }
    val bits = BitPack.width(offsets.max())
    val words = BitPack.pack(offsets, bits)
    out.writeLong(base); out.writeByte(bits); out.writeInt(words.size)
    for (w in words) out.writeLong(w)
}

fun readChunk(buf: ByteBuffer, n: Int, delta: Boolean): LongArray {
    val base = buf.long; val bits = buf.get().toInt(); val words = LongArray(buf.int) { buf.long }
    val out = LongArray(n)
    var prev = base
    for (i in 0 until n) {
        val x = BitPack.get(words, bits, i)
        out[i] = if (delta) (if (i == 0) base else prev + x).also { prev = it } else base + x
    }
    return out
}

class ChunkMeta(val offset: Long, val length: Int, val min: Long, val max: Long)

class Footer(val rows: Int, val dicts: Map<String, List<String>>, val chunks: List<List<ChunkMeta>>) {   // [rowGroup][column]
    fun write(out: DataOutputStream) {
        out.writeInt(rows)
        for (c in listOf("country", "event_type")) { val d = dicts.getValue(c); out.writeInt(d.size); d.forEach(out::writeUTF) }
        out.writeInt(chunks.size)
        for (group in chunks) for (m in group) { out.writeLong(m.offset); out.writeInt(m.length); out.writeLong(m.min); out.writeLong(m.max) }
    }
    companion object {
        fun read(input: DataInputStream): Footer {
            val rows = input.readInt()
            val dicts = listOf("country", "event_type").associateWith { List(input.readInt()) { input.readUTF() } }
            val chunks = List(input.readInt()) { List(COLUMNS.size) { ChunkMeta(input.readLong(), input.readInt(), input.readLong(), input.readLong()) } }
            return Footer(rows, dicts, chunks)
        }
    }
}

fun gen(csv: File, rows: Int) {
    val e = Events(rows)
    csv.bufferedWriter().use { w ->
        w.write("ts,user_id,country,event_type,amount\n")
        for (i in 0 until rows) w.write("${e.ts[i]},${e.user[i]},${Events.COUNTRIES[e.country[i]]},${Events.TYPES[e.type[i]]},${e.amount[i]}\n")
    }
    println("wrote %,d rows, %,d bytes".format(Locale.ROOT, rows, csv.length()))
}

fun load(csv: File, file: File) {
    val t0 = System.nanoTime()
    val cols = List(COLUMNS.size) { LongArrayList() }
    val dicts = listOf("country", "event_type").associateWith { LinkedHashMap<String, Long>() }
    csv.bufferedReader().useLines { lines ->
        lines.drop(1).forEach { line ->
            val f = line.split(',')
            cols[0].add(f[0].toLong()); cols[1].add(f[1].toLong())
            cols[2].add(dicts.getValue("country").getOrPut(f[2]) { dicts.getValue("country").size.toLong() })      // dictionary code
            cols[3].add(dicts.getValue("event_type").getOrPut(f[3]) { dicts.getValue("event_type").size.toLong() })
            cols[4].add(f[4].toLong())
        }
    }
    val rows = cols[0].size
    val meta = ArrayList<List<ChunkMeta>>()
    val counter = CountingStream(FileOutputStream(file).buffered())
    DataOutputStream(counter).use { out ->
        out.writeInt(MAGIC)
        for (from in 0 until rows step GROUP) {
            val to = minOf(rows, from + GROUP)
            meta += COLUMNS.indices.map { c ->
                val values = cols[c].slice(from, to)
                val start = counter.count                                    // DataOutputStream doesn't buffer
                writeChunk(out, values, delta = c == 0)
                ChunkMeta(start, (counter.count - start).toInt(), values.min(), values.max())    // the zone map
            }
        }
        val footerStart = counter.count
        Footer(rows, dicts.mapValues { it.value.keys.toList() }, meta).write(out)
        out.writeInt((counter.count - footerStart).toInt()); out.writeInt(MAGIC)
    }
    println("loaded %,d rows into %d row groups: %,d bytes (CSV %,d) in %d ms".format(Locale.ROOT,
        rows, meta.size, file.length(), csv.length(), (System.nanoTime() - t0) / 1_000_000))
}

fun query(file: File, groupBy: String, from: Long, to: Long): Pair<List<String>, String> {
    FileChannel.open(file.toPath(), READ).use { ch ->
        val tail = ByteBuffer.allocate(8); ch.read(tail, ch.size() - 8); tail.flip()
        val footerLen = tail.int
        check(tail.int == MAGIC) { "$file is not a colstore file" }
        val fb = ByteBuffer.allocate(footerLen); ch.read(fb, ch.size() - 8 - footerLen)
        val footer = Footer.read(DataInputStream(ByteArrayInputStream(fb.array())))
        val g = COLUMNS.indexOf(groupBy)
        val names = footer.dicts.getValue(groupBy)
        val count = LongArray(names.size); val sum = LongArray(names.size)
        var groupsRead = 0; var bytesRead = 0L
        footer.chunks.forEachIndexed { rg, cols ->
            if (cols[0].max < from || cols[0].min > to) return@forEachIndexed       // zone map: skip the row group
            groupsRead++
            val n = minOf(GROUP, footer.rows - rg * GROUP)
            fun col(c: Int, delta: Boolean = false): LongArray {                     // read only the chunks we need
                val buf = ByteBuffer.allocate(cols[c].length); ch.read(buf, cols[c].offset); buf.flip()
                bytesRead += cols[c].length
                return readChunk(buf, n, delta)
            }
            val ts = col(0, delta = true); val key = col(g); val amount = col(4)
            for (i in 0 until n) if (ts[i] in from..to) { count[key[i].toInt()]++; sum[key[i].toInt()] += amount[i] }
        }
        val rows = names.indices.filter { count[it] > 0 }.sortedBy { names[it] }.map { "${names[it]}|${count[it]}|${sum[it]}" }
        return rows to "row groups read %d of %d, %,d of %,d bytes".format(Locale.ROOT, groupsRead, footer.chunks.size, bytesRead, ch.size())
    }
}

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        "gen" -> gen(File(args[1]), args[2].toInt())
        "load" -> load(File(args[1]), File(args[2]))
        "query" -> {
            val from = args.getOrNull(3)?.toLong() ?: Long.MIN_VALUE
            val to = args.getOrNull(4)?.toLong() ?: Long.MAX_VALUE
            val times = ArrayList<Double>()
            var result = emptyList<String>() to ""
            repeat(5) { val t = System.nanoTime(); result = query(File(args[1]), args[2], from, to); times += (System.nanoTime() - t) / 1e6 }
            result.first.forEach(::println)
            println("%s; first run %.1f ms, best of 5 %.1f ms".format(Locale.ROOT, result.second, times[0], times.min()))
        }
        else -> { System.err.println("usage: colstore gen <csv> <rows> | load <csv> <file> | query <file> <country|event_type> [from to]"); kotlin.system.exitProcess(2) }
    }
}

// Small helpers: a growable primitive list, and a stream that counts bytes so chunks know their offsets.
class LongArrayList {
    private var a = LongArray(1024); var size = 0; private set
    fun add(v: Long) { if (size == a.size) a = a.copyOf(size * 2); a[size++] = v }
    fun slice(from: Int, to: Int): LongArray = a.copyOfRange(from, to)
}

class CountingStream(private val target: OutputStream) : FilterOutputStream(target) {
    var count = 0L; private set
    override fun write(b: Int) { target.write(b); count++ }
    override fun write(b: ByteArray, off: Int, len: Int) { target.write(b, off, len); count += len }
}
