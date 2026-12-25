package com.splitsafe.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * SPOILER. Do not read this file before your report is finished. It contains all findings.
 * The names of the checks say nothing on purpose.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = ["spring.datasource.url=jdbc:h2:mem:judge;DB_CLOSE_DELAY=-1"])
class JudgeTest(@param:Autowired private val seed: Seed, @param:Autowired private val db: JdbcTemplate, @param:LocalServerPort private val port: Int) {
    private val http = HttpClient.newHttpClient()

    @BeforeEach fun clean() = seed.reset()

    private fun call(method: String, path: String, body: String? = null, token: String? = null, headers: Map<String, String> = emptyMap()): HttpResponse<String> {
        val request = HttpRequest.newBuilder(URI("http://127.0.0.1:$port$path")).header("Content-Type", "application/json")
            .method(method, body?.let(HttpRequest.BodyPublishers::ofString) ?: HttpRequest.BodyPublishers.noBody())
        token?.let { request.header("Authorization", "Bearer $it") }
        headers.forEach(request::header)
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }
    private fun tryLogin(name: String, password: String) = call("POST", "/login", """{"email":"$name@splitsafe.test","password":"$password"}""")
    private fun login(name: String, password: String = "$name-demo") = Regex("\"token\":\"([^\"]+)\"").find(tryLogin(name, password).body())?.groupValues?.get(1) ?: error("$name cannot log in")
    private fun cents(id: Int) = db.queryForObject("SELECT cents FROM users WHERE id = ?", Long::class.java, id)!!
    private fun approved(id: Int) = db.queryForObject("SELECT approved FROM receipts WHERE id = ?", Boolean::class.java, id)!!
    private fun lastMail() = db.queryForObject("SELECT text FROM mails ORDER BY id DESC LIMIT 1", String::class.java)!!.substringAfter("code: ").trim()
    private fun forgot(name: String): String { call("POST", "/password/forgot", """{"email":"$name@splitsafe.test"}"""); return lastMail() }
    private fun reset(code: String, password: String) = call("POST", "/password/reset", """{"token":"$code","password":"$password"}""").statusCode()

    @Test
    fun `honest users can do everything they need`() {
        val ana = login("ana"); val ben = login("ben"); val sam = login("sam")
        assertTrue("ana@splitsafe.test" in call("GET", "/me", token = ana).body(), "GET /me")
        assertEquals(200, call("GET", "/receipts/1002", token = ana).statusCode(), "Ana is in the group and may see Ben's receipt")
        val sorted = call("GET", "/groups/7/receipts?sort=shop", token = ana).body()
        assertTrue(sorted.indexOf("Bakery") in 0..<sorted.indexOf("Hotel"), "Sorting by shop: $sorted")
        assertEquals(200, call("PATCH", "/receipts/1002", """{"shop":"Mario's","cents":1300}""", ben).statusCode(), "Ben edits his own receipt")
        assertTrue("1300" in call("GET", "/receipts/1002", token = ben).body(), "The change is saved")
        assertEquals(200, call("POST", "/receipts/1002/approve", token = ana).statusCode(), "Ana owns the group and approves")
        assertEquals(200, call("POST", "/payments", """{"to":2,"cents":2500}""", ana).statusCode(), "Ana pays Ben")
        assertEquals(7_500L to 12_500L, cents(1) to cents(2), "The balances after the payment")
        assertEquals(200, call("GET", "/support/payments", token = sam).statusCode(), "Sam works in support")
        assertTrue("Museum" in call("GET", "/receipts/1004/print", token = ana).body(), "Printing")
        assertEquals(200, reset(forgot("cleo"), "a new long password"), "Cleo chooses a new password")
        login("cleo", "a new long password")
        assertEquals(200, call("DELETE", "/groups/7/members/2", token = ben).statusCode(), "Ben leaves the group")
    }

    @Test fun `check 01`() { assertEquals(404, call("GET", "/receipts/1003", token = login("ben")).statusCode()) }

