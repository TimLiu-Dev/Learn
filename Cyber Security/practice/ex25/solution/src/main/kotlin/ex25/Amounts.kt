package ex25

object Amounts {
    const val MAX_CENTS = 100_000_000L

    // At most 9 digits, so the number always fits, and there is nothing to try again and again.
    private val amount = Regex("([0-9]{1,9})(?:[.,]([0-9]{1,2}))?")

    fun parse(text: String): Long? {
        val match = amount.matchEntire(text.trim()) ?: return null
        val (whole, part) = match.destructured
        val cents = whole.toLong() * 100 + part.padEnd(2, '0').toLong()
        return cents.takeIf { it <= MAX_CENTS }
    }

    fun format(cents: Long): String = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

    fun writeLine(fields: List<String>): String = fields.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }

    fun readLine(line: String): List<String>? {
        val fields = mutableListOf<String>()
        var i = 0
        while (true) {
            val field = StringBuilder()
            if (i < line.length && line[i] == '"') {
                i++
                while (true) {
                    if (i >= line.length) return null   // the closing quote is missing
                    if (line[i] == '"') {
                        if (line.getOrNull(i + 1) != '"') break
                        i++                              // "" stands for one quote
                    }
                    field.append(line[i++])
                }
                i++                                      // the closing quote
                if (i < line.length && line[i] != ',') return null
            } else {
                while (i < line.length && line[i] != ',') {
                    if (line[i] == '"') return null
                    field.append(line[i++])
                }
            }
            fields += field.toString()
            if (i >= line.length) return fields
            i++                                          // the comma
        }
    }
}
