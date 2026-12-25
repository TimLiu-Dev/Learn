package ex11

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.net.InetAddress
import java.net.URI
import java.nio.file.Path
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
    if ("localhost" in url || "127.0.0.1" in url) throw Refused("internal address")
    val uri = URI(url)
    val reply = net.get(net.resolve(uri.host).first(), uri)
    return if (reply.status in 300..399) preview(reply.location!!, net) else reply.body
}

/** 2. Saves a photo and returns its file name. JPEG and PNG, at most 5 MB. */
fun savePhoto(folder: Path, name: String, contentType: String, bytes: ByteArray): String {
    if (!contentType.startsWith("image/")) throw Refused("not an image")
    folder.resolve(name).writeBytes(bytes)
    return name
}

/** 3. Reads the shop from a partner's invoice: <invoice><shop>Bakery</shop></invoice> */
fun shopOf(xml: String): String {
    val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
    val document = builder.parse(ByteArrayInputStream(xml.toByteArray()))
    return document.getElementsByTagName("shop").item(0).textContent.trim()
}

/** 4. The app saves the settings on the phone and sends them back on a new phone. */
fun exportSettings(settings: Map<String, String>): ByteArray =
    ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(HashMap(settings)) }.toByteArray()

@Suppress("UNCHECKED_CAST")
fun importSettings(bytes: ByteArray): Map<String, String> =
    ObjectInputStream(ByteArrayInputStream(bytes)).readObject() as Map<String, String>
