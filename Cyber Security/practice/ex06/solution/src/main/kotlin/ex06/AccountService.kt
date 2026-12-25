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
    private class Session(val userId: Int, val startedAt: Long, var usedAt: Long)
    private class Pending(val userId: Int, val until: Long, var triesLeft: Int = 5)
    private class Reset(val email: String, val until: Long)

    private val usersByEmail = users.associateBy { it.email }
    private val sessions = mutableMapOf<String, Session>()
    private val pending = mutableMapOf<String, Pending>()
    private val resets = mutableMapOf<String, Reset>()              // key: hash of the token
    private val failures = mutableMapOf<String, MutableList<Long>>() // key: account or address
    private val dummyHash = world.slowHash("nobody has this password")

    /** [oldSessionId] is the session cookie that came with the request, if any. */
    fun login(email: String, password: String, address: String, oldSessionId: String? = null): LoginResult {
        val limits = listOf("account $email" to MAX_PER_ACCOUNT, "address $address" to MAX_PER_ADDRESS)
        if (limits.any { (key, max) -> recentFailures(key) >= max }) return LoginResult.TooManyTries

        val user = usersByEmail[email]
        val hash = world.slowHash(password) // always, so that unknown emails take the same time
        if (hash != (user?.passwordHash ?: dummyHash) || user == null) {
            limits.forEach { (key, _) -> failures.getOrPut(key) { mutableListOf() } += world.now() }
            return LoginResult.Refused
        }

        failures.remove("account $email")
        oldSessionId?.let(sessions::remove)
        if (!user.usesCode) return LoginResult.Ok(newSession(user.id))
        val pendingId = world.randomToken()
        pending[pendingId] = Pending(user.id, world.now() + 5 * MINUTE)
        return LoginResult.CodeNeeded(pendingId)
    }

    fun confirmCode(pendingId: String, code: String): LoginResult {
        val login = pending[pendingId] ?: return LoginResult.Refused
        if (world.now() > login.until || login.triesLeft-- <= 0) {
            pending.remove(pendingId)
            return LoginResult.Refused
        }
        if (!world.checkCode(login.userId, code)) return LoginResult.Refused
        pending.remove(pendingId)
        return LoginResult.Ok(newSession(login.userId))
    }

    /** Which user is logged in with this session? Null when nobody is. */
    fun userOf(sessionId: String): Int? {
        val session = sessions[sessionId] ?: return null
        val now = world.now()
        if (now - session.usedAt > MAX_IDLE || now - session.startedAt > MAX_AGE) {
            sessions.remove(sessionId)
            return null
        }
        session.usedAt = now
        return session.userId
    }

    fun logout(sessionId: String) {
        sessions.remove(sessionId)
    }

    fun forgot(email: String) {
        if (email !in usersByEmail) return
        val token = world.randomToken()
        resets.values.removeIf { it.email == email }
        resets[world.sha256(token)] = Reset(email, world.now() + 15 * MINUTE)
        world.sendEmail(email, "Your code: $token")
    }

    fun reset(token: String, newPassword: String): Boolean {
        val entry = resets.remove(world.sha256(token)) ?: return false
        if (world.now() > entry.until) return false
        val user = usersByEmail.getValue(entry.email)
        user.passwordHash = world.slowHash(newPassword)
        sessions.values.removeIf { it.userId == user.id }
        pending.values.removeIf { it.userId == user.id }
        world.sendEmail(entry.email, "Your password was changed. If this was not you, contact us.")
        return true
    }

    private fun newSession(userId: Int): String =
        world.randomToken().also { sessions[it] = Session(userId, world.now(), world.now()) }

    private fun recentFailures(key: String): Int {
        val times = failures[key] ?: return 0
        times.removeIf { world.now() - it > 15 * MINUTE }
        return times.size
    }

    private companion object {
        const val MINUTE = 60_000L
        const val MAX_IDLE = 30 * MINUTE
        const val MAX_AGE = 12 * 60 * MINUTE
        const val MAX_PER_ACCOUNT = 5
        const val MAX_PER_ADDRESS = 20
    }
}
