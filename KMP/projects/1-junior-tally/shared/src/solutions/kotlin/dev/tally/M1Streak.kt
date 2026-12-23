package dev.tally

fun Habit.streak(today: Long): Int {
    var day = if (today in doneDays) today else today - 1
    var count = 0
    while (day in doneDays) {
        count++
        day--
    }
    return count
}
