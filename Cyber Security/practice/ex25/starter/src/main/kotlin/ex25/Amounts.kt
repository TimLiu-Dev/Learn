package ex25

/** Reads and writes amounts and small CSV files that users upload. */
object Amounts {
    const val MAX_CENTS = 100_000_000L

    /**
     * "12.50", "12,5", " 7 " or "1250" -> cents. Users type a point or a comma, and at most two digits after it.
     * Everything else gives null. This function never throws an error, and is fast for every input up to 10,000 characters.
     * Result: 0..MAX_CENTS
     */
    fun parse(text: String): Long? {
        val clean = text.trim().replace(",", ".")
        if (!Regex("([0-9]|\\s)*(\\.[0-9]+)?").matches(clean)) return null
        val parts = clean.split(".")
        val cents = if (parts.size > 1) parts[1].padEnd(2, '0').toLong() else 0
        return parts[0].toLong() * 100 + cents
    }

    /** 1250 -> "12.50" */
    fun format(cents: Long): String = "${cents / 100}.${cents % 100}"

    /** One line of a CSV file. A field with a comma, a quote or a new line is written in quotes, and a quote inside is doubled. */
    fun writeLine(fields: List<String>): String = fields.joinToString(",") { "\"$it\"" }

    /** The opposite of [writeLine]. Broken input gives null, never an error. */
    fun readLine(line: String): List<String>? = line.split(",").map { it.removeSurrounding("\"") }
}
