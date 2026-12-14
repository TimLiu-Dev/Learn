package libsys.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlanTest {

    static final LocalDate DUE = LocalDate.of(2025, 1, 23);

    @ParameterizedTest(name = "returned {0} is {1} days late")
    @CsvSource({"2025-01-22, -1", "2025-01-23, 0", "2025-01-24, 1", "2025-02-23, 31"})
    void daysLateCountsFromTheDayAfterTheDueDate(LocalDate returned, long late) {
        // The legacy added 1, so a return ON the due date cost a day's fine.
        assertEquals(late, Plan.daysLate(DUE, returned));
    }

    @Test
    void noFineUntilLateThenPerDayCappedAtFiveDollars() {
        assertEquals(Money.ZERO, Plan.STANDARD.fineFor(0));
        assertEquals(Money.ofCents(25), Plan.STANDARD.fineFor(1));
        assertEquals(Money.ofCents(10), Plan.STUDENT.fineFor(1));
        assertEquals(Money.ofCents(500), Plan.STANDARD.fineFor(20));
        assertEquals(Money.ofCents(500), Plan.SENIOR.fineFor(400));
    }

    @ParameterizedTest(name = "{0} joining {1} pays {2} cents")
    @CsvSource({
        "STANDARD, 2025-01-01, 499",
        "STANDARD, 2025-01-03, 466",   // 499 * 29 / 31 = 466.8: truncated, not rounded to 467
        "STUDENT, 2025-01-31, 8",      // 250 * 1 / 31 = 8.06
        "FAMILY, 2024-02-29, 34",      // leap day: 999 * 1 / 29 = 34.4
        "SENIOR, 2025-04-16, 150"})    // 300 * 15 / 30
    void firstMonthIsProRataAndTruncated(Plan plan, LocalDate joined, long cents) {
        assertEquals(Money.ofCents(cents), plan.firstMonthFee(joined));
    }

    @Test
    void familiesGetAThirdRenewal() {
        assertEquals(3, Plan.FAMILY.maxRenewals());
        assertEquals(2, Plan.STANDARD.maxRenewals());
        assertEquals(2, Plan.STUDENT.maxRenewals());
        assertEquals(2, Plan.SENIOR.maxRenewals());
    }
}
