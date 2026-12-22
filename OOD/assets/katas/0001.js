window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0001'] = {
  starter: String.raw`
enum class Currency { USD, EUR }

class CurrencyMismatch(a: Currency, b: Currency) : IllegalArgumentException("$a vs $b")
class InsufficientFunds(id: String) : IllegalStateException("Account $id lacks funds")

// Value object: may be negative (a debt). Adding different currencies throws CurrencyMismatch.
data class Money(val cents: Long, val currency: Currency) {
    operator fun plus(other: Money): Money = TODO()
    operator fun minus(other: Money): Money = TODO()
}

// Entity: balance never drops below zero; amounts must be positive (IllegalArgumentException).
class BankAccount(val id: String, initialBalance: Money) {
    val balance: Money get() = TODO()
    fun deposit(amount: Money) { TODO() }
    // withdraw: InsufficientFunds on overdraft, leaving balance and history unchanged
    fun withdraw(amount: Money) { TODO() }
    // history: signed amounts, oldest first; callers must not be able to change ours
    fun history(): List<Money> = TODO()
}
`,
  solution: String.raw`
enum class Currency { USD, EUR }

class CurrencyMismatch(a: Currency, b: Currency) : IllegalArgumentException("$a vs $b")
class InsufficientFunds(id: String) : IllegalStateException("Account $id lacks funds")

data class Money(val cents: Long, val currency: Currency) {
    operator fun plus(other: Money): Money {
        if (currency != other.currency) throw CurrencyMismatch(currency, other.currency)
        return copy(cents = Math.addExact(cents, other.cents))
    }

    operator fun minus(other: Money): Money {
        if (currency != other.currency) throw CurrencyMismatch(currency, other.currency)
        return copy(cents = Math.subtractExact(cents, other.cents))
    }
}

class BankAccount(val id: String, initialBalance: Money) {
    init { require(initialBalance.cents >= 0) { "Initial balance cannot be negative" } }

    private val entries = mutableListOf<Money>()
    var balance: Money = initialBalance
        private set

    fun deposit(amount: Money) {
        require(amount.cents > 0) { "Deposit must be positive" }
        balance += amount
        entries += amount
    }

    fun withdraw(amount: Money) {
        require(amount.cents > 0) { "Withdrawal must be positive" }
        val next = balance - amount
        if (next.cents < 0) throw InsufficientFunds(id)
        balance = next
        entries += amount.copy(cents = -amount.cents)
    }

    fun history(): List<Money> = entries.toList()
}
`,
  tests: String.raw`
fun usd(cents: Long) = Money(cents, Currency.USD)

fun main() {
    test("Money adds, subtracts and compares by value") {
        expectEquals(usd(4000), usd(2500) + usd(1500))
        expectEquals(usd(-500), usd(1000) - usd(1500))
    }
    test("Mixed currencies and overflow are rejected") {
        expectThrows<CurrencyMismatch>("USD + EUR") { usd(1) + Money(1, Currency.EUR) }
        expectThrows<ArithmeticException>("Long overflow") { usd(Long.MAX_VALUE) + usd(1) }
    }
    test("Deposits and withdrawals need positive amounts") {
        val a = BankAccount("a", usd(100))
        expectThrows<IllegalArgumentException>("zero deposit") { a.deposit(usd(0)) }
        expectThrows<IllegalArgumentException>("negative withdrawal") { a.withdraw(usd(-5)) }
        expectThrows<IllegalArgumentException>("negative opening balance") { BankAccount("b", usd(-1)) }
    }
    test("Overdraft leaves the account unchanged") {
        val a = BankAccount("a", usd(1000))
        a.withdraw(usd(400))
        expectThrows<InsufficientFunds>("overdraft") { a.withdraw(usd(601)) }
        expectEquals(usd(600), a.balance)
        expectEquals(listOf(usd(-400)), a.history())
    }
    test("A returned history is a snapshot, not a live view") {
        val a = BankAccount("a", usd(0))
        a.deposit(usd(10))
        val snapshot = a.history()
        a.deposit(usd(20))
        expectEquals(1, snapshot.size, "old snapshot must not grow")
        expectEquals(2, a.history().size)
    }
}
`
};
