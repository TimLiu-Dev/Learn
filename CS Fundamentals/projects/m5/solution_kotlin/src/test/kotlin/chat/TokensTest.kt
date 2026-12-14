package chat

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class TokensTest {
    private val secret = "test-secret-32-bytes-long-000000".toByteArray()
    private fun at(epochSecond: Long) = Clock.fixed(Instant.ofEpochSecond(epochSecond), ZoneOffset.UTC)
    private val b64 = Base64.getUrlEncoder().withoutPadding()

    @Test
    fun `a fresh token is valid until exp`() {
        val token = Tokens(secret, 60.seconds, at(1_000)).issue("alice")
        assertEquals(TokenCheck.Valid("alice"), Tokens(secret, 60.seconds, at(1_059)).verify(token))
        assertEquals(TokenCheck.Expired, Tokens(secret, 60.seconds, at(1_060)).verify(token))
    }

    @Test
    fun `an edited payload fails the signature check`() {
        val (h, _, s) = Tokens(secret, 60.seconds, at(1_000)).issue("alice").split('.')
        val forged = "$h.${b64.encodeToString("""{"sub":"bob","exp":9999999999}""".toByteArray())}.$s"
        assertEquals(TokenCheck.Bad, Tokens(secret, 60.seconds, at(1_000)).verify(forged))
    }

    @Test
    fun `alg none, another key and garbage are all rejected`() {
        val token = Tokens(secret, 60.seconds, at(1_000)).issue("alice")
        val (_, p, _) = token.split('.')
        val none = "${b64.encodeToString("""{"alg":"none"}""".toByteArray())}.$p."
        val tokens = Tokens(secret, 60.seconds, at(1_000))
        assertEquals(TokenCheck.Bad, tokens.verify(none))
        assertEquals(TokenCheck.Bad, Tokens("another key".toByteArray(), 60.seconds, at(1_000)).verify(token))
        assertEquals(TokenCheck.Bad, tokens.verify("not-a-token"))
        assertEquals(TokenCheck.Bad, tokens.verify("a.b.c"))
    }
}
