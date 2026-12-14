fun timeoutHeader(deadlineMs: Long, nowMs: Long): String? {
    val ms = deadlineMs - nowMs
    if (ms <= 0) return null
    return "${ms}m"                                           // forgets the 8-digit limit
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
