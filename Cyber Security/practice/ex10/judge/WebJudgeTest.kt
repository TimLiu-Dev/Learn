package ex10

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WebJudgeTest {
    private val app = WebApp()
    private val own = mapOf("origin" to OWN_ORIGIN)
    private val loginReply = app.handle(Request("POST", "/login", own, mapOf("user" to "ana", "password" to "ana-demo")))
    private val setCookie = loginReply.header("Set-Cookie").orEmpty()
    private val cookie = mapOf("cookie" to setCookie.substringBefore(";"))

    private fun Response.header(name: String) = headers.lastOrNull { it.first.equals(name, ignoreCase = true) }?.second
    private fun post(path: String, form: Map<String, String>, origin: String? = OWN_ORIGIN) =
        app.handle(Request("POST", path, cookie + listOfNotNull(origin?.let { "origin" to it }), form))
    private fun home() = app.handle(Request("GET", "/", cookie))
    private fun me(origin: String? = null) = app.handle(Request("GET", "/api/me", cookie + listOfNotNull(origin?.let { "origin" to it })))
    private fun comment(text: String, link: String = "https://a.example") = post("/comments", mapOf("text" to text, "link" to link)).let { home().body.substringBefore("<form") }

    @Test
    fun `honest use works`() {
        post("/pay", mapOf("to" to "ben", "cents" to "100"))
        assertTrue("\"cents\":9900" in me().body, "Ana paid 100 cents on the real page: ${me().body}")
        val page = comment("Fish & Chips", "https://fish.example/menu")
        assertTrue("Fish &amp; Chips" in page || "Fish & Chips" in page, "The comment should appear")
        assertTrue("https://fish.example/menu" in page, "The honest link should appear")
        assertEquals(PARTNER_ORIGIN, me(PARTNER_ORIGIN).header("Access-Control-Allow-Origin"), "The partner may read /api/me")
    }

    @Test
    fun `attack - script in a comment`() {
        for (text in listOf("<script>steal()</script>", "<img src=x onerror=steal()>", "<svg/onload=steal()>")) {
            val page = comment(text)
            assertFalse(Regex("<(script|img|svg)", RegexOption.IGNORE_CASE).containsMatchIn(page), "The browser will run: $text")
        }
    }

    @Test
    fun `attack - script in a link`() {
        assertFalse("javascript:" in comment("hi", "javascript:steal()").lowercase(), "A click runs the attacker's script")
        assertFalse(Regex("<a href=\"[^\"]*\"\\s+onclick=").containsMatchIn(comment("hi", "https://a.example\" onclick=\"steal()")), "The link escapes from its attribute")
    }

    @Test
    fun `second net - a content security policy`() {
        val rules = home().header("Content-Security-Policy").orEmpty().split(";").map { it.trim().split(Regex("\\s+")) }.associate { it.first() to it.drop(1) }
        val scripts = rules["script-src"] ?: rules["default-src"]
        assertTrue(scripts != null && "*" !in scripts && "'unsafe-inline'" !in scripts, "Scripts need a strict rule. Found: $rules")
        for (name in listOf("object-src", "base-uri", "frame-ancestors")) assertEquals(listOf("'none'"), rules[name], name)
        assertEquals("nosniff", home().header("X-Content-Type-Options"))
    }

    @Test
    fun `attack - another website sends the pay form`() {
        for (origin in listOf("http://localhost:8098", "null", "$OWN_ORIGIN.evil.example", "https://evil.example/?$OWN_ORIGIN"))
            post("/pay", mapOf("to" to "mallory", "cents" to "4500"), origin)
        assertTrue("\"cents\":10000" in me().body, "Money left Ana's account: ${me().body}")
    }

    @Test
    fun `attack - a link that pays`() {
        app.handle(Request("GET", "/pay", cookie, mapOf("to" to "mallory", "cents" to "4500")))
        assertTrue("\"cents\":10000" in me().body, "GET /pay changed data. SameSite=Lax does not protect against links")
    }

    @Test
    fun `the session cookie is protected`() {
        val flags = setCookie.split(";").map { it.trim().lowercase() }
        assertTrue("httponly" in flags, "HttpOnly is missing: $setCookie")
        assertTrue("secure" in flags, "Secure is missing: $setCookie")
        assertTrue("samesite=lax" in flags || "samesite=strict" in flags, "SameSite must be Lax or Strict: $setCookie")
    }

    @Test
    fun `attack - another website reads the data`() {
        for (origin in listOf("http://localhost:8098", "null", "$PARTNER_ORIGIN.evil.example", "http://partner.splitsafe.test")) {
            val allowed = me(origin).header("Access-Control-Allow-Origin")
            assertTrue(allowed != origin && allowed != "*", "$origin may read Ana's balance")
        }
    }
}
