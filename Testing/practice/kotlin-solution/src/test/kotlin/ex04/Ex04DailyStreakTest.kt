package ex04

import java.time.Instant
import java.time.ZoneId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class Ex04DailyStreakTest {

    private val clock = TestClock(Instant.parse("2027-03-01T12:00:00Z"))
    private val streak = DailyStreak(clock)

    private fun visitAt(time: String): Int {
        clock.now = Instant.parse(time)
        return streak.recordVisit()
    }

    @Test
    fun `starts at zero before the first visit`() {
        assertThat(streak.days).isEqualTo(0)
    }

    @Test
    fun `the first visit starts a streak of one`() {
        assertThat(streak.recordVisit()).isEqualTo(1)
        assertThat(streak.days).isEqualTo(1)
    }

    @Test
    fun `a second visit on the same day changes nothing`() {
        // The streak is 2 on purpose: with 1 the test could not tell "no change" from "back to 1".
        visitAt("2027-03-01T12:00:00Z")
        visitAt("2027-03-02T00:00:00Z")

        assertThat(visitAt("2027-03-02T23:59:59Z")).isEqualTo(2)
    }

    @Test
    fun `two visits around midnight count as two days`() {
        visitAt("2027-03-01T23:59:59Z")

        assertThat(visitAt("2027-03-02T00:00:00Z")).isEqualTo(2)
    }

    @Test
    fun `a missed day starts again at one`() {
        visitAt("2027-03-01T12:00:00Z")
        visitAt("2027-03-02T12:00:00Z")

        assertThat(visitAt("2027-03-04T12:00:00Z")).isEqualTo(1)
    }

    @Test
    fun `midnight is the user's midnight, not the server's`() {
        val tokyoClock = TestClock(Instant.parse("2027-03-01T14:59:00Z"), ZoneId.of("Asia/Tokyo")) // 23:59 in Tokyo
        val tokyoStreak = DailyStreak(tokyoClock)
        tokyoStreak.recordVisit()

        tokyoClock.now = Instant.parse("2027-03-01T15:01:00Z") // 00:01 the next day in Tokyo

        assertThat(tokyoStreak.recordVisit()).isEqualTo(2)
    }
}
