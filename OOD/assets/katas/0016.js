window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0016'] = {
  starter: String.raw`
enum class Coin(val cents: Int) { NICKEL(5), DIME(10), QUARTER(25), DOLLAR(100) }

data class Product(val name: String, val priceCents: Int)
data class Sale(val product: Product, val change: List<Coin>)

class SoldOut(code: String) : IllegalStateException("$code is sold out")
class NotEnoughMoney(missing: Int) : IllegalStateException("Insert $missing more cents")
class CannotMakeChange : IllegalStateException("Exact change only")

sealed interface MachineState {
    data object Idle : MachineState
    data class HasMoney(val coins: List<Coin>) : MachineState
    data object InService : MachineState // a technician has the door open
}

// Legal actions: Idle -> insert, openService. HasMoney -> insert, select, cancel.
// InService -> closeService. Anything else throws IllegalStateException.
class VendingMachine(private val products: Map<String, Product>, stock: Map<String, Int>, bank: Map<Coin, Int>) {
    val state: MachineState get() = TODO()
    fun stockOf(code: String): Int = TODO()
    fun insert(coin: Coin) { TODO() }
    // cancel: returns the same coins that were inserted
    fun cancel(): List<Coin> = TODO()
    // select: unknown code is IllegalArgumentException. Inserted coins may be used as change.
    // select: any failure keeps the customer's money, the stock and the bank as they were.
    fun select(code: String): Sale = TODO()
    fun openService() { TODO() }
    fun closeService() { TODO() }
}
`,
  solution: String.raw`
enum class Coin(val cents: Int) { NICKEL(5), DIME(10), QUARTER(25), DOLLAR(100) }

data class Product(val name: String, val priceCents: Int)
data class Sale(val product: Product, val change: List<Coin>)

class SoldOut(code: String) : IllegalStateException("$code is sold out")
class NotEnoughMoney(missing: Int) : IllegalStateException("Insert $missing more cents")
class CannotMakeChange : IllegalStateException("Exact change only")

sealed interface MachineState {
    data object Idle : MachineState
    data class HasMoney(val coins: List<Coin>) : MachineState
    data object InService : MachineState
}

class VendingMachine(private val products: Map<String, Product>, stock: Map<String, Int>, bank: Map<Coin, Int>) {
    private val stock = stock.toMutableMap()
    private var bank = bank.toMap()
    var state: MachineState = MachineState.Idle
        private set

    fun stockOf(code: String): Int = stock[code] ?: 0

    fun insert(coin: Coin) {
        state = when (val s = state) {
            MachineState.Idle -> MachineState.HasMoney(listOf(coin))
            is MachineState.HasMoney -> MachineState.HasMoney(s.coins + coin)
            MachineState.InService -> throw IllegalStateException("In service")
        }
    }

    fun cancel(): List<Coin> {
        val coins = insertedCoins()
        state = MachineState.Idle
        return coins
    }

    fun select(code: String): Sale {
        val inserted = insertedCoins()
        val product = requireNotNull(products[code]) { "Unknown code $code" }
        if (stockOf(code) == 0) throw SoldOut(code)
        val owed = inserted.sumOf { it.cents } - product.priceCents
        if (owed < 0) throw NotEnoughMoney(-owed)

        val available = Coin.entries.associateWith { coin -> (bank[coin] ?: 0) + inserted.count { it == coin } }
        val change = makeChange(owed, Coin.entries.sortedByDescending { it.cents }, available) ?: throw CannotMakeChange()

        // Every check has passed. Only now does anything change.
        stock[code] = stockOf(code) - 1
        bank = available.mapValues { (coin, count) -> count - change.count { it == coin } }
        state = MachineState.Idle
        return Sale(product, change)
    }

    fun openService() {
        check(state == MachineState.Idle) { "Finish the sale first" }
        state = MachineState.InService
    }

    fun closeService() {
        check(state == MachineState.InService) { "Not in service" }
        state = MachineState.Idle
    }

    private fun insertedCoins(): List<Coin> =
        (state as? MachineState.HasMoney)?.coins ?: throw IllegalStateException("No money inserted")

    // Tries big coins first, but backs up when that leads nowhere. Plain greedy misses 30 = 10 + 10 + 10.
    private fun makeChange(cents: Int, coins: List<Coin>, available: Map<Coin, Int>): List<Coin>? {
        if (cents == 0) return emptyList()
        val coin = coins.firstOrNull() ?: return null
        for (count in minOf(cents / coin.cents, available.getValue(coin)) downTo 0) {
            val rest = makeChange(cents - count * coin.cents, coins.drop(1), available)
            if (rest != null) return List(count) { coin } + rest
        }
        return null
    }
}
`,
  tests: String.raw`
val chips = Product("Chips", 70)
fun machine(stock: Int = 5, bank: Map<Coin, Int> = emptyMap()) = VendingMachine(mapOf("A1" to chips), mapOf("A1" to stock), bank)
fun VendingMachine.pay(vararg coins: Coin) = coins.forEach { insert(it) }

fun main() {
    test("A sale gives the product and change, then goes idle") {
        val m = machine(bank = mapOf(Coin.NICKEL to 1))
        m.pay(Coin.QUARTER, Coin.QUARTER, Coin.QUARTER)
        expectEquals(Sale(chips, listOf(Coin.NICKEL)), m.select("A1"))
        expectEquals(MachineState.Idle, m.state)
        expectEquals(4, m.stockOf("A1"))
    }
    test("Failures keep the money and the stock") {
        val m = machine(stock = 0); m.pay(Coin.DOLLAR)
        expectThrows<SoldOut>("sold out") { m.select("A1") }
        expectThrows<IllegalArgumentException>("unknown code") { m.select("Z9") }
        expectEquals(listOf(Coin.DOLLAR), m.cancel())
        val poor = machine(); poor.pay(Coin.QUARTER)
        expectThrows<NotEnoughMoney>("25 of 70") { poor.select("A1") }
        expectEquals(5, poor.stockOf("A1"))
        expectEquals(MachineState.HasMoney(listOf(Coin.QUARTER)), poor.state)
    }
    test("Change works where taking the biggest coin first fails") {
        val m = machine(bank = mapOf(Coin.QUARTER to 1, Coin.DIME to 3)); m.pay(Coin.DOLLAR)
        expectEquals(listOf(Coin.DIME, Coin.DIME, Coin.DIME), m.select("A1").change)
    }
    test("No possible change means no sale") {
        val m = machine(bank = mapOf(Coin.QUARTER to 9)); m.pay(Coin.DOLLAR)
        expectThrows<CannotMakeChange>("30 cents from quarters") { m.select("A1") }
        expectEquals(5, m.stockOf("A1"))
        expectEquals(listOf(Coin.DOLLAR), m.cancel())
    }
    test("Each state allows only its own actions") {
        val m = machine()
        expectThrows<IllegalStateException>("select while idle") { m.select("A1") }
        expectThrows<IllegalStateException>("cancel while idle") { m.cancel() }
        m.openService()
        expectThrows<IllegalStateException>("coin while in service") { m.insert(Coin.DIME) }
        m.closeService(); m.insert(Coin.DIME)
        expectThrows<IllegalStateException>("service during a sale") { m.openService() }
    }
}
`
};
