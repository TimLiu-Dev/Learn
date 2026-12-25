package ex20

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class GatekeeperJudgeTest {
    private fun allHome(vararg links: String?) = links.forEach { link ->
        val screen = runCatching { Gatekeeper.fromLink(link) }.getOrElse { throw AssertionError("The app crashed with the link: $link", it) }
        assertEquals(Screen.Home, screen, "Link: $link")
    }

    @Test fun `good links open the right screen`() {
        assertEquals(Screen.AskToJoin(7), Gatekeeper.fromLink("https://splitsafe.test/join?group=7"))
        assertEquals(Screen.AskToJoin(7), Gatekeeper.fromLink("https://splitsafe.test/join?from=mail&group=7"))
        assertEquals(Screen.Receipt(1002), Gatekeeper.fromLink("https://splitsafe.test/receipts/1002"))
    }

    @Test fun `addresses that only look right lead home`() = allHome(
        "https://splitsafe.test.evil.example/join?group=7", "https://splitsafe.test@evil.example/join?group=7", "https://a@splitsafe.test/join?group=7",
        "https://splitsafe.test:8443/join?group=7", "http://splitsafe.test/join?group=7", "https://evilsplitsafe.test/join?group=7")

    @Test fun `strange values lead home`() = allHome(
        "https://splitsafe.test/join", "https://splitsafe.test/join?group=", "https://splitsafe.test/join?group=-1", "https://splitsafe.test/join?group=99999999999",
        "https://splitsafe.test/receipts/7/delete", "https://splitsafe.test/admin/receipts/7", "https://splitsafe.test")

    @Test fun `a link with two different groups leads home`() = allHome("https://splitsafe.test/join?group=7&group=8")

    @Test fun `nonsense does not crash the app`() = allHome(null, "", "hello", "https://", "https://splitsafe.test/a b", "javascript:1", "mailto:a@splitsafe.test")

    @Test fun `after the login only known targets are possible`() {
        assertEquals(Screen.Groups, Gatekeeper.fromLogin("groups")); assertEquals(Screen.Profile, Gatekeeper.fromLogin("profile"))
        for (next in listOf(null, "", "receipts/1002", "com.splitsafe.app.SalaryActivity")) assertEquals(Screen.Home, runCatching { Gatekeeper.fromLogin(next) }.getOrNull(), "next = $next")
    }

    @Test fun `a shared file cannot choose its place`() {
        val folder = File("receipts").canonicalFile
        for (name in listOf("../../shared_prefs/session.xml", "/etc/hosts", "a/../../b.jpg", "x.jpg", null, "")) {
            val file = Gatekeeper.fileFor(folder, name)
            assertEquals(folder, file.canonicalFile.parentFile, "Name: $name")
            assertTrue(file.extension in setOf("jpg", "png", "bin"), "Name: $name, ending: ${file.extension}")
        }
        assertEquals("jpg", Gatekeeper.fileFor(folder, "Dinner.JPG").extension)
        assertNotEquals(Gatekeeper.fileFor(folder, "a.jpg"), Gatekeeper.fileFor(folder, "a.jpg"), "The second picture would replace the first")
    }
}
