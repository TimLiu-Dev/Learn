import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.GZIPOutputStream
import java.util.zip.Inflater

fun deflate(data: ByteArray, level: Int, strategy: Int = Deflater.DEFAULT_STRATEGY): ByteArray {
    val d = Deflater(level, true)            // nowrap = raw DEFLATE, no zlib header
    d.setStrategy(strategy)
    d.setInput(data)
    d.finish()
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (!d.finished()) out.write(buf, 0, d.deflate(buf))
    d.end()                                  // frees zlib's native memory
    return out.toByteArray()
}

fun inflate(packed: ByteArray, size: Int): ByteArray {
    val inf = Inflater(true)
    inf.setInput(packed)
    val out = ByteArray(size)
    var n = 0
    while (n < size) n += inf.inflate(out, n, size - n)
    inf.end()
    return out
}

fun main(args: Array<String>) {
    val text = File(args.getOrElse(0) { "rfc1951.txt" }).readBytes()
    println("rfc1951.txt: ${text.size} bytes")
    println("  Huffman only (no LZ77):  ${deflate(text, Deflater.DEFAULT_COMPRESSION, Deflater.HUFFMAN_ONLY).size}")
    for (level in listOf(Deflater.BEST_SPEED, 6, Deflater.BEST_COMPRESSION)) {
        val packed = deflate(text, level)
        println("  LZ77 + Huffman, level $level: ${packed.size}  round trip ${inflate(packed, text.size).contentEquals(text)}")
    }
    val gz = ByteArrayOutputStream()
    GZIPOutputStream(gz).use { it.write(text) }
    println("  gzip file (DEFLATE + 18-byte header/trailer): ${gz.size()}")
}
