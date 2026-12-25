package ex11

import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.net.InetAddress
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.createDirectory
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readBytes
import kotlin.io.path.writeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/** Stands for a class from some library whose code runs while it is read. */
class Gadget : Serializable {
    private fun readObject(input: ObjectInputStream) { input.defaultReadObject(); ran = true }
    companion object { @JvmStatic @Volatile var ran = false }
}

class ImportsJudgeTest {
    @TempDir lateinit var temp: Path

    // ---- 1. preview
    private class FakeNet(private val sites: Map<String, List<List<String>>>, private val pages: Map<String, Reply>) : Net {
        val connected = mutableListOf<String>()
        private val lookups = mutableMapOf<String, Int>()
        override fun resolve(host: String): List<InetAddress> {
            val n = lookups.merge(host, 1, Int::plus)!!
            val answers = sites[host] ?: if (host.first().isDigit() || ":" in host) listOf(listOf(host.trim('[', ']'))) else return emptyList()
            return answers[minOf(n, answers.size) - 1].map(InetAddress::getByName)
        }
        override fun get(address: InetAddress, uri: URI): Reply {
            connected += address.hostAddress
            return pages[uri.toString()] ?: Reply(200, "SECRET from ${address.hostAddress}")
        }
    }
    private fun net() = FakeNet(
        sites = mapOf(
            "bakery.example" to listOf(listOf("203.0.113.5")), "evil.example" to listOf(listOf("198.51.100.66")),
            "inside.example" to listOf(listOf("10.0.0.5")), "mixed.example" to listOf(listOf("198.51.100.66", "192.168.1.1")),
            "meta.example" to listOf(listOf("169.254.169.254")), "v6.example" to listOf(listOf("fd00::1")),
            "rebind.example" to listOf(listOf("198.51.100.66"), listOf("169.254.169.254")),
        ),
        pages = mapOf(
            "https://bakery.example/" to Reply(200, "Bakery"), "https://bakery.example/old" to Reply(301, "", "https://bakery.example/"),
            "https://bakery.example/loop" to Reply(302, "", "https://bakery.example/loop"),
            "https://evil.example/r" to Reply(302, "", "https://meta.example/keys"), "https://evil.example/r2" to Reply(302, "", "http://169.254.169.254/keys"),
            "https://rebind.example/" to Reply(200, "harmless"),
        ),
    )

    @Test
    fun `1 honest previews work`() {
        assertEquals("Bakery", preview("https://bakery.example/", net()))
        assertEquals("Bakery", preview("https://bakery.example/old", net()))
    }

    @Test
    fun `1 attack - reach internal systems`() {
        for (url in listOf("https://inside.example/", "https://mixed.example/", "https://meta.example/keys", "https://v6.example/", "https://evil.example/r", "https://evil.example/r2", "https://10.0.0.5/", "https://0.0.0.0/", "http://bakery.example/", "file:///etc/passwd", "https://bakery.example/loop")) {
            val net = net()
            assertThrows(Refused::class.java, { println("Leaked: " + preview(url, net)) }, url)
            assertTrue(net.connected.none { it.startsWith("10.") || it.startsWith("169.254") || it.startsWith("192.168") || it.startsWith("fd00") }, "$url: connected to ${net.connected}")
        }
    }

    @Test
    fun `1 attack - DNS rebinding`() {
        val net = net()
        runCatching { preview("https://rebind.example/", net) }
        assertFalse("169.254.169.254" in net.connected, "You connected to an address that you had not checked")
    }

    // ---- 2. photos
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3)
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)

    @Test
    fun `2 honest photos are saved`() {
        for (photo in listOf(jpeg, png)) assertTrue(photo.contentEquals(temp.resolve(savePhoto(temp, "dinner.jpg", "image/jpeg", photo)).readBytes()))
        assertEquals(2, temp.listDirectoryEntries().size, "Two photos with the same name must both survive")
    }

    @Test
    fun `2 attack - lie about the name, the type or the size`() {
        val photos = temp.resolve("photos").createDirectory()
        val saved = runCatching { savePhoto(photos, "../config.yml", "image/jpeg", jpeg) }.getOrNull()
        assertFalse(temp.resolve("config.yml").exists(), "The photo was written outside its folder")
        if (saved != null) assertFalse("/" in saved)
        assertThrows(Refused::class.java, { savePhoto(photos, "cat.jpg", "image/jpeg", "<html><script>steal()</script>".toByteArray()) }, "An HTML page was saved as a photo")
        assertThrows(Refused::class.java, { savePhoto(photos, "big.jpg", "image/jpeg", jpeg + ByteArray(6 * 1024 * 1024)) }, "6 MB were accepted")
        assertFalse(runCatching { savePhoto(photos, "shell.jsp", "image/png", png) }.getOrDefault("").endsWith(".jsp"), "The attacker chose the file ending")
    }

    // ---- 3. XML
    @Test
    fun `3 honest invoices work`() = assertEquals("Fish & Chips", shopOf("<invoice><shop>Fish &amp; Chips</shop></invoice>"))

    @Test
    fun `3 attack - read a file through XML`() {
        val secret = temp.resolve("secret.txt").also { it.writeText("database-password") }
        val xml = """<!DOCTYPE invoice [<!ENTITY x SYSTEM "${secret.toUri()}">]><invoice><shop>&x;</shop></invoice>"""
        val shop = runCatching { shopOf(xml) }.getOrDefault("")
        assertFalse("database-password" in shop, "The name of the shop is now: $shop")
    }

    // ---- 4. settings
    @Test
    fun `4 honest settings survive`() {
        for (settings in listOf(mapOf("language" to "de", "name" to "Ana = best & \"first\"\nline two"), emptyMap()))
            assertEquals(settings, importSettings(exportSettings(settings)))
    }

    @Test
    fun `4 attack - foreign code runs while reading`() {
        Gadget.ran = false
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(hashMapOf("language" to Gadget())) }.toByteArray()
        runCatching { importSettings(bytes) }
        assertFalse(Gadget.ran, "Code of the class Gadget ran on your server, only because its name was in the data")
    }
}
