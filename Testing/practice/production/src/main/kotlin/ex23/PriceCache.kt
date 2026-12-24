package ex23

import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Remembers a price for [timeToLive], then loads it again. */
class PriceCache(
    private val timeToLive: Duration,
    private val clock: Clock = Clock.systemUTC(),
    private val load: suspend (sku: String) -> Int,
) {
    private class Entry(val cents: Int, val expiresAt: Instant)

    private val entries = mutableMapOf<String, Entry>()

    val size: Int get() = entries.size

    suspend fun price(sku: String): Int {
        val cached = entries[sku]
        if (cached != null && clock.instant() < cached.expiresAt) return cached.cents
        val cents = load(sku)
        entries[sku] = Entry(cents, clock.instant() + timeToLive)
        return cents
    }

    /** Fills the cache for later. Returns at once; the loading happens in [scope]. */
    fun preload(scope: CoroutineScope, sku: String): Job = scope.launch { price(sku) }
}
