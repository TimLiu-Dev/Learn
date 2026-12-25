package com.splitsafe.api

import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.core.MethodParameter
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.HexFormat
import java.util.UUID

/** The logged in user. A controller function with this parameter needs a valid token. */
data class Caller(val id: Int, val role: String, val token: String)

fun refuse(status: HttpStatus, message: String): Nothing = throw ResponseStatusException(status, message)

@Component
class CallerResolver(private val db: JdbcTemplate) : HandlerMethodArgumentResolver, WebMvcConfigurer {
    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) { resolvers += this }
    override fun supportsParameter(parameter: MethodParameter) = parameter.parameterType == Caller::class.java

    override fun resolveArgument(parameter: MethodParameter, container: ModelAndViewContainer?, request: NativeWebRequest, binder: WebDataBinderFactory?): Any {
        val token = request.getHeader("Authorization")?.removePrefix("Bearer ") ?: refuse(HttpStatus.UNAUTHORIZED, "Log in first")
        return db.query("SELECT u.id, u.role FROM sessions s JOIN users u ON u.id = s.user_id WHERE s.token = ?", { row, _ ->
            Caller(row.getInt("id"), row.getString("role"), token)
        }, token).firstOrNull() ?: refuse(HttpStatus.UNAUTHORIZED, "Log in first")
    }
}

data class Login(val email: String, val password: String)
data class Forgot(val email: String)
data class Reset(val token: String, val password: String)

@RestController
class AuthController(private val db: JdbcTemplate, private val events: Events) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val unknownUser = passwords.encode(UUID.randomUUID().toString())

    @PostMapping("/login")
    fun login(@RequestBody body: Login, request: HttpServletRequest): Map<String, Any> {
        val since = System.currentTimeMillis() - 15 * MINUTE
        val failures = db.queryForObject("SELECT count(*) FROM login_failures WHERE email = ? AND at > ?", Int::class.java, body.email, since)!!
        if (failures >= 5) refuse(HttpStatus.TOO_MANY_REQUESTS, "Try again later")

        // The same work and the same reply for unknown emails and for wrong passwords.
        val user = db.queryForList("SELECT * FROM users WHERE email = ?", body.email).firstOrNull()
        val matches = passwords.matches(body.password, user?.get("PASSWORD_HASH") as String? ?: unknownUser)
        if (user == null || !matches) {
            db.update("INSERT INTO login_failures VALUES (?, ?)", body.email, System.currentTimeMillis())
            events.record("login", body.email, request.remoteAddr, "wrong_password")
            refuse(HttpStatus.UNAUTHORIZED, "Email or password is wrong")
        }
        db.update("DELETE FROM login_failures WHERE email = ?", body.email)
        val token = UUID.randomUUID().toString()
        db.update("INSERT INTO sessions VALUES (?, ?)", token, user["ID"])
        events.record("login", body.email, request.remoteAddr, "ok")
        return mapOf("token" to token)
    }

    @PostMapping("/logout")
    fun logout(caller: Caller): Map<String, String> {
        db.update("DELETE FROM sessions WHERE token = ?", caller.token)
        return mapOf("message" to "Logged out")
    }

    @PostMapping("/password/forgot")
    fun forgot(@RequestBody body: Forgot): Map<String, String> {
        val id = db.queryForList("SELECT id FROM users WHERE email = ?", Int::class.java, body.email).firstOrNull()
        if (id != null) {
            val token = HexFormat.of().formatHex(ByteArray(16).also(random::nextBytes))
            db.update("DELETE FROM resets WHERE user_id = ?", id)
            db.update("INSERT INTO resets VALUES (?, ?, ?)", sha256(token), id, System.currentTimeMillis())
            db.update("INSERT INTO mails(email, text) VALUES (?, ?)", body.email, "Your code: $token")
            log.info("Reset code sent to user {}", id)
        }
        return mapOf("message" to "If this account exists, we have sent an email")
    }

    @Transactional
    @PostMapping("/password/reset")
    fun reset(@RequestBody body: Reset): Map<String, String> {
        val hash = sha256(body.token)
        val id = db.queryForList("SELECT user_id FROM resets WHERE token_hash = ? AND created_at > ?", Int::class.java, hash, System.currentTimeMillis() - 15 * MINUTE).firstOrNull()
        // Only one request can delete the row, so the code works once.
        if (id == null || db.update("DELETE FROM resets WHERE token_hash = ?", hash) == 0) refuse(HttpStatus.BAD_REQUEST, "This code is not valid")
        db.update("DELETE FROM sessions WHERE user_id = ?", id)
        db.update("UPDATE users SET password_hash = ? WHERE id = ?", passwords.encode(body.password), id)
        return mapOf("message" to "Your password was changed")
    }

    @GetMapping("/me")
    fun me(caller: Caller): Map<String, Any?> =
        db.queryForMap("SELECT id, email, name, role, cents FROM users WHERE id = ?", caller.id).mapKeys { it.key.lowercase() }

    private val random = SecureRandom()
    private fun sha256(text: String) = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toByteArray()))

    private companion object { const val MINUTE = 60_000L }
}
