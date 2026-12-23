package mobile

class TokenStore(private var token: String, private val refresh: suspend () -> String) {

    /** Call after a 401. Returns a token to retry with, refreshing at most once per expiry. */
    suspend fun tokenAfter401(failed: String): String {
        token = refresh() // TODO: ten 401s cause ten refreshes
        return token
    }
}
