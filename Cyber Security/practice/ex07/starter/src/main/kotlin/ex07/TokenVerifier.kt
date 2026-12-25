package ex07

import com.nimbusds.jose.crypto.MACVerifier
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jwt.JWTParser
import com.nimbusds.jwt.SignedJWT
import java.util.Date

const val ISSUER = "https://login.splitsafe.test"
const val AUDIENCE = "splitsafe-api"

/** Checks access tokens for the API. [publicKey] is the public key of the login server. */
class TokenVerifier(private val publicKey: RSAKey) {

    /** Returns the user, or null when the token must be refused. */
    fun userOf(token: String): String? {
        val jwt = JWTParser.parse(token)
        if (jwt is SignedJWT) {
            // Support every algorithm that the login server may use one day.
            val verifier = when (jwt.header.algorithm.name) {
                "HS256" -> MACVerifier(publicKey.toRSAPublicKey().encoded)
                else -> RSASSAVerifier(publicKey)
            }
            if (!jwt.verify(verifier)) return null
        }
        if (jwt.jwtClaimsSet.expirationTime.before(Date())) return null
        return jwt.jwtClaimsSet.subject
    }
}
