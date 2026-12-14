import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.CopyOnWriteArrayList

// A mini RPC: length-prefixed frames over TCP (L30), protobuf-style messages by hand,
// deadlines sent with every call, gRPC's status codes, and a v1 client talking to a v2 server.

// ---- wire format (Part 1) ----
const val VARINT = 0
const val LEN = 2

class Writer {
    private val out = ByteArrayOutputStream()
    fun varint(value: Long): Writer {
        var v = value
        while (v and 0x7FL.inv() != 0L) { out.write(((v and 0x7F) or 0x80).toInt()); v = v ushr 7 }
        out.write(v.toInt())
        return this
    }
    fun uint(field: Int, v: Long) = varint((field.toLong() shl 3) or VARINT.toLong()).varint(v)
    fun bytes(field: Int, b: ByteArray): Writer { varint((field.toLong() shl 3) or LEN.toLong()).varint(b.size.toLong()); out.writeBytes(b); return this }
    fun string(field: Int, s: String) = bytes(field, s.toByteArray())
    fun toBytes(): ByteArray = out.toByteArray()
}

class Field(val number: Int, val varint: Long = 0, val bytes: ByteArray = ByteArray(0)) {
    fun text() = bytes.decodeToString()
}

fun read(b: ByteArray): List<Field> {
    var pos = 0
    fun varint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val x = b[pos++].toInt() and 0xFF
            result = result or ((x and 0x7F).toLong() shl shift)
            if (x and 0x80 == 0) return result
            shift += 7
        }
    }
    return buildList {
        while (pos < b.size) {
            val tag = varint()
            val number = (tag ushr 3).toInt()
            when ((tag and 7).toInt()) {
                VARINT -> add(Field(number, varint = varint()))
                LEN -> { val n = varint().toInt(); add(Field(number, bytes = b.copyOfRange(pos, pos + n))); pos += n }
                else -> throw IllegalArgumentException("wire type ${tag and 7} not used here")
            }
        }
    }
}

// ---- framing (L30): 4-byte big-endian length, then the bytes ----
fun writeFrame(out: DataOutputStream, payload: ByteArray) {
    out.writeInt(payload.size)
    out.write(payload)
    out.flush()
}

fun readFrame(input: DataInputStream): ByteArray = ByteArray(input.readInt()).also { input.readFully(it) }

// Request  { string method = 1; uint32 timeout_ms = 2; bytes body = 3; }
// Response { uint32 code = 1; string message = 2; bytes body = 3; }
// GetBook  { uint32 id = 1; }
// Book v1  { uint32 id = 1; string title = 2; }   v2 adds { uint32 year = 3; }
enum class Code(val number: Int) { OK(0), INVALID_ARGUMENT(3), DEADLINE_EXCEEDED(4), NOT_FOUND(5), UNIMPLEMENTED(12) }

// ---- the v2 server ----
val serverLog = CopyOnWriteArrayList<String>()

fun reply(code: Code, message: String = "", body: ByteArray = ByteArray(0)) =
    Writer().uint(1, code.number.toLong()).string(2, message).bytes(3, body).toBytes()

fun handle(method: String, deadline: Long, body: ByteArray): ByteArray {
    val id = read(body).firstOrNull { it.number == 1 }?.varint ?: 0
    return when (method) {
        "Books/Get" -> when {
            id <= 0 -> reply(Code.INVALID_ARGUMENT, "id must be positive")
            id != 7L -> reply(Code.NOT_FOUND, "no book $id")
            else -> reply(Code.OK, body = Writer().uint(1, 7).string(2, "Dune").uint(3, 1965).toBytes())
        }
        "Books/Slow" -> {
            for (done in 0 until 300 step 10) {          // 300 ms of work, checking the deadline as it goes
                if (System.nanoTime() > deadline) {
                    serverLog += "server: Books/Slow passed its deadline after $done of 300 ms of work and stopped"
                    return reply(Code.DEADLINE_EXCEEDED, "deadline passed on the server")
                }
                Thread.sleep(10)
            }
            reply(Code.OK)
        }
        else -> reply(Code.UNIMPLEMENTED, "unknown method $method")
    }
}

