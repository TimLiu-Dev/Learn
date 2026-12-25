package com.splitsafe.api

import org.slf4j.LoggerFactory
import org.springframework.core.MethodParameter
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.*
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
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
            Caller(row.getInt("id"), request.getHeader("X-Role") ?: row.getString("role"), token)
        }, token).firstOrNull() ?: refuse(HttpStatus.UNAUTHORIZED, "Log in first")
    }
}

data class Login(val email: String, val password: String)
data class Forgot(val email: String)
data class Reset(val token: String, val password: String)

@RestController
class AuthController(private val db: JdbcTemplate) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping("/login")
    fun login(@RequestBody body: Login): Map<String, Any> {
        val user = db.queryForList("SELECT * FROM users WHERE email = ?", body.email).firstOrNull()
            ?: refuse(HttpStatus.UNAUTHORIZED, "There is no account with this email")
        if (!passwords.matches(body.password, user["PASSWORD_HASH"] as String)) refuse(HttpStatus.UNAUTHORIZED, "Wrong password")
        val token = UUID.randomUUID().toString()
        db.update("INSERT INTO sessions VALUES (?, ?)", token, user["ID"])
        return mapOf("token" to token)
    }

    @PostMapping("/logout")
    fun logout(caller: Caller) = mapOf("message" to "Please delete the token in the app")

    @PostMapping("/password/forgot")
    fun forgot(@RequestBody body: Forgot): Map<String, String> {
        val id = db.queryForList("SELECT id FROM users WHERE email = ?", Int::class.java, body.email).firstOrNull()
        if (id != null) {
            val token = "$id-${System.currentTimeMillis()}"
            db.update("INSERT INTO resets VALUES (?, ?, ?)", token, id, System.currentTimeMillis())
            db.update("INSERT INTO mails(email, text) VALUES (?, ?)", body.email, "Your code: $token")
            log.info("Reset code for {}: {}", body.email, token)
        }
        return mapOf("message" to "If this account exists, we have sent an email")
    }

    @PostMapping("/password/reset")
    fun reset(@RequestBody body: Reset): Map<String, String> {
        val id = db.queryForList("SELECT user_id FROM resets WHERE token = ?", Int::class.java, body.token).firstOrNull()
            ?: refuse(HttpStatus.BAD_REQUEST, "This code is not valid")
        db.update("UPDATE users SET password_hash = ? WHERE id = ?", passwords.encode(body.password), id)
        return mapOf("message" to "Your password was changed")
    }

    @GetMapping("/me")
    fun me(caller: Caller): Map<String, Any?> =
        db.queryForMap("SELECT * FROM users WHERE id = ?", caller.id).mapKeys { it.key.lowercase() }
}