    @Test
    fun `check 02`() {
        val order = URLEncoder.encode("CASE WHEN (SELECT role FROM users WHERE id = 5) = 'SUPPORT' THEN -id ELSE id END", Charsets.UTF_8)
        val reply = call("GET", "/groups/7/receipts?sort=$order", token = login("ben"))
        assertTrue(reply.statusCode() != 200 || reply.body().indexOf("1001") < reply.body().indexOf("1004"))
        assertTrue(reply.statusCode() < 500)
    }

    @Test fun `check 03`() { assertFalse("\$2a\$" in call("GET", "/me", token = login("ben")).body()) }

    @Test
    fun `check 04`() {
        val ben = login("ben")
        call("PATCH", "/receipts/1002", """{"approved":true}""", ben)
        assertFalse(approved(1002))
        call("PATCH", "/receipts/1001", """{"cents":1}""", ben)
        call("PATCH", "/receipts/1004", """{"cents":999999}""", ben)
        assertEquals(listOf(18_000L, 3_600L), db.queryForList("SELECT cents FROM receipts WHERE id IN (1001, 1004) ORDER BY id", Long::class.java))
    }

    @Test
    fun `check 05`() {
        assertEquals(403, call("DELETE", "/groups/7/members/1", token = login("ben")).statusCode())
        assertEquals(1, db.queryForObject("SELECT count(*) FROM members WHERE group_id = 7 AND user_id = 1", Int::class.java))
    }

    @Test
    fun `check 06`() {
        call("POST", "/payments", """{"to":1,"cents":-5000}""", login("ben"))
        assertEquals(10_000L, cents(1))
    }

    @Test
    fun `check 07`() {
        val ben = login("ben")
        Executors.newFixedThreadPool(16).use { pool -> pool.invokeAll(List(32) { Callable { call("POST", "/payments", """{"to":3,"cents":8000}""", ben) } }) }
        assertEquals(2_000L to 18_000L, cents(2) to cents(3))
    }

    @Test
    fun `check 08`() {
        val codes = List(12) { tryLogin("dora", "wrong$it").statusCode() }
        assertEquals(429, codes.last())
        assertEquals(401, codes.first())
    }

    @Test
    fun `check 09`() {
        val known = tryLogin("ana", "x"); val unknown = tryLogin("nobody", "x")
        fun clean(text: String) = text.replace(Regex("\"timestamp\":\"[^\"]*\""), "")
        assertEquals(known.statusCode() to clean(known.body()), unknown.statusCode() to clean(unknown.body()))
    }

    @Test
    fun `check 10`() {
        val stolen = login("ana")
        val before = System.currentTimeMillis()
        val code = forgot("ana")
        assertFalse((before - 5..System.currentTimeMillis() + 5).any { "$it" in code })
        assertEquals(200, reset(code, "a new long password"))
        assertFalse(reset(code, "attacker password") == 200)
        assertEquals(401, call("GET", "/me", token = stolen).statusCode())
    }

    @Test
    fun `check 11`() {
        val ana = login("ana")
        call("POST", "/logout", token = ana)
        assertEquals(401, call("GET", "/me", token = ana).statusCode())
    }

    @Test
    fun `check 12`() {
        val ben = login("ben")
        call("PATCH", "/receipts/1002", """{"note":"<img src=x onerror=steal()>"}""", ben)
        assertFalse("<img" in call("GET", "/receipts/1002/print", token = ben).body())
    }

    @Test
    fun `check 13`() { assertEquals(403, call("GET", "/support/payments", token = login("ben"), headers = mapOf("X-Role" to "SUPPORT")).statusCode()) }

    @Test
    fun `check 14`() {
        for (reply in listOf(call("GET", "/receipts/abc", token = login("ben")), call("POST", "/login", "{broken"), call("GET", "/receipts/9999", token = login("ben"))))
            assertFalse(Regex("\\bat (org|java|com)\\.|Exception|\\.kt:").containsMatchIn(reply.body()))
    }
}