fun serve(s: Socket) {
    try {
        s.use {
            val input = DataInputStream(s.getInputStream())
            val out = DataOutputStream(s.getOutputStream())
            while (true) {
                val req = read(readFrame(input))
                val received = System.nanoTime()
                val method = req.firstOrNull { it.number == 1 }?.text() ?: ""
                val timeoutMs = req.firstOrNull { it.number == 2 }?.varint ?: 0
                val body = req.firstOrNull { it.number == 3 }?.bytes ?: ByteArray(0)
                writeFrame(out, handle(method, received + timeoutMs * 1_000_000, body))
            }
        }
    } catch (e: IOException) { /* client closed the connection */ }
}

// ---- a v1 client ----
class Status(val code: Code, val message: String, val body: ByteArray) {
    override fun toString() = "$code (${code.number})" + if (message.isEmpty()) "" else ": $message"
}

fun call(port: Int, method: String, body: ByteArray, timeoutMs: Int): Status = try {
    Socket(InetAddress.getLoopbackAddress(), port).use { s ->
        s.soTimeout = timeoutMs                          // the client stops waiting at its deadline
        writeFrame(DataOutputStream(s.getOutputStream()),
            Writer().string(1, method).uint(2, timeoutMs.toLong()).bytes(3, body).toBytes())
        val fields = read(readFrame(DataInputStream(s.getInputStream())))
        val number = fields.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
        Status(Code.entries.first { it.number == number },
            fields.firstOrNull { it.number == 2 }?.text() ?: "",
            fields.firstOrNull { it.number == 3 }?.bytes ?: ByteArray(0))
    }
} catch (e: SocketTimeoutException) {
    Status(Code.DEADLINE_EXCEEDED, "no reply within $timeoutMs ms", ByteArray(0))
}

data class BookV1(val id: Long, val title: String, val unknownFields: List<Int>)

fun decodeBookV1(b: ByteArray): BookV1 {
    var id = 0L
    var title = ""
    val unknown = mutableListOf<Int>()
    for (f in read(b)) when (f.number) {
        1 -> id = f.varint
        2 -> title = f.text()
        else -> unknown += f.number                      // a newer field: skip it, don't fail
    }
    return BookV1(id, title, unknown)
}

fun getBook(id: Int) = Writer().uint(1, id.toLong()).toBytes()

fun main() {
    ServerSocket(0, 50, InetAddress.getLoopbackAddress()).use { server ->
        Thread.ofPlatform().daemon().start {
            while (true) {
                val s = try { server.accept() } catch (e: IOException) { break }
                Thread.ofVirtual().start { serve(s) }
            }
        }
        val port = server.localPort

        val ok = call(port, "Books/Get", getBook(7), 1000)
        val book = decodeBookV1(ok.body)
        println("Books/Get id=7   -> $ok $book")
        println("Books/Get id=99  -> ${call(port, "Books/Get", getBook(99), 1000)}")
        println("Books/Get id=0   -> ${call(port, "Books/Get", getBook(0), 1000)}")
        println("Books/Delete     -> ${call(port, "Books/Delete", getBook(7), 1000)}")
        val start = System.nanoTime()
        val slow = call(port, "Books/Slow", ByteArray(0), 100)
        println("Books/Slow       -> $slow, after ${(System.nanoTime() - start) / 1_000_000} ms")
        Thread.sleep(200)                                // let the server notice its deadline too
        serverLog.forEach(::println)

        // Compatibility: the v1 client must read the v2 server's Book, which has an extra field.
        val compatible = ok.code == Code.OK && book == BookV1(7, "Dune", listOf(3))
        println("compat: v1 client read a v2 Book with a new field 3 -> " + if (compatible) "PASS" else "FAIL")
    }
}
