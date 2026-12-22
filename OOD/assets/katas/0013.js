window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0013'] = {
  starter: String.raw`
sealed interface TripEvent {
    data class Matched(val tripId: Int, val rider: String, val driver: String) : TripEvent
    data class Completed(val tripId: Int, val driver: String) : TripEvent
}

data class Trip(val id: Int, val rider: String, val driver: String)

// Square cells of cellSize. Search only the rider's cell and its 8 neighbours.
class RideMatcher(private val cellSize: Double) {
    // subscribe: returns a function that unsubscribes. A throwing listener must not break a match.
    fun subscribe(listener: (TripEvent) -> Unit): () -> Unit = TODO()
    // updateDriver: adds or moves a driver and keeps their current availability
    fun updateDriver(id: String, x: Double, y: Double) { TODO() }
    // request: nearest free driver, ties by id. null if none nearby.
    fun request(rider: String, x: Double, y: Double): Trip? = TODO()
    // complete: IllegalArgumentException for an unknown or finished trip. Frees the driver at (x, y).
    fun complete(tripId: Int, x: Double, y: Double) { TODO() }
}
`,
  solution: String.raw`
import kotlin.math.floor

sealed interface TripEvent {
    data class Matched(val tripId: Int, val rider: String, val driver: String) : TripEvent
    data class Completed(val tripId: Int, val driver: String) : TripEvent
}

data class Trip(val id: Int, val rider: String, val driver: String)

class RideMatcher(private val cellSize: Double) {
    private data class Cell(val x: Int, val y: Int)
    private class Driver(val id: String, var x: Double, var y: Double, var busy: Boolean = false) {
        fun distanceSq(px: Double, py: Double) = (x - px) * (x - px) + (y - py) * (y - py)
    }

    private val drivers = HashMap<String, Driver>()
    private val cells = HashMap<Cell, MutableSet<Driver>>()
    private val active = HashMap<Int, Trip>()
    private val listeners = mutableListOf<(TripEvent) -> Unit>()
    private var nextTrip = 1

    private fun cellOf(x: Double, y: Double) = Cell(floor(x / cellSize).toInt(), floor(y / cellSize).toInt())

    fun subscribe(listener: (TripEvent) -> Unit): () -> Unit {
        listeners += listener
        return { listeners -= listener }
    }

    fun updateDriver(id: String, x: Double, y: Double) {
        val driver = drivers.getOrPut(id) { Driver(id, x, y) }
        cells[cellOf(driver.x, driver.y)]?.remove(driver)
        driver.x = x
        driver.y = y
        cells.getOrPut(cellOf(x, y)) { mutableSetOf() } += driver
    }

    fun request(rider: String, x: Double, y: Double): Trip? {
        val center = cellOf(x, y)
        val nearby = (-1..1).flatMap { dx -> (-1..1).flatMap { dy -> cells[Cell(center.x + dx, center.y + dy)].orEmpty() } }
        val driver = nearby.filterNot { it.busy }
            .minWithOrNull(compareBy({ it.distanceSq(x, y) }, { it.id })) ?: return null
        driver.busy = true
        val trip = Trip(nextTrip++, rider, driver.id)
        active[trip.id] = trip
        publish(TripEvent.Matched(trip.id, rider, driver.id))
        return trip
    }

    fun complete(tripId: Int, x: Double, y: Double) {
        val trip = requireNotNull(active.remove(tripId)) { "No active trip $tripId" }
        updateDriver(trip.driver, x, y)
        drivers.getValue(trip.driver).busy = false
        publish(TripEvent.Completed(tripId, trip.driver))
    }

    private fun publish(event: TripEvent) {
        for (listener in listeners.toList()) { // copy: a listener may unsubscribe while we iterate
            runCatching { listener(event) }.onFailure { println("Listener failed: " + it.message) }
        }
    }
}
`,
  tests: String.raw`
fun main() {
    test("Finds the nearer driver across a cell border") {
        val m = RideMatcher(10.0)
        m.updateDriver("far", 1.0, 1.0); m.updateDriver("near", 10.2, 5.0)
        expectEquals("near", m.request("r", 9.8, 5.0)?.driver)
    }
    test("Negative coordinates and ties work") {
        val m = RideMatcher(10.0)
        m.updateDriver("b", -1.0, -1.0); m.updateDriver("a", 1.0, 1.0)
        expectEquals("a", m.request("r", 0.0, 0.0)?.driver)
        expectEquals("b", m.request("r", 0.0, 0.0)?.driver)
    }
    test("A busy driver is not matched, even after moving") {
        val m = RideMatcher(10.0); m.updateDriver("d", 1.0, 1.0)
        m.request("r1", 1.0, 1.0); m.updateDriver("d", 2.0, 2.0)
        expectEquals(null, m.request("r2", 1.0, 1.0))
    }
    test("Moving leaves no ghost, completing frees the driver") {
        val m = RideMatcher(10.0)
        m.updateDriver("d", 1.0, 1.0); m.updateDriver("d", 82.0, 82.0)
        expectEquals(null, m.request("r", 1.0, 1.0), "old cell")
        val trip = m.request("r", 80.0, 80.0)!!
        m.complete(trip.id, 4.0, 4.0)
        expectEquals("d", m.request("r2", 5.0, 5.0)?.driver)
        expectThrows<IllegalArgumentException>("finished twice") { m.complete(trip.id, 0.0, 0.0) }
    }
    test("Listeners are isolated and can unsubscribe") {
        val m = RideMatcher(10.0); val seen = mutableListOf<TripEvent>()
        m.subscribe { error("SMS down") }
        val stop = m.subscribe { seen += it }
        m.updateDriver("d", 1.0, 1.0)
        val trip = m.request("r", 1.0, 1.0)!!
        expectEquals(listOf<TripEvent>(TripEvent.Matched(trip.id, "r", "d")), seen)
        stop(); m.complete(trip.id, 1.0, 1.0)
        expectEquals(1, seen.size)
    }
}
`
};
