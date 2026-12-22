window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0008'] = {
  starter: String.raw`
// Returns each user's share in cents. Shares must add up to the total.
fun interface SplitStrategy {
    fun shares(totalCents: Long, users: List<String>): Map<String, Long>
}

// Extra cents go one each to the first users: 1000 / 3 = 334, 333, 333.
object EqualSplit : SplitStrategy {
    override fun shares(totalCents: Long, users: List<String>): Map<String, Long> = TODO()
}

class ExactSplit(private val amounts: Map<String, Long>) : SplitStrategy {
    override fun shares(totalCents: Long, users: List<String>): Map<String, Long> = TODO()
}

data class Transfer(val from: String, val to: String, val cents: Long)

// Balances always sum to zero. Positive means the group owes you.
class Ledger {
    // addExpense: IllegalArgumentException, before any change, for total <= 0, empty or
    // addExpense: duplicate users, or a strategy whose shares are negative or miss the total
    fun addExpense(payer: String, totalCents: Long, users: List<String>, split: SplitStrategy) { TODO() }
    fun balances(): Map<String, Long> = TODO()
    // simplify: transfers that settle everyone, at most (people - 1) of them. Does not change balances.
    fun simplify(): List<Transfer> = TODO()
}
`,
  solution: String.raw`
fun interface SplitStrategy {
    fun shares(totalCents: Long, users: List<String>): Map<String, Long>
}

object EqualSplit : SplitStrategy {
    override fun shares(totalCents: Long, users: List<String>): Map<String, Long> {
        val base = totalCents / users.size
        val extra = totalCents % users.size
        return users.withIndex().associate { (i, user) -> user to base + if (i < extra) 1 else 0 }
    }
}

class ExactSplit(private val amounts: Map<String, Long>) : SplitStrategy {
    override fun shares(totalCents: Long, users: List<String>): Map<String, Long> =
        users.associateWith { requireNotNull(amounts[it]) { "No amount for $it" } }
}

data class Transfer(val from: String, val to: String, val cents: Long)

class Ledger {
    private val net = sortedMapOf<String, Long>()

    fun addExpense(payer: String, totalCents: Long, users: List<String>, split: SplitStrategy) {
        require(totalCents > 0) { "Total must be positive" }
        require(users.isNotEmpty() && users.distinct().size == users.size) { "Users must be unique and non-empty" }
        val shares = split.shares(totalCents, users)
        require(shares.values.all { it >= 0 } && shares.values.sum() == totalCents) { "Shares must add up to the total" }
        net.merge(payer, totalCents, Long::plus)
        shares.forEach { (user, cents) -> net.merge(user, -cents, Long::plus) }
    }

    fun balances(): Map<String, Long> = net.toMap()

    fun simplify(): List<Transfer> {
        val open = net.filterValues { it != 0L }.toMutableMap()
        val transfers = mutableListOf<Transfer>()
        while (open.isNotEmpty()) {
            val debtor = open.minBy { it.value }.key
            val creditor = open.maxBy { it.value }.key
            val cents = minOf(-open.getValue(debtor), open.getValue(creditor))
            transfers += Transfer(debtor, creditor, cents)
            // Each transfer brings at least one person to zero.
            for ((user, change) in listOf(debtor to cents, creditor to -cents)) {
                val left = open.getValue(user) + change
                if (left == 0L) open.remove(user) else open[user] = left
            }
        }
        return transfers
    }
}
`,
  tests: String.raw`
fun main() {
    val abc = listOf("a", "b", "c")
    test("Equal split keeps every cent") {
        val l = Ledger(); l.addExpense("a", 1000, abc, EqualSplit)
        expectEquals(mapOf("a" to 666L, "b" to -333L, "c" to -333L), l.balances())
    }
    test("Exact split must add up") {
        val l = Ledger()
        expectThrows<IllegalArgumentException>("short by 500") { l.addExpense("a", 5000, listOf("a", "b"), ExactSplit(mapOf("a" to 2000L, "b" to 2500L))) }
        l.addExpense("a", 5000, listOf("a", "b"), ExactSplit(mapOf("a" to 2000L, "b" to 3000L)))
        expectEquals(-3000L, l.balances()["b"])
    }
    test("Duplicate users and bad totals are rejected") {
        expectThrows<IllegalArgumentException>("duplicates") { Ledger().addExpense("a", 100, listOf("b", "b"), EqualSplit) }
        expectThrows<IllegalArgumentException>("zero total") { Ledger().addExpense("a", 0, abc, EqualSplit) }
    }
    test("A plugged-in strategy cannot corrupt the ledger") {
        val l = Ledger()
        expectThrows<IllegalArgumentException>("lossy strategy") { l.addExpense("a", 100, abc) { t, u -> u.associateWith { t / u.size } } }
        expectTrue(l.balances().values.all { it == 0L }, "rejected expense left a trace: " + l.balances())
    }
    test("Simplified debts settle everyone in at most n - 1 transfers") {
        val l = Ledger()
        l.addExpense("a", 900, abc, EqualSplit); l.addExpense("b", 300, abc, EqualSplit)
        val transfers = l.simplify()
        val after = l.balances().toMutableMap()
        transfers.forEach { after.merge(it.from, it.cents, Long::plus); after.merge(it.to, -it.cents, Long::plus) }
        expectTrue(after.values.all { it == 0L }, "not settled: $after")
        expectTrue(transfers.size in 1..2, "used " + transfers.size + " transfers")
    }
}
`
};
