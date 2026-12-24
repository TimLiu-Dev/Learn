package ex04

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Exercise 4. The code under test: kotlin-starter/src/main/kotlin/ex04/DailyStreak.kt (this one you change). */
class Ex04DailyStreakTest {

    // This is about all you can test today: the test cannot make it tomorrow.
    @Test
    fun `the first visit starts a streak of one`() {
        assertThat(DailyStreak().recordVisit()).isEqualTo(1)
    }

    // TODO 1: give DailyStreak a constructor parameter `clock: Clock = Clock.systemDefaultZone()`
    //  and use LocalDate.now(clock). The default keeps existing callers working.

    // TODO 2: use TestClock (in this folder) and test:
    //  - a second visit on the same day changes nothing (which streak length shows that it did not go back to 1?)
    //  - 23:59:59 and then 00:00:00 count as two days
    //  - a missed day starts again at 1
    //  - days is 0 before the first visit
    //  - midnight is the user's midnight: use a TestClock with ZoneId.of("Asia/Tokyo")
}
