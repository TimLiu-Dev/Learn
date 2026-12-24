package ex04

import java.time.LocalDate

/**
 * Counts on how many days in a row the user opened the app.
 * Same day again: no change. The next day: one more. A missed day: back to 1.
 *
 * This is the one file in kotlin-starter/src/main that you change. LocalDate.now() is a hidden
 * input: a test cannot decide what day it is. Give the class a java.time.Clock instead.
 */
class DailyStreak {
    var days = 0
        private set
    private var lastVisit: LocalDate? = null

    fun recordVisit(): Int {
        val today = LocalDate.now()
        days = when (lastVisit) {
            today -> days
            today.minusDays(1) -> days + 1
            else -> 1
        }
        lastVisit = today
        return days
    }
}
