import java.io.ByteArrayOutputStream
import java.util.HexFormat

// The protobuf wire format by hand: a tiny writer, a tiny reader, checked against protobuf.dev's examples.
const val VARINT = 0
const val I64 = 1
const val LEN = 2
const val I32 = 5

class Writer {
    private val out = ByteArrayOutputStream()
    fun varint(value: Long): Writer {                   // 7 bits per byte, low bits first, top bit = "more"
        var v = value
        while (v and 0x7FL.inv() != 0L) { out.write(((v and 0x7F) or 0x80).toInt()); v = v ushr 7 }
        out.write(v.toInt())
        return this
    }
    fun tag(field: Int, wireType: Int) = varint((field.toLong() shl 3) or wireType.toLong())
    fun int32(field: Int, v: Int) = tag(field, VARINT).varint(v.toLong())       // negative: sign-extended to 64 bits
    fun sint32(field: Int, v: Int) = tag(field, VARINT).varint(((v shl 1) xor (v shr 31)).toUInt().toLong()) // ZigZag
    fun bytes(field: Int, b: ByteArray): Writer { tag(field, LEN).varint(b.size.toLong()); out.writeBytes(b); return this }
    fun string(field: Int, s: String) = bytes(field, s.toByteArray())
    fun packed(field: Int, vararg vs: Int) = bytes(field, Writer().apply { vs.forEach { varint(it.toLong()) } }.toBytes())
    fun toBytes(): ByteArray = out.toByteArray()
}

class Field(val number: Int, val wireType: Int, val varint: Long = 0, val bytes: ByteArray? = null)

fun read(b: ByteArray): List<Field> {                    // every record, known or not: the wire type says how to skip it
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
    fun take(n: Int) = b.copyOfRange(pos, pos + n).also { pos += n }
    return buildList {
        while (pos < b.size) {
            val tag = readVarint()
            val number = (tag ushr 3).toInt()
            when (val wt = (tag and 7).toInt()) {
                VARINT -> add(Field(number, wt, varint = readVarint()))
                LEN -> add(Field(number, wt, bytes = take(readVarint().toInt())))
                I64 -> add(Field(number, wt, bytes = take(8)))
                I32 -> add(Field(number, wt, bytes = take(4)))
                else -> throw IllegalArgumentException("unsupported wire type $wt")
            }
        }
    }
}

fun hex(b: ByteArray): String = HexFormat.ofDelimiter(" ").formatHex(b)

fun show(label: String, b: ByteArray, docs: String) =
    println("%-33s %-36s %s".format(label, hex(b), if (hex(b).replace(" ", "") == docs) "= protobuf.dev" else "DIFFERS from $docs"))

fun main() {
    show("Test1 { a: 150 }", Writer().int32(1, 150).toBytes(), "089601")
    show("Test2 { b: \"testing\" }", Writer().string(2, "testing").toBytes(), "120774657374696e67")
    show("Test3 { c: { a: 150 } }", Writer().bytes(3, Writer().int32(1, 150).toBytes()).toBytes(), "1a03089601")
    show("Test4 { d: \"hello\", e: [1,2,3] }", Writer().string(4, "hello").packed(5, 1, 2, 3).toBytes(), "220568656c6c6f2a03010203")
    println("int32  -2 -> " + hex(Writer().varint(-2).toBytes()))
    println("sint32 -2 -> " + hex(Writer().sint32(1, -2).toBytes()) + "   (tag 08, then ZigZag(-2) = 3)")

    // A newer server added field 3. An older reader that only knows fields 1 and 2 still parses it.
    val fromNewServer = Writer().int32(1, 7).string(2, "Dune").int32(3, 1965).toBytes()
    println("v2 bytes: " + hex(fromNewServer))
    for (f in read(fromNewServer)) {
        val known = when (f.number) {
            1 -> "id = ${f.varint}"
            2 -> "title = ${f.bytes!!.decodeToString()}"
            else -> "unknown field ${f.number} (wire type ${f.wireType}), kept, value ${f.varint}"
        }
        println("  v1 reader: $known")
    }
}
