import java.util.zip.Deflater

// The sizes an eavesdropper sees: encryption hides the bytes, not how many there are.
fun compressedSize(data: ByteArray): Int {
    val d = Deflater(Deflater.BEST_COMPRESSION, true)
    d.setInput(data); d.finish()
    val buf = ByteArray(1024)
    var n = 0
    while (!d.finished()) n += d.deflate(buf)
    d.end()
    return n
}

// The victim's request: attacker-chosen text, then a secret cookie, compressed together.
fun request(attackerText: String) =
    "GET /search?q=$attackerText HTTP/1.1\r\nHost: bank.example\r\nCookie: session=7f3e9a\r\n\r\n".toByteArray()

fun main() {
    var known = "session="
    repeat(6) {
        val sizes = "0123456789abcdef".associateWith { c -> compressedSize(request(known + c)) }
        val best = sizes.minOf { it.value }
        val winners = sizes.filterValues { it == best }.keys
        val others = sizes.filterValues { it != best }.values.minOrNull()
        println("guess ${known}? -> $best bytes for '${winners.joinToString("")}', others >= $others")
        known += winners.first()
    }
    println("recovered: $known")
}
