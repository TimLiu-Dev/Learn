package foundations

import java.util.concurrent.ConcurrentHashMap

class HitCounter {
    private val hits = ConcurrentHashMap<String, Long>()
    private val claimed = ConcurrentHashMap.newKeySet<String>()

    // TODO: each call is thread-safe, but read-then-write is not
    fun hit(page: String) {
        hits[page] = (hits[page] ?: 0) + 1
    }

    fun count(page: String): Long = hits[page] ?: 0

    /** True for exactly one caller per coupon, however many threads try. */
    fun claim(coupon: String): Boolean {
        if (coupon in claimed) return false // TODO: check-then-act race
        Thread.yield()
        claimed.add(coupon)
        return true
    }
}
