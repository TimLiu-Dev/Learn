import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChainTest {
    val root = Cert("Root CA", "Root CA", emptyList(), notAfter = 900, isCa = true)
    val inter = Cert("Issuing CA", "Root CA", emptyList(), notAfter = 500, isCa = true)
    val leaf = Cert("shop", "Issuing CA", listOf("shop.example.com", "*.shop.example.com"), notAfter = 100, isCa = false)
    val anchors = setOf("Root CA")

    @Test fun `a good chain to a trusted root is OK`() {
        assertEquals("OK", validate(listOf(leaf, inter, root), anchors, 50, "shop.example.com"))
        assertEquals("the root may be left out", "OK", validate(listOf(leaf, inter), anchors, 50, "shop.example.com"))
    }

    @Test fun `a server that forgets its intermediate is untrusted`() {
        assertEquals("UNTRUSTED", validate(listOf(leaf), anchors, 50, "shop.example.com"))
    }

    @Test fun `a self-signed impostor is untrusted`() {
        val impostor = Cert("shop", "shop", listOf("shop.example.com"), 100, isCa = false)
        assertEquals("UNTRUSTED", validate(listOf(impostor), anchors, 50, "shop.example.com"))
    }

    @Test fun `expiry, broken links and non-CA issuers are caught`() {
        assertEquals("EXPIRED", validate(listOf(leaf, inter, root), anchors, 101, "shop.example.com"))
        val other = Cert("Other CA", "Root CA", emptyList(), 500, isCa = true)
        assertEquals("BROKEN_CHAIN", validate(listOf(leaf, other, root), anchors, 50, "shop.example.com"))
        val notCa = inter.copy(isCa = false)
        assertEquals("a leaf can't issue certificates", "NOT_A_CA", validate(listOf(leaf, notCa, root), anchors, 50, "shop.example.com"))
    }

    @Test fun `the leaf must name the host`() {
        assertEquals("OK", validate(listOf(leaf, inter), anchors, 50, "api.shop.example.com"))
        assertEquals("WRONG_HOST", validate(listOf(leaf, inter), anchors, 50, "127.0.0.1"))
        assertEquals("WRONG_HOST", validate(listOf(leaf, inter), anchors, 50, "evil.com"))
    }

    @Test fun `a wildcard stands for exactly one left-most label`() {
        assertTrue(nameMatches("*.example.com", "api.example.com"))
        assertTrue("case doesn't matter", nameMatches("*.Example.COM", "API.example.com"))
        assertFalse("not the bare domain", nameMatches("*.example.com", "example.com"))
        assertFalse("not two labels", nameMatches("*.example.com", "a.b.example.com"))
        assertFalse("only the left-most label", nameMatches("api.*.com", "api.example.com"))
        assertFalse("a dot is not a label", nameMatches("*.example.com", "evil.com.example.com.attacker.net"))
    }
}
