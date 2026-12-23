package payvault

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

// Exercise 9 - Lesson 22: a circuit breaker that is safe for concurrent coroutines
class CircuitOpenException : IOException("circuit open")

class Breaker(private val limit: Int, private val cooldownMs: Long, private val now: () -> Long) {
    private val mutex = Mutex()
    private var failures = 0
    private var openUntil = 0L
    private var probing = false

    // After `limit` IOExceptions in a row: throw CircuitOpenException without calling op.
    // After the cooldown: let exactly ONE caller through as a probe. Success closes the circuit.
    suspend fun <T> call(op: suspend () -> T): T {
        val isProbe = mutex.withLock {
            val tripped = failures >= limit
            if (tripped && (now() < openUntil || probing)) throw CircuitOpenException()
            if (tripped) probing = true
            tripped
        }
        try {
            val result = op()
            mutex.withLock { failures = 0 }
            return result
        } catch (e: IOException) {
            mutex.withLock { failures++; openUntil = now() + cooldownMs }
            throw e
        } finally {
            if (isProbe) withContext(NonCancellable) { mutex.withLock { probing = false } }
        }
    }
}
