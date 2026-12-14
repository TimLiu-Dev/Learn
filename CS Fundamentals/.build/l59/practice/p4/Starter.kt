data class Window(val requests: Long, val errors: Long)

enum class Action { PAGE, TICKET, NONE }

fun burnRate(w: Window, slo: Double): Double {
    TODO("error rate / error budget")
}

fun budgetSpent(burn: Double, windowHours: Double, periodDays: Int = 30): Double {
    TODO("burn rate x window / period")
}

fun decide(windows: Map<String, Window>, slo: Double): Action {
    TODO("two page rules, one ticket rule; each needs a long AND a short window")
}
