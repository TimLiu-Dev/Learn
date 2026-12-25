package com.splitsafe.api

import java.security.SecureRandom
import java.util.Random

@Service
class LoginService(private val sessions: Sessions, private val log: Logger) {

    fun start(user: User): String {
        val token = randomToken()
        sessions.save(user.id, sha256(token))
        log.debug("session started user={}", user.id)
        return token
    }

    fun resetCode(user: User): String {
        val code = SecureRandom().nextInt(1_000_000).toString().padStart(6, '0')
        sessions.saveReset(user.id, sha256(code))
        return code
    }

    /** Only the colour of the picture next to the name. */
    fun avatarColour(): Int = Random().nextInt(12)
}
