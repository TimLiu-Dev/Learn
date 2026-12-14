import java.util.Random

// Ten million web-shop events as columns, generated with a fixed seed so every run sees the same data.
class Events(val n: Int, seed: Long = 7) {
    companion object {
        val COUNTRIES = listOf("US", "IN", "BR", "DE", "GB", "FR", "JP", "CA", "AU", "MX", "ES", "NZ")
        private val COUNTRY_WEIGHTS = intArrayOf(30, 15, 10, 8, 8, 6, 6, 5, 4, 4, 3, 1)
        val TYPES = listOf("view", "click", "cart", "purchase")
        private val TYPE_WEIGHTS = intArrayOf(70, 20, 6, 4)
        const val START = 1_793_491_200_000L                       // 2026-11-01T00:00:00Z in milliseconds

        private fun pick(rnd: Random, weights: IntArray): Int {
            var r = rnd.nextInt(weights.sum())
            for (i in weights.indices) { r -= weights[i]; if (r < 0) return i }
            error("unreachable")
        }
    }

    val ts = LongArray(n)          // milliseconds, ascending: events arrive in time order
    val user = IntArray(n)         // 1..100,000
    val country = IntArray(n)      // index into COUNTRIES
    val type = IntArray(n)         // index into TYPES
    val amount = LongArray(n)      // cents; 0 unless the event is a purchase

    init {
        val rnd = Random(seed)
        var t = START
        for (i in 0 until n) {
            t += rnd.nextInt(519)
            ts[i] = t
            user[i] = 1 + rnd.nextInt(100_000)
            country[i] = pick(rnd, COUNTRY_WEIGHTS)
            type[i] = pick(rnd, TYPE_WEIGHTS)
            amount[i] = if (type[i] == 3) 100L + rnd.nextInt(19_901) else 0L
        }
    }
}
