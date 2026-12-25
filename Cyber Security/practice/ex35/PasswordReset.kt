package com.splitsafe.api

// Interview A, part 1. 15 minutes. Speak aloud.
@RestController
class PasswordResetController(private val db: Database, private val mail: Mail, private val log: Logger) {

    @PostMapping("/password/forgot")
    fun forgot(@RequestBody body: Forgot, @RequestHeader("Host") host: String): Map<String, String> {
        val user = db.findUserByEmail(body.email) ?: throw NotFound("No account with this address")
        val token = UUID.randomUUID().toString()
        db.update("UPDATE users SET reset_token = ? WHERE id = ?", token, user.id)
        mail.send(user.email, "New password", "Open https://$host/reset?token=$token")
        log.info("reset requested user={}", user.id)
        return mapOf("status" to "sent")
    }

    @PostMapping("/password/reset")
    fun reset(@RequestBody body: Reset): Map<String, String> {
        val user = db.query("SELECT * FROM users WHERE reset_token = ?", body.token).firstOrNull()
            ?: throw BadRequest("Wrong token")
        if (body.password.length < 4) throw BadRequest("Too short")
        db.update("UPDATE users SET password_hash = ? WHERE id = ?", argon2(body.password), user.id)
        return mapOf("status" to "changed", "email" to user.email)
    }
}
