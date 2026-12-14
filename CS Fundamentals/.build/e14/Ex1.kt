import java.io.ByteArrayOutputStream

// Schema evolution, three ways. Book v1 { uint32 id = 1; string title = 2; }
fun ByteArrayOutputStream.varint(value: Long) {
    var v = value
    while (v and 0x7FL.inv() != 0L) { write(((v and 0x7F) or 0x80).toInt()); v = v ushr 7 }
    write(v.toInt())
}
fun ByteArrayOutputStream.uint(field: Int, v: Long) { varint(field.toLong() shl 3); varint(v) }
fun ByteArrayOutputStream.string(field: Int, s: String) {
    val b = s.toByteArray()
    varint((field.toLong() shl 3) or 2); varint(b.size.toLong()); writeBytes(b)
}

// A v1 reader: field 1 is the id, field 2 is the title, anything else is skipped.
fun readV1(b: ByteArray): Map<String, Any> {
    val book = linkedMapOf<String, Any>("id" to 0L, "title" to "")   // proto3 defaults: 0 and ""
    var pos = 0
    fun readVarint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val x = b[pos++].toInt() and 0xFF
            result = result or ((x and 0x7F).toLong() shl shift)
            if (x and 0x80 == 0) return result
            shift += 7
        }
    }
    while (pos < b.size) {
        val tag = readVarint()
        val field = (tag ushr 3).toInt()
        when ((tag and 7).toInt()) {
            0 -> { val v = readVarint(); if (field == 1) book["id"] = v }
            2 -> {
                val n = readVarint().toInt()
                val s = String(b, pos, n)
                pos += n
                if (field == 2) book["title"] = s
            }
        }
    }
    return book
}

fun main() {
    val v0 = ByteArrayOutputStream().apply { uint(1, 7) }                  // an old writer that never set the title
    println("field missing     -> " + readV1(v0.toByteArray()))
    val v2 = ByteArrayOutputStream().apply { uint(1, 7); string(2, "Dune"); uint(3, 1965) }   // v2 added uint32 year = 3
    println("field added (3)   -> " + readV1(v2.toByteArray()))
    val v3 = ByteArrayOutputStream().apply { uint(1, 7); string(2, "978-0441013593") }        // v3 REUSED 2 for string isbn
    println("number 2 reused   -> " + readV1(v3.toByteArray()))
}
