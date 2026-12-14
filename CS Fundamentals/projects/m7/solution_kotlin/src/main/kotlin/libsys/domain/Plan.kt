package libsys.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Membership plans. Every number the legacy scattered across five copy-pasted if-chains
 * (and one Constants interface that disagreed with all of them) lives here, once.
 */
enum class Plan(feeCents: Long, val maxLoans: Int, private val loanDays: Long, fineCents: Long, val maxRenewals: Int) {
    STANDARD(499, 5, 21, 25, 2),
    STUDENT(250, 3, 14, 10, 2),
    SENIOR(300, 5, 28, 10, 2),
    FAMILY(999, 10, 21, 25, 3);

    val monthlyFee = Money(feeCents)
    private val finePerDay = Money(fineCents)

    fun dueDateFrom(day: LocalDate): LocalDate = day.plusDays(loanDays)

    /** Pro rata from the joining day, inclusive; truncated to the cent, NOT rounded (the legacy's comment lied). */
    fun firstMonthFee(joined: LocalDate): Money {
        val length = joined.lengthOfMonth()
        return Money(monthlyFee.cents * (length - joined.dayOfMonth + 1) / length)
    }

    fun fineFor(daysLate: Long): Money = if (daysLate <= 0) Money.ZERO else minOf(finePerDay * daysLate, FINE_CAP)

    companion object {
        /** Per loan, whatever the plan. (Constants.MAX_FINE said 10.00; the code always used 5.00.) */
        val FINE_CAP = Money(500)

        /**
         * Case-insensitive like the legacy, which used Java's toUpperCase() with the DEFAULT locale.
         * Kotlin's uppercase() uses Locale.ROOT, so we say which one we mean (pinned by the golden master).
         */
        fun parse(text: String): Plan? = entries.firstOrNull { it.name == text.uppercase(Locale.getDefault()) }

        /** Days late: returned on the due date is 0, the day after is 1. */
        fun daysLate(due: LocalDate, on: LocalDate): Long = ChronoUnit.DAYS.between(due, on)
    }
}
