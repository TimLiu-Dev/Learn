package ex23

import ex04.TestClock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class Ex23PriceCacheTest {

    // JUnit makes a new instance of this class for every test, so nothing here is shared.
    private var loadCount = 0
    private val start = Instant.parse("2027-03-01T12:00:00Z")
    private val clock = TestClock(start)
    private val cache = PriceCache(timeToLive = Duration.ofMinutes(5), clock) { sku ->
        loadCount++
        delay(30) // virtual time inside runTest: takes no real time
        if (sku == "tea") 450 else 1200
    }

    @Test
    fun `starts empty`() {
        assertThat(cache.size).isEqualTo(0)
    }

    @Test
    fun `the first read loads the price`() = runTest {
        assertThat(cache.price("tea")).isEqualTo(450)
        assertThat(loadCount).isEqualTo(1)
    }

    @Test
    fun `a second read uses the cache`() = runTest {
        cache.price("tea")
        clock.now = start + Duration.ofMinutes(5).minusMillis(1)

        assertThat(cache.price("tea")).isEqualTo(450)
        assertThat(loadCount).isEqualTo(1)
    }

    @Test
    fun `an expired price is loaded again`() = runTest {
        cache.price("tea")
        clock.now = start + Duration.ofMinutes(5)

        cache.price("tea")

        assertThat(loadCount).isEqualTo(2)
    }

    @Test
    fun `preload fills the cache in the background`() = runTest {
        cache.preload(this, "cup").join()

        assertThat(cache.size).isEqualTo(1)
        assertThat(cache.price("cup")).isEqualTo(1200)
        assertThat(loadCount).isEqualTo(1)
    }
}
