package foundations

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class Account(val id: Int, var balance: Long) {
    val lock = ReentrantLock()
}

/** Moves money between two accounts. Must never deadlock, whatever the direction. */
fun transfer(from: Account, to: Account, amount: Long): Boolean {
    require(from.id != to.id) { "Cannot transfer to the same account" }
    // Same global order for everyone: lowest id first. No cycle can form.
    val (first, second) = if (from.id < to.id) from to to else to to from
    first.lock.withLock {
        second.lock.withLock {
            if (from.balance < amount) return false
            from.balance -= amount
            to.balance += amount
            return true
        }
    }
}
