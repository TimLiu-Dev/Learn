import java.util.concurrent.atomic.AtomicLong

// Atomic, but it can't tell the caller whether the money actually moved.
fun withdraw(balance: AtomicLong, amount: Long): Boolean {
    balance.updateAndGet { if (it >= amount) it - amount else it }
    return true
}
