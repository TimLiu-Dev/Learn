package dev.tally

import kotlin.test.Test
import kotlin.test.assertEquals

class M1StreakTest {
    private fun streak(today: Long, vararg days: Long) = Habit("1", "Read", days.toSet()).streak(today)

    @Test fun nothing_done() = assertEquals(0, streak(10))
    @Test fun counts_back_from_today() = assertEquals(3, streak(10, 8, 9, 10))
    @Test fun today_still_open_keeps_the_streak() = assertEquals(2, streak(10, 8, 9))
    @Test fun a_missed_day_resets() = assertEquals(0, streak(10, 6, 7, 8))
    @Test fun older_runs_do_not_count() = assertEquals(1, streak(10, 5, 6, 7, 10))
}
