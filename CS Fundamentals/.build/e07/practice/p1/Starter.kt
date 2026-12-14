import java.util.concurrent.atomic.AtomicLong

// Takes `amount` out only if there is enough. Returns true if it did. Must be safe for many threads at once.
fun withdraw(balance: AtomicLong, amount: Long): Boolean {
    TODO("read, decide, compareAndSet; retry if another thread changed the balance first")
}
