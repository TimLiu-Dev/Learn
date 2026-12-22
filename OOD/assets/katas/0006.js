window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0006'] = {
  starter: String.raw`
enum class Size { MOTORCYCLE, COMPACT, LARGE } // a vehicle fits a spot of its own size or bigger

data class Spot(val id: String, val size: Size)
data class Ticket(val id: String, val spotId: String, val entryMs: Long)

// park: smallest spot that fits, null when full. No scan over all spots.
// exit: fee in cents, 500 per started hour, minimum one hour. Frees the spot.
// exit: IllegalArgumentException for an unknown or used ticket, or exit before entry.
class Garage(spots: List<Spot>) {
    fun park(vehicle: Size, nowMs: Long): Ticket? = TODO()
    fun exit(ticketId: String, nowMs: Long): Long = TODO()
}

enum class Direction { UP, DOWN, IDLE }

// LOOK: keep going while stops remain ahead, then turn around. Idle cars try up first.
class ElevatorCar(startFloor: Int) {
    val floor: Int get() = TODO()
    val direction: Direction get() = TODO()
    fun request(floor: Int) { TODO() }
    // nextStop: moves there and returns it; null and IDLE when nothing is left
    fun nextStop(): Int? = TODO()
}
`,
  solution: String.raw`
import java.util.TreeSet

enum class Size { MOTORCYCLE, COMPACT, LARGE }

data class Spot(val id: String, val size: Size)
data class Ticket(val id: String, val spotId: String, val entryMs: Long)

class Garage(spots: List<Spot>) {
    private val spotById = spots.associateBy { it.id }
    private val free: Map<Size, ArrayDeque<Spot>> =
        Size.entries.associateWith { size -> ArrayDeque(spots.filter { it.size == size }) }
    private val active = HashMap<String, Ticket>()
    private var nextId = 1

    fun park(vehicle: Size, nowMs: Long): Ticket? {
        val spot = Size.entries.filter { it >= vehicle }
            .firstNotNullOfOrNull { free.getValue(it).removeFirstOrNull() } ?: return null
        return Ticket("T" + nextId++, spot.id, nowMs).also { active[it.id] = it }
    }

    fun exit(ticketId: String, nowMs: Long): Long {
        val ticket = requireNotNull(active[ticketId]) { "Unknown ticket $ticketId" }
        require(nowMs >= ticket.entryMs) { "Exit before entry" }
        active.remove(ticketId)
        val spot = spotById.getValue(ticket.spotId)
        free.getValue(spot.size).addLast(spot)
        val hour = 3_600_000L
        val hours = ((nowMs - ticket.entryMs + hour - 1) / hour).coerceAtLeast(1)
        return hours * 500
    }
}

enum class Direction { UP, DOWN, IDLE }

class ElevatorCar(startFloor: Int) {
    private val stops = TreeSet<Int>()
    var floor = startFloor
        private set
    var direction = Direction.IDLE
        private set

    fun request(floor: Int) { stops.add(floor) }

    fun nextStop(): Int? {
        val up = stops.ceiling(floor)
        val down = stops.floor(floor)
        val target = if (direction == Direction.DOWN) down ?: up else up ?: down
        if (target == null) {
            direction = Direction.IDLE
            return null
        }
        direction = when {
            target > floor -> Direction.UP
            target < floor -> Direction.DOWN
            else -> direction
        }
        stops.remove(target)
        floor = target
        return target
    }
}
`,
  tests: String.raw`
fun main() {
    val hour = 3_600_000L
    test("Smallest fitting spot first, bigger only when needed") {
        val g = Garage(listOf(Spot("L", Size.LARGE), Spot("C", Size.COMPACT)))
        expectEquals("C", g.park(Size.COMPACT, 0)?.spotId)
        expectEquals("L", g.park(Size.MOTORCYCLE, 0)?.spotId)
        expectEquals(null, g.park(Size.LARGE, 0))
    }
    test("Fee rounds up, with a one-hour minimum") {
        val g = Garage(listOf(Spot("C", Size.COMPACT)))
        expectEquals(500L, g.exit(g.park(Size.COMPACT, 0)!!.id, 0))
        expectEquals(500L, g.exit(g.park(Size.COMPACT, 0)!!.id, hour))
        expectEquals(1000L, g.exit(g.park(Size.COMPACT, 0)!!.id, hour + 1))
    }
    test("Bad exits are rejected and do not free a spot") {
        val g = Garage(listOf(Spot("C", Size.COMPACT)))
        val t = g.park(Size.COMPACT, 100)!!
        expectThrows<IllegalArgumentException>("before entry") { g.exit(t.id, 50) }
        expectEquals(null, g.park(Size.COMPACT, 100), "spot still taken")
        g.exit(t.id, 200)
        expectThrows<IllegalArgumentException>("ticket reused") { g.exit(t.id, 300) }
    }
    test("LOOK finishes going up before turning") {
        val car = ElevatorCar(5)
        listOf(2, 8, 6, 1).forEach(car::request)
        expectEquals(listOf(6, 8, 2, 1), List(4) { car.nextStop() })
    }
    test("LOOK keeps going down for new requests, then idles") {
        val car = ElevatorCar(10)
        car.request(4)
        expectEquals(4, car.nextStop())
        car.request(9); car.request(2)
        expectEquals(listOf(2, 9, null), List(3) { car.nextStop() })
        expectEquals(Direction.IDLE, car.direction)
    }
}
`
};
