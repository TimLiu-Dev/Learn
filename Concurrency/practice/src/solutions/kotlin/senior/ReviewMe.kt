package senior

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class PriceBoard(private val fetch: (String) -> Int) {
    private val prices = ConcurrentHashMap<String, Int>()
    private val listeners = CopyOnWriteArrayList<(String, Int) -> Unit>()

    /** 1. The check and the write are one step, so each product is fetched once. */
    fun price(product: String): Int = prices.computeIfAbsent(product) { fetch(it) }

    fun onChange(listener: (String, Int) -> Unit) { listeners.add(listener) }

    /** 2. The raise is atomic. 3. Listeners run without a lock, so they may do anything. */
    fun raise(product: String) {
        price(product)
        val new = prices.merge(product, 1, Int::plus)!!
        listeners.forEach { it(product, new) }
    }

    /** 4. No shared list: each step returns its own result. */
    fun cheaperThan(products: List<String>, max: Int): List<String> =
        products.parallelStream().filter { price(it) < max }.sorted().toList()
}
