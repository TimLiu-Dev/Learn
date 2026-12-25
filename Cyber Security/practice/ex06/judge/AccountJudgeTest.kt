package ex06

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Plays honest users and attackers. It can turn the clock and read all emails. */
class AccountJudgeTest {
    private class FakeWorld : World {
        var time = 1_764_558_842_000
        var slowHashes = 0
        val emails = mutableListOf<Pair<String, String>>()
        val tokens = mutableListOf<String>()
        override fun now() = time
        override fun randomToken() = UUID.randomUUID().toString().also(tokens::add)
        override fun slowHash(password: String): String { slowHashes++; return "slow:${password.hashCode()}" }
        override fun sha256(text: String) = "sha256:${text.hashCode()}"
        override fun checkCode(userId: Int, code: String) = code == "123456"
        override fun sendEmail(to: String, text: String) { emails += to to text }
        fun minutes(n: Int) { time += n * 60_000L }
        fun lastToken() = tokens.last { token -> emails.any { token in it.second } }
    }

    private val world = FakeWorld()
    private val service = AccountService(
        world,
        listOf(User(1, "ana@x", world.slowHash("ana-pw"), false), User(2, "ben@x", world.slowHash("ben-pw"), true)) +
            (10..60).map { User(it, "u$it@x", world.slowHash("pw$it"), false) },
    )

    private fun login(email: String = "ana@x", password: String = "ana-pw", address: String = "home", old: String? = null) =
        service.login(email, password, address, old)
    private fun LoginResult.session() = (this as? LoginResult.Ok)?.sessionId ?: error("Expected a successful login, but got $this")

    @Test
    fun `honest users can log in, use the second factor, and mistype once`() {
        assertEquals(1, service.userOf(login().session()))
        assertEquals(LoginResult.Refused, login(password = "typo"))
        login().session()
        val step = login("ben@x", "ben-pw") as LoginResult.CodeNeeded
        assertEquals(LoginResult.Refused, service.confirmCode(step.pendingId, "000000"))
        assertEquals(2, service.userOf(service.confirmCode(step.pendingId, "123456").session()))
    }

    @Test
    fun `attack - guess one password many times`() {
        repeat(10) { login(password = "guess$it", address = "a$it") }
        assertEquals(LoginResult.TooManyTries, login(password = "guess", address = "z"), "10 wrong passwords for one account, and still no limit")
        world.minutes(60)
        login().session() // the owner is not locked out for ever
    }

    @Test
    fun `attack - one guess each for many accounts`() {
        val results = (10..60).map { login("u$it@x", "password1", "attacker") }
        assertEquals(LoginResult.TooManyTries, results.last(), "One address tried 51 accounts, and nothing stopped it")
        login().session() // Ana, at another address, is not affected
    }

    @Test
    fun `attack - find accounts by timing`() {
        login() // the first call may do some preparation
        fun hashes(email: String): Int { val before = world.slowHashes; login(email, "wrong"); return world.slowHashes - before }
        assertEquals(hashes("ana@x"), hashes("nobody@x"), "Unknown emails need less work, so the reply is faster")
    }

    @Test
    fun `attack - plant a session before the login`() {
        val planted = login("u10@x", "pw10").session()
        val mine = login(old = planted).session()
        assertNotEquals(planted, mine, "The session ID did not change at login")
        assertNull(service.userOf(planted), "The old session is still valid")
        val invented = login(old = "chosen-by-attacker").session()
        assertNotEquals("chosen-by-attacker", invented, "The attacker can choose the session ID")
    }

    @Test
    fun `attack - skip the second factor`() {
        val step = login("ben@x", "ben-pw") as LoginResult.CodeNeeded
        assertNull(service.userOf(step.pendingId), "The password alone already gives a working session")
        repeat(20) { service.confirmCode(step.pendingId, "%06d".format(it)) }
        assertEquals(LoginResult.Refused, service.confirmCode(step.pendingId, "123456"), "After 20 wrong codes, this login must be over")
    }

    @Test
    fun `attack - use a session after logout or much later`() {
        val first = login().session()
        service.logout(first)
        assertNull(service.userOf(first), "The session still works after logout")

        val unused = login().session()
        world.minutes(3 * 60)
        assertNull(service.userOf(unused), "A session that nobody used for 3 hours still works")

        val busy = login().session()
        repeat(25 * 4) { world.minutes(15); service.userOf(busy) }
        assertNull(service.userOf(busy), "A stolen session that is used all the time lives for ever")
    }

    @Test
    fun `sessions stay alive during normal use`() {
        val session = login().session()
        repeat(8) { world.minutes(15); assertEquals(1, service.userOf(session), "Ana was logged out while using the app") }
    }

    @Test
    fun `reset works once and for a short time`() {
        service.forgot("ana@x")
        val first = world.lastToken()
        assertTrue(service.reset(first, "new-pw"))
        assertFalse(service.reset(first, "attacker"), "A reset token worked twice")
        login(password = "new-pw").session()

        service.forgot("ana@x")
        world.minutes(120)
        assertFalse(service.reset(world.lastToken(), "attacker"), "A reset token still works after two hours")
    }

    @Test
    fun `reset logs attackers out and tells the owner`() {
        val stolen = login().session()
        val other = login("u10@x", "pw10").session()
        service.forgot("ana@x")
        service.reset(world.lastToken(), "new-pw")
        assertNull(service.userOf(stolen), "The attacker's session survived the reset")
        assertEquals(10, service.userOf(other), "Another user was logged out")
        assertEquals(2, world.emails.count { it.first == "ana@x" }, "Ana gets one email with the code and one that says: your password was changed")
    }

    @Test
    fun `a newer reset replaces the older one`() {
        service.forgot("ana@x")
        val old = world.lastToken()
        service.forgot("ana@x")
        assertFalse(service.reset(old, "attacker"), "The older token still works")
        assertTrue(service.reset(world.lastToken(), "new-pw"))
    }
}
