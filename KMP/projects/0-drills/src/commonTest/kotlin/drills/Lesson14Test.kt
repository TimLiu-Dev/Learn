package drills

import kotlin.test.*

class Lesson14Test {
    private fun correct(days: List<Int>, today: Int): Int {
        val ticked = days.toSet()
        var day = if (today in ticked) today else today - 1
        var count = 0
        while (day in ticked) { count++; day-- }
        return count
    }

    private fun caught(broken: (List<Int>, Int) -> Int): Boolean =
        try { streakChecks(broken); false } catch (e: Exception) { true }

    @Test fun accepts_the_correct_version() = streakChecks(::correct)

    @Test fun catches_counting_every_tick() = assertTrue(caught { days, _ -> days.toSet().size })
    @Test fun catches_forgetting_the_grace_day() = assertTrue(caught { days, today ->
        if (today in days) correct(days, today) else 0
    })
    @Test fun catches_a_grace_period_that_is_too_long() = assertTrue(caught { days, today ->
        maxOf(correct(days, today), correct(days, today - 1))
    })
    @Test fun catches_assuming_sorted_input() = assertTrue(caught { days, today ->
        if (days.isEmpty() || days.last() < today - 1) 0
        else { var n = 1; while (n < days.size && days[days.size - n - 1] >= days[days.size - n] - 1 && days[days.size - n - 1] < days[days.size - n]) n++
            if (days != days.sorted()) n else correct(days, today) }
    })
    @Test fun catches_counting_duplicates() = assertTrue(caught { days, today ->
        val n = correct(days, today); if (n == 0) 0 else n + (days.size - days.toSet().size)
    })
    @Test fun catches_never_returning_zero() = assertTrue(caught { days, today -> maxOf(1, correct(days, today)) })
}
