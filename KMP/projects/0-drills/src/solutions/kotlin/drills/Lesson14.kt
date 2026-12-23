package drills

fun streakChecks(currentStreak: (days: List<Int>, today: Int) -> Int) {
    check(currentStreak(listOf(1, 2, 3), 3) == 3)
    check(currentStreak(emptyList(), 3) == 0) { "nothing ticked" }
    check(currentStreak(listOf(1, 2, 3), 4) == 3) { "today is not over yet" }
    check(currentStreak(listOf(1, 2, 3), 5) == 0) { "a full missed day ends the streak" }
    check(currentStreak(listOf(1, 2, 5, 6), 6) == 2) { "older runs do not count" }
    check(currentStreak(listOf(3, 1, 2), 3) == 3) { "order does not matter" }
    check(currentStreak(listOf(2, 3, 3), 3) == 2) { "duplicates count once" }
}
