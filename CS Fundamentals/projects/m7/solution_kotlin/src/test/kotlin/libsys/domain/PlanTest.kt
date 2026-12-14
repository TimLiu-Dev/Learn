package libsys.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class PlanTest {

    @ParameterizedTest(name = "returned {0} is {1} days late")
    @CsvSource("2025-01-22, -1", "2025-01-23, 0", "2025-01-24, 1", "2025-02-23, 31")
    fun `days late count from the day after the due date`(returned: LocalDate, late: Long) {
        // The legacy added 1, so a return ON the due date cost a day's fine.
        assertEquals(late, Plan.daysLate(LocalDate.of(2025, 1, 23), returned))
    }

    @Test
    fun `no fine until late, then per day, capped at five dollars`() {
        assertEquals(Money.ZERO, Plan.STANDARD.fineFor(0))
        assertEquals(Money(25), Plan.STANDARD.fineFor(1))
        assertEquals(Money(10), Plan.STUDENT.fineFor(1))
        assertEquals(Money(500), Plan.STANDARD.fineFor(20))
        assertEquals(Money(500), Plan.SENIOR.fineFor(400))
    }

    @ParameterizedTest(name = "{0} joining {1} pays {2} cents")
    @CsvSource(
        "STANDARD, 2025-01-01, 499",
        "STANDARD, 2025-01-03, 466", // 499 * 29 / 31 = 466.8: truncated, not rounded to 467
        "STUDENT, 2025-01-31, 8",
        "FAMILY, 2024-02-29, 34",
        "SENIOR, 2025-04-16, 150",
    )
    fun `first month is pro rata and truncated`(plan: Plan, joined: LocalDate, cents: Long) {
        assertEquals(Money(cents), plan.firstMonthFee(joined))
    }

    @Test
    fun `families get a third renewal`() {
        assertEquals(listOf(2, 2, 2, 3), Plan.entries.map { it.maxRenewals })
    }
}
