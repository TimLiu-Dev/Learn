package payvault

import kotlinx.coroutines.flow.Flow
import java.io.IOException

// Exercise 7 - Lesson 19: the database is the only thing the UI reads
interface WalletDao { fun observe(): Flow<Long?>; suspend fun save(cents: Long) }
fun interface WalletApi { suspend fun fetchBalance(): Long }

class WalletRepository(private val dao: WalletDao, private val api: WalletApi) {
    fun balance(): Flow<Long?> =
        TODO("which source may the UI read?")

    // true = fresh data saved; false = offline. Cancellation must NOT be swallowed.
    suspend fun sync(): Boolean =
        TODO("catch only what you expect")
}
