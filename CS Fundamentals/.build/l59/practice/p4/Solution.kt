data class Window(val requests: Long, val errors: Long)

enum class Action { PAGE, TICKET, NONE }

fun burnRate(w: Window, slo: Double): Double =
    if (w.requests == 0L) 0.0 else (w.errors.toDouble() / w.requests) / (1 - slo)

fun budgetSpent(burn: Double, windowHours: Double, periodDays: Int = 30): Double =
    burn * windowHours / (periodDays * 24)

fun decide(windows: Map<String, Window>, slo: Double): Action {
    fun burn(key: String) = burnRate(windows.getValue(key), slo)
    // Both windows must agree: the long one proves it matters, the short one proves it's still happening.
    fun both(long: String, short: String, threshold: Double) = burn(long) > threshold && burn(short) > threshold
    return when {
        both("1h", "5m", 14.4) || both("6h", "30m", 6.0) -> Action.PAGE
        both("3d", "6h", 1.0) -> Action.TICKET
        else -> Action.NONE
    }
}
