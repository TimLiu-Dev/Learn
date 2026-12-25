package ex11

import java.io.ByteArrayInputStream
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.file.Path
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.writeBytes

class Refused(message: String) : RuntimeException(message)

data class Reply(val status: Int, val body: String, val location: String? = null)

/** The network. The judge replaces it with its own version. */
interface Net {
    fun resolve(host: String): List<InetAddress>
    /** Connects to [address] and asks for [uri]. Does not follow redirects. */
    fun get(address: InetAddress, uri: URI): Reply
}

/** 1. Loads the page behind a link, for a preview. At most 3 redirects. */
fun preview(url: String, net: Net): String {
    var uri = parse(url)
    repeat(4) { // the first page and 3 redirects. Every round runs all checks
        val addresses = net.resolve(uri.host)
        if (addresses.isEmpty() || !addresses.all(::isPublic)) throw Refused("internal address")
        val reply = net.get(addresses.first(), uri)
        if (reply.status !in 300..399) return reply.body
        uri = parse(reply.location ?: throw Refused("redirect without a target"))
    }
    throw Refused("too many redirects")
}

private fun parse(url: String): URI {
    val uri = runCatching { URI(url) }.getOrNull()
    if (uri?.scheme != "https" || uri.host == null) throw Refused("only https")
    return uri
}

/** Java has no method for this. In production, prefer a maintained library and a network rule as a second net. */
private fun isPublic(address: InetAddress): Boolean {
    if (address.isLoopbackAddress || address.isAnyLocalAddress || address.isLinkLocalAddress || address.isSiteLocalAddress || address.isMulticastAddress) return false
    val bytes = address.address.map { it.toInt() and 0xff }
    if (address is Inet6Address) return bytes[0] and 0xfe != 0xfc              // fc00::/7, private networks
    return !(bytes[0] == 100 && bytes[1] in 64..127) && bytes[0] != 0          // shared provider networks, 0.0.0.0/8
}

/** 2. Saves a photo and returns its file name. JPEG and PNG, at most 5 MB. */
fun savePhoto(folder: Path, name: String, contentType: String, bytes: ByteArray): String {
    if (bytes.size > 5 * 1024 * 1024) throw Refused("too large")
    val extension = when {
        bytes.startsWith(0xFF, 0xD8, 0xFF) -> "jpg"
        bytes.startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> "png"
        else -> throw Refused("not an image")
    }
    // The first bytes are only a first check. A real service now decodes the image and writes a new one.
    val ownName = "${UUID.randomUUID()}.$extension"
    folder.resolve(ownName).writeBytes(bytes)
    return ownName
}

private fun ByteArray.startsWith(vararg expected: Int) =
    size >= expected.size && expected.indices.all { this[it].toInt() and 0xff == expected[it] }

/** 3. Reads the shop from a partner's invoice: <invoice><shop>Bakery</shop></invoice> */
fun shopOf(xml: String): String {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    val document = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray()))
    return document.getElementsByTagName("shop").item(0).textContent.trim()
}

/** 4. The app saves the settings on the phone and sends them back on a new phone. Only text, no objects. */
fun exportSettings(settings: Map<String, String>): ByteArray =
    settings.entries.joinToString("\n") { (key, value) -> encode(key) + "=" + encode(value) }.toByteArray()

fun importSettings(bytes: ByteArray): Map<String, String> =
    bytes.decodeToString().lines().filter { it.isNotEmpty() }.associate {
        if ("=" !in it) throw Refused("not a settings file")
        URLDecoder.decode(it.substringBefore("="), Charsets.UTF_8) to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8)
    }

private fun encode(text: String) = URLEncoder.encode(text, Charsets.UTF_8)
