package katas

import java.util.Arrays
import java.util.Random

data class Event(val user: String, val page: String)

// 1,000,000 page views: pages Zipf-distributed over 50,000, users uniform over 200,000.
fun clickstream(n: Int, seed: Long): Sequence<Event> = sequence {
    val rnd = Random(seed)
    val cdf = DoubleArray(50_000)
    var sum = 0.0
    for (r in 1..cdf.size) { sum += 1.0 / r; cdf[r - 1] = sum }
    repeat(n) {
        val i = Arrays.binarySearch(cdf, rnd.nextDouble() * sum)
        yield(Event("user-" + rnd.nextInt(200_000), "/page/" + ((if (i >= 0) i else -i - 1) + 1)))
    }
}

fun main() {
    val hitters = HeavyHitters(k = 10)
    val users = Hll(14)
    val exactPages = HashMap<String, Int>()
    val exactUsers = HashSet<String>()
    for (e in clickstream(1_000_000, 5)) {
        hitters.add(e.page); users.add(e.user)
        exactPages.merge(e.page, 1, Int::plus); exactUsers += e.user
    }
    val exactTop = exactPages.entries.sortedByDescending { it.value }.take(10).map { it.key }.toSet()
    println("top pages (estimate / exact):")
    for ((page, est) in hitters.top()) println("  %-10s %6d / %6d".format(page, est, exactPages.getValue(page)))
    println("top-10 recall: ${hitters.top().count { it.first in exactTop }} of 10")
    val est = users.estimate()
    println("distinct users: %.0f estimated, %d exact, error %+.2f%%".format(est, exactUsers.size, 100 * (est - exactUsers.size) / exactUsers.size))
}
