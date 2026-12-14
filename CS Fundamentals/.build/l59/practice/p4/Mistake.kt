data class Window(val requests: Long, val errors: Long)

enum class Action { PAGE, TICKET, NONE }

fun burnRate(w: Window, slo: Double): Double =
    if (w.requests == 0L) 0.0 else (w.errors.toDouble() / w.requests) / (1 - slo)

fun budgetSpent(burn: Double, windowHours: Double, periodDays: Int = 30): Double =
    burn * windowHours / (periodDays * 24)

// The mistake: only the long windows. The page keeps firing for up to an hour after the fix.
fun decide(windows: Map<String, Window>, slo: Double): Action {
    fun burn(key: String) = burnRate(windows.getValue(key), slo)
    return when {
        burn("1h") > 14.4 || burn("6h") > 6.0 -> Action.PAGE
        burn("3d") > 1.0 -> Action.TICKET
        else -> Action.NONE
    }
}
