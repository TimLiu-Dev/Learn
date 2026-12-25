package ex16

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

const val ANDROID = "http://schemas.android.com/apk/res/android"

fun Element.android(name: String): String = getAttributeNS(ANDROID, name)
fun Element.all(tag: String): List<Element> = getElementsByTagName(tag).let { list -> List(list.length) { list.item(it) as Element } }

private fun Element.hasCategory(name: String) = all("category").any { it.android("name") == "android.intent.category.$name" }

fun audit(manifest: File): List<String> {
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    }
    val root = factory.newDocumentBuilder().parse(manifest).documentElement
    // "signature|knownSigner" is a level with a flag, so look at the first part.
    val levels = root.all("permission").associate { it.android("name") to it.android("protectionLevel").substringBefore("|") }

    fun guarded(permission: String) = levels[permission] == "signature"

    /** A provider can have different permissions for reading and writing. Both must be guarded. */
    fun Element.isGuarded(): Boolean {
        val general = android("permission")
        if (tagName != "provider") return guarded(general)
        return listOf("readPermission", "writePermission").all { guarded(android(it).ifEmpty { general }) }
    }

    val doors = listOf("activity", "activity-alias", "service", "receiver", "provider").flatMap(root::all)
        .filter { it.android("exported") == "true" && !it.hasCategory("LAUNCHER") && !it.isGuarded() }
        .map { (if (it.hasCategory("BROWSABLE")) "link: " else "open: ") + it.android("name") }

    val app = root.all("application").first()
    val switches = buildList {
        if (app.android("debuggable") == "true") add("debuggable")
        if (app.android("allowBackup") != "false") add("allowBackup")
        if (app.android("usesCleartextTraffic") == "true") add("usesCleartextTraffic")
    }
    return doors + switches.map { "switch: $it" }
}

fun main(args: Array<String>) = args.forEach { path -> println("$path\n" + audit(File(path)).joinToString("\n") { "  $it" }) }
