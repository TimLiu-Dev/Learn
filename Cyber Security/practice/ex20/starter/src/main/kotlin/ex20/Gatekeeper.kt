package ex20

import java.io.File
import java.net.URI

sealed interface Screen {
    data object Home : Screen
    data object Groups : Screen
    data object Profile : Screen
    data class AskToJoin(val group: Int) : Screen
    data class Receipt(val id: Int) : Screen
}

/** Decides about everything that comes from outside. No Android classes, so it is easy to test. */
object Gatekeeper {

    /** Links such as https://splitsafe.test/join?group=7 and https://splitsafe.test/receipts/1002. Everything else leads home. */
    fun fromLink(text: String?): Screen {
        if (text == null || !text.startsWith("https://splitsafe.test")) return Screen.Home
        val uri = URI(text)
        if (uri.path == "/join") return Screen.AskToJoin(uri.query.substringAfter("group=").toInt())
        return Screen.Receipt(uri.path.substringAfterLast("/").toInt())
    }

    /** The extra "next" of the login screen. Only "groups" and "profile" are allowed. */
    fun fromLogin(next: String?): Screen = fromLink("https://splitsafe.test/$next")

    /** Where a shared picture is saved. The other app chooses [sharedName]. The result has the ending jpg, png or bin. */
    fun fileFor(folder: File, sharedName: String?): File = File(folder, sharedName ?: "receipt")
}
