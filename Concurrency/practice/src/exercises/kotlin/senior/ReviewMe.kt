package senior

/** A pull request with four concurrency bugs. Write a comment for each before you fix it. */
class PriceBoard(private val fetch: (String) -> Int) {
    private val prices = HashMap<String, Int>()
    private val listeners = ArrayList<(String, Int) -> Unit>()

    /** Loads a price on first use. Each product must be fetched only once. */
    fun price(product: String): Int {
        if (product !in prices) prices[product] = fetch(product)
        return prices[product]!!
    }

    fun onChange(listener: (String, Int) -> Unit) {
        synchronized(listeners) { listeners.add(listener) }
    }

    /** Raises a price by one and tells every listener. */
    fun raise(product: String) {
        val new = price(product) + 1
        prices[product] = new
        synchronized(listeners) { listeners.forEach { it(product, new) } }
    }

    /** Names of all products cheaper than max. */
    fun cheaperThan(products: List<String>, max: Int): List<String> {
        val result = ArrayList<String>()
        products.parallelStream().forEach { if (price(it) < max) result.add(it) }
        return result.sorted()
    }
}
