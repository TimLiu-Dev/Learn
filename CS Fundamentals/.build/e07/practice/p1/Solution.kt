import java.util.concurrent.atomic.AtomicLong

// Takes `amount` out only if there is enough. Returns true if it did. Must be safe for many threads at once.
fun withdraw(balance: AtomicLong, amount: Long): Boolean {
    while (true) {
        val old = balance.get()
        if (old < amount) return false                      // decided from the same value we CAS against
        if (balance.compareAndSet(old, old - amount)) return true
        // another thread changed the balance between our read and our CAS: try again
    }
}
