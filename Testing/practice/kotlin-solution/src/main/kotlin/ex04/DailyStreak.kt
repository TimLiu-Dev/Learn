package ex04

import java.time.Clock
import java.time.LocalDate

/**
 * Counts on how many days in a row the user opened the app.
 * Same day again: no change. The next day: one more. A missed day: back to 1.
 */
class DailyStreak(private val clock: Clock = Clock.systemDefaultZone()) {
    var days = 0
        private set
    private var lastVisit: LocalDate? = null

    fun recordVisit(): Int {
        val today = LocalDate.now(clock)
        days = when (lastVisit) {
            today -> days
            today.minusDays(1) -> days + 1
            else -> 1
        }
        lastVisit = today
        return days
    }
}
