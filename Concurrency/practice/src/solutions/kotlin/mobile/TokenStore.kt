package mobile

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TokenStore(private var token: String, private val refresh: suspend () -> String) {
    private val mutex = Mutex()

    /** Call after a 401. Returns a token to retry with, refreshing at most once per expiry. */
    suspend fun tokenAfter401(failed: String): String = mutex.withLock {
        if (token == failed) token = refresh() // otherwise someone refreshed while we waited
        token
    }
}
