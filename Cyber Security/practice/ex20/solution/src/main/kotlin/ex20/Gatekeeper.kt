package ex20

import java.io.File
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID

sealed interface Screen {
    data object Home : Screen
    data object Groups : Screen
    data object Profile : Screen
    data class AskToJoin(val group: Int) : Screen
    data class Receipt(val id: Int) : Screen
}

object Gatekeeper {
    private val number = Regex("[0-9]{1,9}")
    private val receipt = Regex("/receipts/([0-9]{1,9})")

    fun fromLink(text: String?): Screen {
        val uri = try { URI(text ?: return Screen.Home) } catch (e: URISyntaxException) { return Screen.Home }
        // authority is host plus user name and port. One exact comparison covers all three.
        if (uri.scheme != "https" || uri.rawAuthority != "splitsafe.test") return Screen.Home

        if (uri.path == "/join") {
            val groups = uri.query.orEmpty().split("&").filter { it.startsWith("group=") }.map { it.removePrefix("group=") }
            // Two different values in one link are a trick. Do not guess which one is meant.
            return groups.singleOrNull()?.takeIf(number::matches)?.let { Screen.AskToJoin(it.toInt()) } ?: Screen.Home
        }
        return receipt.matchEntire(uri.path.orEmpty())?.let { Screen.Receipt(it.groupValues[1].toInt()) } ?: Screen.Home
    }

    fun fromLogin(next: String?): Screen = when (next) {
        "groups" -> Screen.Groups
        "profile" -> Screen.Profile
        else -> Screen.Home
    }

    fun fileFor(folder: File, sharedName: String?): File {
        val ending = sharedName.orEmpty().substringAfterLast(".", "").lowercase().takeIf { it in setOf("jpg", "png") } ?: "bin"
        return File(folder, "${UUID.randomUUID()}.$ending")
    }
}
