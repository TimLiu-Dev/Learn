package ex16

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

const val ANDROID = "http://schemas.android.com/apk/res/android"

fun Element.android(name: String): String = getAttributeNS(ANDROID, name)
fun Element.all(tag: String): List<Element> = getElementsByTagName(tag).let { list -> List(list.length) { list.item(it) as Element } }

/**
 * Returns one line per problem, in this form:
 *   "open: .sync.SyncService"        a foreign app can use this component without a guard
 *   "link: .InviteActivity"          a website can open this activity. Not a bug, but read its code
 *   "switch: debuggable"             debuggable is true
 *   "switch: allowBackup"            allowBackup is true, or not written (the default is true)
 *   "switch: usesCleartextTraffic"   usesCleartextTraffic is true
 * An activity with BROWSABLE is reported as "link", not as "open". The launcher is no problem.
 */
fun audit(manifest: File): List<String> {
    val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
    // TODO: manifests may come from strangers. What did Lesson 11 say about XML?
    val root = factory.newDocumentBuilder().parse(manifest).documentElement

    return listOf("activity", "service", "receiver", "provider").flatMap(root::all)
        .filter { it.android("exported") == "true" }
        .map { "open: ${it.android("name")}" }
}

fun main(args: Array<String>) = args.forEach { path -> println("$path\n" + audit(File(path)).joinToString("\n") { "  $it" }) }
