// Evidence-based forecasting: replay your own estimating history on a new plan, many times.
import java.util.Random

data class Done(val task: String, val estimateH: Double, val actualH: Double)
data class Slice(val name: String, val estimateH: Double)

// An illustrative record, not real data: keep your own (estimate before you start, actual after).
val history = listOf(
    Done("router", 3.0, 4.5), Done("JSON + validation", 2.0, 2.0), Done("SQLite stores", 4.0, 6.5),
    Done("contract tests", 2.0, 1.5), Done("lend race fix", 2.0, 5.0), Done("cache", 3.0, 3.5),
    Done("rate limiter", 2.0, 1.5), Done("access log", 1.5, 2.0), Done("shutdown", 1.0, 2.5),
    Done("load test", 3.0, 4.0),
)

// The next piece of work, sliced so that each slice ships on its own.
val plan = listOf(
    Slice("generate project + wiring", 2.0), Slice("GET /books/{id}", 2.0), Slice("POST /loans", 3.0),
    Slice("Problem Details", 1.0), Slice("@SpringBootTest", 2.0), Slice("compare + write-up", 2.0),
)

fun percentile(sorted: DoubleArray, p: Double): Double = sorted[Math.ceil(p * sorted.size).toInt() - 1]  // nearest rank

fun main() {
    val ratios = history.map { it.actualH / it.estimateH }.sorted()
    val naive = plan.sumOf { it.estimateH }
    val rng = Random(42)                                  // java.util.Random: same numbers in both languages
    val runs = DoubleArray(10_000) { plan.sumOf { it.estimateH * ratios[rng.nextInt(ratios.size)] } }.apply { sort() }
    println("plan: ${plan.size} slices, %.1f h if every estimate is right".format(naive))
    println("history: ${history.size} tasks, actual/estimate from %.2fx to %.2fx".format(ratios.first(), ratios.last()))
    println("simulated ${runs.size} runs of the plan:")
    for (p in listOf(0.5, 0.8, 0.9)) println("  %2d%% of runs finish within %.1f h".format((p * 100).toInt(), percentile(runs, p)))
}
