package foundations

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.LongAdder

class HitCounter {
    private val hits = ConcurrentHashMap<String, LongAdder>()
    private val claimed = ConcurrentHashMap.newKeySet<String>()

    fun hit(page: String) {
        hits.computeIfAbsent(page) { LongAdder() }.increment()
    }

    fun count(page: String): Long = hits[page]?.sum() ?: 0

    /** True for exactly one caller per coupon, however many threads try. */
    fun claim(coupon: String): Boolean = claimed.add(coupon)
}
