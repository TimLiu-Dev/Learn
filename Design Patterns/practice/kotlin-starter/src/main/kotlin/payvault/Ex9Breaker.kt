package payvault

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

// Exercise 9 - Lesson 22: a circuit breaker that is safe for concurrent coroutines
class CircuitOpenException : IOException("circuit open")

class Breaker(private val limit: Int, private val cooldownMs: Long, private val now: () -> Long) {
    // TODO: state (failures, openUntil, probing) protected by a Mutex

    // After `limit` IOExceptions in a row: throw CircuitOpenException without calling op.
    // After the cooldown: let exactly ONE caller through as a probe. Success closes the circuit.
    suspend fun <T> call(op: suspend () -> T): T {
        TODO("do not hold the lock while op runs")
    }
}
