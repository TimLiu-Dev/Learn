package foundations

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class Account(val id: Int, var balance: Long) {
    val lock = ReentrantLock()
}

/** Moves money between two accounts. Must never deadlock, whatever the direction. */
fun transfer(from: Account, to: Account, amount: Long): Boolean {
    require(from.id != to.id) { "Cannot transfer to the same account" }
    // TODO: A->B and B->A take these locks in opposite order
    from.lock.withLock {
        to.lock.withLock {
            if (from.balance < amount) return false
            from.balance -= amount
            to.balance += amount
            return true
        }
    }
}
