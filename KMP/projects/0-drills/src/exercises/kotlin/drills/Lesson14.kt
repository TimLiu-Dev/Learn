package drills

/**
 * This time YOU write the test.
 *
 * currentStreak(days, today) counts consecutive ticked days ending today.
 * If today is not ticked yet, the streak ending yesterday still counts.
 * Days are plain day numbers, in any order, possibly with duplicates.
 *
 *   currentStreak([1, 2, 3], today = 3) == 3
 *   currentStreak([1, 2, 3], today = 4) == 3   (today is not over yet)
 *   currentStreak([1, 2, 3], today = 5) == 0
 *
 * Use check(...) to describe that behaviour. The drill runs your checks against one correct
 * implementation, which must pass, and six broken ones, which your checks must catch.
 */
fun streakChecks(currentStreak: (days: List<Int>, today: Int) -> Int) {
    check(currentStreak(listOf(1, 2, 3), 3) == 3)
    // TODO Lesson 14: add the cases that catch the broken versions
}
