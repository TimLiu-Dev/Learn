package ex07

data class Tokens(val user: String, val refreshToken: String)

/** The part of the login server that hands out codes and refresh tokens. */
class LoginServer(private val now: () -> Long, private val randomToken: () -> String) {
    private val codes = mutableMapOf<String, String>()      // code -> user
    private val refreshTokens = mutableMapOf<String, String>() // refresh token -> user

    /** Step 3: the user has logged in. Returns the code for the redirect. [challenge] is Base64url(SHA-256(verifier)). */
    fun createCode(user: String, redirectUri: String, challenge: String?): String {
        require(redirectUri.startsWith(REDIRECT)) { "Unknown redirect address" }
        return randomToken().also { codes[it] = user }
    }

    /** Step 5: the app exchanges the code. Null means refused. */
    fun exchange(code: String, redirectUri: String, verifier: String?): Tokens? {
        val user = codes[code] ?: return null
        return newTokens(user)
    }

    /** Later: a refresh token gets a new pair. Null means refused. */
    fun refresh(refreshToken: String): Tokens? {
        val user = refreshTokens[refreshToken] ?: return null
        return Tokens(user, refreshToken)
    }

    private fun newTokens(user: String) = Tokens(user, randomToken()).also { refreshTokens[it.refreshToken] = user }

    companion object {
        const val REDIRECT = "https://splitsafe.test/login/done"
    }
}
