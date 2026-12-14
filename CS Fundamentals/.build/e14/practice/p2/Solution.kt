const val MAX = 99_999_999L                                   // 8 digits

fun timeoutHeader(deadlineMs: Long, nowMs: Long): String? {
    val ms = deadlineMs - nowMs
    if (ms <= 0) return null                                  // already late: don't even send the call
    val units = listOf("m" to 1L, "S" to 1_000L, "M" to 60_000L, "H" to 3_600_000L)
    for ((unit, size) in units) {
        val value = ms / size                                 // rounds down: never promise more time than we'll wait
        if (value <= MAX) return "$value$unit"
    }
    error("deadline too far away")
}

fun parseTimeout(value: String): Long {
    val digits = value.dropLast(1)
    require(digits.length in 1..8 && digits.all { it.isDigit() }) { "bad timeout value: $value" }
    val nanosPerUnit = when (value.last()) {
        'H' -> 3_600_000_000_000L
        'M' -> 60_000_000_000L
        'S' -> 1_000_000_000L
        'm' -> 1_000_000L
        'u' -> 1_000L
        'n' -> 1L
        else -> throw IllegalArgumentException("bad timeout unit: $value")
    }
    return digits.toLong() * nanosPerUnit
}
