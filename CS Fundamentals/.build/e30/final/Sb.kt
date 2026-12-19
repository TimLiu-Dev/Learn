// sb.c ported: a CharArray with a '\u0000' after the text, grown by doubling.
class CStringBuilder(private val seededBug: Boolean = false) {
    var buf = CharArray(8)
        private set
    var len = 0
        private set

    fun append(t: String) {
        val n = t.length
        val tooSmall = if (seededBug) len + n > buf.size else len + n + 1 > buf.size
        if (tooSmall) {
            var cap = buf.size
            while (len + n + 1 > cap) cap *= 2
            buf = buf.copyOf(cap)                    // realloc: copy, and the old array becomes garbage
        }
        t.toCharArray().copyInto(buf, len)
        len += n
        buf[len] = '\u0000'                         // the seeded bug overflows here
    }

    override fun toString() = String(buf, 0, len)
}

fun main() {
    var checks = 0
    fun check(cond: Boolean) { check(cond) { "check ${checks + 1} failed" }; checks++ }

    val s = CStringBuilder()
    check(s.toString() == "")
    s.append("12345678")                             // exactly fills 8: needs a grow for the terminator
    check(s.len == 8 && s.toString() == "12345678")
    s.append("")
    check(s.len == 8)
    repeat(100) { s.append("ab") }
    check(s.len == 208 && s.buf.size >= 209 && s.buf[208] == '\u0000')
    check(s.toString().startsWith("12345678abab"))
    println("all $checks checks passed")

    try {
        CStringBuilder(seededBug = true).append("12345678")
    } catch (e: ArrayIndexOutOfBoundsException) {
        println("seeded bug: $e")
    }
}
