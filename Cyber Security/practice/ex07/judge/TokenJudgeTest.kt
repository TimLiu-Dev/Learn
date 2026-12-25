package ex07

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.JWSSigner
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.PlainJWT
import com.nimbusds.jwt.SignedJWT
import java.util.Date
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TokenJudgeTest {
    companion object {
        private val loginServerKey = RSAKeyGenerator(2048).keyID("k1").generate()
        private val attackerKey = RSAKeyGenerator(2048).keyID("k1").generate()
    }

    private val verifier = TokenVerifier(loginServerKey.toPublicJWK())

    private fun claims(change: JWTClaimsSet.Builder.() -> Unit = {}) = JWTClaimsSet.Builder()
        .issuer(ISSUER).audience(AUDIENCE).subject("ana").expirationTime(Date(System.currentTimeMillis() + 600_000)).apply(change).build()

    private fun token(claims: JWTClaimsSet = claims(), signer: JWSSigner = RSASSASigner(loginServerKey), alg: JWSAlgorithm = JWSAlgorithm.RS256, type: String = "at+jwt") =
        SignedJWT(JWSHeader.Builder(alg).type(JOSEObjectType(type)).keyID("k1").build(), claims).apply { sign(signer) }.serialize()

    private fun refused(token: String, why: String) =
        assertNull(runCatching { verifier.userOf(token) }.getOrElse { "an exception instead of null: $it" }, why)

    @Test
    fun `honest tokens work`() {
        assertEquals("ana", verifier.userOf(token()))
        assertEquals("ben", verifier.userOf(token(claims { subject("ben") })))
    }

    @Test
    fun `attack - a token without a signature`() =
        refused(PlainJWT(claims { subject("dora") }).serialize(), "alg none was accepted: anyone can be Dora")

    @Test
    fun `attack - the public key used as an HMAC secret`() {
        val secret = loginServerKey.toRSAPublicKey().encoded // everyone can download the public key
        refused(token(claims { subject("dora") }, MACSigner(secret), JWSAlgorithm.HS256), "The attacker chose HS256 and signed with your public key")
    }

    @Test
    fun `attack - signed with the attacker's own key`() =
        refused(token(signer = RSASSASigner(attackerKey)), "Signed with a foreign key")

    @Test
    fun `attack - a real token for another service or from another issuer`() {
        refused(token(claims { audience("newsletter") }), "A token for the newsletter was accepted")
        refused(token(claims { issuer("https://login.other.test") }), "A token from another issuer was accepted")
    }

    @Test
    fun `attack - an ID token used as an access token`() =
        refused(token(type = "JWT"), "Only typ at+jwt is an access token (RFC 9068)")

    @Test
    fun `attack - expired, or without an end`() {
        refused(token(claims { expirationTime(Date(System.currentTimeMillis() - 3_600_000)) }), "Expired an hour ago")
        refused(token(claims { expirationTime(null) }), "A token without exp lives for ever")
    }

    @Test
    fun `nonsense gives null, not an exception`() = listOf("", "hello", "a.b.c", "..").forEach { refused(it, "\"$it\" was accepted") }
}
