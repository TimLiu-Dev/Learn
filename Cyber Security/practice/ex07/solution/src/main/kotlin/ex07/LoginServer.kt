package ex07

import java.security.MessageDigest
import java.util.Base64

data class Tokens(val user: String, val refreshToken: String)

/** The part of the login server that hands out codes and refresh tokens. */
class LoginServer(private val now: () -> Long, private val randomToken: () -> String) {
    private class Code(val user: String, val redirectUri: String, val challenge: String, val until: Long)
    /** All refresh tokens that come from one login. */
    private class Family(val user: String, var current: String? = null)

    private val codes = mutableMapOf<String, Code>()
    private val families = mutableMapOf<String, Family>() // every refresh token ever given out -> its family

    /** Step 3: the user has logged in. Returns the code for the redirect. [challenge] is Base64url(SHA-256(verifier)). */
    fun createCode(user: String, redirectUri: String, challenge: String?): String {
        require(redirectUri == REDIRECT) { "Unknown redirect address" }
        require(!challenge.isNullOrBlank()) { "PKCE is required" }
        return randomToken().also { codes[it] = Code(user, redirectUri, challenge, now() + 60_000) }
    }

    /** Step 5: the app exchanges the code. Null means refused. */
    fun exchange(code: String, redirectUri: String, verifier: String?): Tokens? {
        val saved = codes.remove(code) ?: return null // one try only
        if (now() > saved.until || redirectUri != saved.redirectUri) return null
        if (verifier == null || challengeOf(verifier) != saved.challenge) return null
        return newTokens(Family(saved.user))
    }

    /** Later: a refresh token gets a new pair. Null means refused. */
    fun refresh(refreshToken: String): Tokens? {
        val family = families[refreshToken] ?: return null
        if (family.current != refreshToken) {
            family.current = null // an old token came back: somebody has a copy
            return null
        }
        return newTokens(family)
    }

    private fun newTokens(family: Family): Tokens {
        val token = randomToken()
        family.current = token
        families[token] = family
        return Tokens(family.user, token)
    }

    private fun challengeOf(verifier: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))

    companion object {
        const val REDIRECT = "https://splitsafe.test/login/done"
    }
}
