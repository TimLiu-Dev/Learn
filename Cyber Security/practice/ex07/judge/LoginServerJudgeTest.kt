package ex07

import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LoginServerJudgeTest {
    private var time = 0L
    private val server = LoginServer({ time }, { UUID.randomUUID().toString() })
    private val redirect = LoginServer.REDIRECT
    private val verifier = "a-long-random-text-that-only-the-app-knows-0123456789"
    private val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
    private fun login() = server.exchange(server.createCode("ana", redirect, challenge), redirect, verifier)!!

    @Test
    fun `the honest app logs in and refreshes`() {
        var tokens = login()
        repeat(5) { tokens = server.refresh(tokens.refreshToken)!! }
        assertEquals("ana", tokens.user)
    }

    @Test
    fun `attack - use a stolen code`() {
        assertNull(server.exchange(server.createCode("ana", redirect, challenge), redirect, null), "The code works without a verifier")
        assertNull(server.exchange(server.createCode("ana", redirect, challenge), redirect, "guess"), "The code works with a wrong verifier")
        assertNull(server.exchange(server.createCode("ana", redirect, challenge), redirect, challenge), "The challenge is public and must not work as the verifier")
    }

    @Test
    fun `attack - use a code twice or late`() {
        val code = server.createCode("ana", redirect, challenge)
        assertNotNull(server.exchange(code, redirect, verifier))
        assertNull(server.exchange(code, redirect, verifier), "The code worked twice")
        val late = server.createCode("ana", redirect, challenge)
        time += 11 * 60_000
        assertNull(server.exchange(late, redirect, verifier), "The code still works after 11 minutes")
    }

    @Test
    fun `attack - send the code to another address`() {
        for (uri in listOf("https://splitsafe.test/login/done.evil.example", "$redirect/../../open?url=https://evil.example", "https://evil.example"))
            assertThrows(IllegalArgumentException::class.java, { server.createCode("ana", uri, challenge) }, "Accepted: $uri")
    }

    @Test
    fun `attack - start the login without PKCE`() {
        assertThrows(IllegalArgumentException::class.java) { server.createCode("ana", redirect, null) }
    }

    @Test
    fun `attack - a stolen refresh token`() {
        val first = login()
        val second = server.refresh(first.refreshToken)!!
        assertNotEquals(first.refreshToken, second.refreshToken, "The refresh token was not replaced")
        val otherPhone = login()
        assertNull(server.refresh(first.refreshToken), "An old refresh token still works")
        assertNull(server.refresh(second.refreshToken), "An old token came back, so somebody has a copy. The whole family must end")
        assertNotNull(server.refresh(otherPhone.refreshToken), "Ana's other phone is another family and must stay logged in")
    }
}
