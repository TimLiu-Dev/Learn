package ex06

/** Everything around the service. The judge replaces these with its own versions. */
interface World {
    fun now(): Long                                   // milliseconds
    fun randomToken(): String                         // SecureRandom, 128 bits
    fun slowHash(password: String): String            // stands for Argon2id
    fun sha256(text: String): String
    fun checkCode(userId: Int, code: String): Boolean // the second factor (TOTP)
    fun sendEmail(to: String, text: String)
}

class User(val id: Int, val email: String, var passwordHash: String, val usesCode: Boolean)

sealed interface LoginResult {
    /** [sessionId] works for [AccountService.userOf]. */
    data class Ok(val sessionId: String) : LoginResult
    /** The password was right. The app now asks for the code and calls [AccountService.confirmCode]. */
    data class CodeNeeded(val pendingId: String) : LoginResult
    /** One result for a wrong email, a wrong password and a wrong code. */
    data object Refused : LoginResult
    data object TooManyTries : LoginResult
}

class AccountService(private val world: World, users: List<User>) {
    private val usersByEmail = users.associateBy { it.email }
    private val sessions = mutableMapOf<String, Int>()     // sessionId -> userId
    private val resets = mutableMapOf<String, String>()    // token -> email

    /** [oldSessionId] is the session cookie that came with the request, if any. */
    fun login(email: String, password: String, address: String, oldSessionId: String? = null): LoginResult {
        val user = usersByEmail[email] ?: return LoginResult.Refused
        if (world.slowHash(password) != user.passwordHash) return LoginResult.Refused
        val sessionId = oldSessionId ?: world.randomToken()
        sessions[sessionId] = user.id
        return if (user.usesCode) LoginResult.CodeNeeded(sessionId) else LoginResult.Ok(sessionId)
    }

    fun confirmCode(pendingId: String, code: String): LoginResult {
        val userId = sessions[pendingId] ?: return LoginResult.Refused
        return if (world.checkCode(userId, code)) LoginResult.Ok(pendingId) else LoginResult.Refused
    }

    /** Which user is logged in with this session? Null when nobody is. */
    fun userOf(sessionId: String): Int? = sessions[sessionId]

    fun logout(sessionId: String) {
        // The app deletes the cookie.
    }

    fun forgot(email: String) {
        if (email !in usersByEmail) return
        val token = world.randomToken()
        resets[token] = email
        world.sendEmail(email, "Your code: $token")
    }

    fun reset(token: String, newPassword: String): Boolean {
        val email = resets[token] ?: return false
        usersByEmail.getValue(email).passwordHash = world.slowHash(newPassword)
        return true
    }
}
