fun timeoutHeader(deadlineMs: Long, nowMs: Long): String? =
    TODO("remaining = deadline - now; null if <= 0; pick the finest unit whose value fits in 8 digits")

fun parseTimeout(value: String): Long =
    TODO("split digits from the unit letter; validate; convert to nanoseconds")
