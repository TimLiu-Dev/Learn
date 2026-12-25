package ex07

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier
import com.nimbusds.jwt.proc.DefaultJWTProcessor

const val ISSUER = "https://login.splitsafe.test"
const val AUDIENCE = "splitsafe-api"

/** Checks access tokens for the API. [publicKey] is the public key of the login server. */
class TokenVerifier(publicKey: RSAKey) {
    // The library does the checking. Our job is to say exactly what we accept.
    private val processor = DefaultJWTProcessor<SecurityContext>().apply {
        jwsKeySelector = JWSVerificationKeySelector(JWSAlgorithm.RS256, ImmutableJWKSet(JWKSet(publicKey)))
        jwsTypeVerifier = DefaultJOSEObjectTypeVerifier(JOSEObjectType("at+jwt"))
        jwtClaimsSetVerifier = DefaultJWTClaimsVerifier(
            AUDIENCE,
            JWTClaimsSet.Builder().issuer(ISSUER).build(),
            setOf("sub", "exp"),
        )
    }

    /** Returns the user, or null when the token must be refused. */
    fun userOf(token: String): String? = runCatching { processor.process(token, null).subject }.getOrNull()
}
