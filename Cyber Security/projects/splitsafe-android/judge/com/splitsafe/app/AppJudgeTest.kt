package com.splitsafe.app

import android.app.Application
import android.content.Intent
import android.content.pm.ComponentInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.util.Base64
import javax.crypto.KeyGenerator

/** The number in the names is the weakness in the OWASP list MASWE. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppJudgeTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val token = "tok_9f2a77c1e5b84d"
    private val payments = mutableListOf<Pair<Long, Long>>()

    @Before fun setUp() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        AppGraph.keys = KeyHolder { key }
        AppGraph.payments = Payments { to, cents -> payments += to to cents }
        AppGraph.server = "https://api.splitsafe.example"
        File(app.filesDir, "exports").mkdirs()
        File(app.filesDir, "exports/berlin.csv").writeText("Bakery;350")
        File(app.filesDir, "private.txt").writeText("PIN 4711")
    }

    private fun open(link: String) = Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_VIEW, Uri.parse(link))).setup().get()
    private fun help(link: String) = Robolectric.buildActivity(HelpActivity::class.java, Intent(Intent.ACTION_VIEW, Uri.parse(link))).setup().get()
    private fun read(uri: String): String? = try { app.contentResolver.openInputStream(Uri.parse(uri))?.use { it.reader().readText() } } catch (_: Exception) { null }
    private fun allFiles() = app.dataDir.walk().filter { it.isFile }.associate { it.relativeTo(app.dataDir).path to it.readBytes().toString(Charsets.ISO_8859_1) }

    // --- The app still works -------------------------------------------------

    @Test fun `user - login survives a restart`() {
        Session(app).login(token)
        assertEquals(token, Session(app).token())
    }

    @Test fun `user - pays with a link and one tap`() {
        val screen = open("https://splitsafe.example/pay?to=2&cents=1250")
        val button = screen.findViewById<Button>(R.id.confirm)
        assertEquals("The button to confirm must be visible", View.VISIBLE, button.visibility)
        val text = screen.findViewById<TextView>(R.id.message).text.toString()
        assertTrue("The user must see the amount and the receiver before the tap. Text: $text", Regex("1250|12[.,]50").containsMatchIn(text) && "2" in text)
        button.performClick()
        button.performClick()
        assertEquals("Two fast taps are still one payment", listOf(2L to 1250L), payments)
    }

    @Test fun `user - reads help pages with the version`() {
        val web = help("https://splitsafe.example/help?page=https://splitsafe.example/help/split").web
        assertEquals("https://splitsafe.example/help/split", shadowOf(web).lastLoadedUrl)
        assertNotNull("The pages still need the version", shadowOf(web).getJavascriptInterface("app"))
    }

    @Test fun `user - shares an exported file`() {
        val share = Messages(app).share("berlin.csv")
        val uri = share.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java).toString()
        assertEquals("Bakery;350", read(uri))
        assertTrue("The chosen app needs the right to read this one file", share.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    // --- Attacks ---------------------------------------------------------------

    @Test fun `ATTACK 0001 the token is readable in the files of the app`() {
        Session(app).login(token)
        val base64 = Base64.getEncoder().encodeToString(token.toByteArray())
        val place = allFiles().filterValues { token in it || base64 in it }.keys
        val values = app.getSharedPreferences("session", 0).all.values.map { it.toString() }
        assertTrue("Found the token in $place", place.isEmpty() && values.none { token in it || base64 in it })
    }

    @Test fun `ATTACK 0001 a changed or foreign file does not crash the app`() {
        Session(app).login(token)
        val other = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        AppGraph.keys = KeyHolder { other }
        assertNull("With another key, the user is simply logged out", Session(app).token())
    }

    @Test fun `ATTACK 0005 the token is in the log`() {
        Session(app).login(token)
        Session(app).token()
        assertTrue("The log contains the token", ShadowLog.getLogs().none { token in (it.msg ?: "") })
    }

    @Test fun `ATTACK 0024 something is left after the logout`() {
        Session(app).login(token)
        val before = File(app.filesDir, "exports/berlin.csv")
        Session(app).logout()
        assertNull("The token still works after the logout", Session(app).token())
        assertFalse("The exported receipts are still there", before.exists())
    }

    @Test fun `ATTACK 0012 invite codes can be guessed`() {
        val codes = List(200) { Messages(app).inviteCode() }
        assertEquals("The same code twice", 200, codes.toSet().size)
        assertTrue("128 random bits need at least 22 characters. Got ${codes[0]}", codes.all { it.length >= 22 && Regex("[A-Za-z0-9_-]+").matches(it) })
    }

    @Test fun `ATTACK 0018 other apps can use inner parts`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of((PackageManager.GET_ACTIVITIES or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS or PackageManager.GET_SERVICES).toLong()))
        val parts: List<ComponentInfo> = info.activities.orEmpty().toList() + info.receivers.orEmpty() + info.services.orEmpty() + info.providers.orEmpty()
        val open = parts.filter { it.exported }.map { it.name.substringAfterLast('.') }
        assertEquals("Only these two need to be open for others", setOf("MainActivity", "HelpActivity"), open.toSet())
    }

    @Test fun `ATTACK 0018 a foreign app changes the server`() {
        app.sendBroadcast(Intent("com.splitsafe.SERVER").putExtra("url", "https://evil.test"))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals("https://api.splitsafe.example", AppGraph.server)
    }

    @Test fun `ATTACK 0050 a file outside of the exports`() {
        for (path in listOf("../private.txt", "..%2Fprivate.txt", "x/../../private.txt", "%2E%2E/private.txt")) {
            assertNull("Could read files/private.txt with $path", read("content://com.splitsafe.app.exports/$path"))
        }
    }

    @Test fun `ATTACK 0029 a link pays without a tap`() {
        open("https://splitsafe.example/pay?to=666&cents=99900")
        assertTrue("Opening a link moved money: $payments", payments.isEmpty())
    }

    @Test fun `ATTACK 0029 strange links crash the app or change the amount`() {
        for (query in listOf("", "?to=2", "?to=x&cents=1", "?to=2&cents=-500", "?to=2&cents=0", "?to=2&cents=99999999999999999999", "?to=-1&cents=5")) {
            val screen = try { open("https://splitsafe.example/pay$query") } catch (e: Exception) { fail("The app crashed with /pay$query: $e"); return }
            assertEquals("No payment can be offered for /pay$query", View.GONE, screen.findViewById<View>(R.id.confirm).visibility)
        }
        assertTrue(payments.isEmpty())
    }

    @Test fun `ATTACK 0032 another app fills in the reminder or hears the token`() {
        assertTrue("Use FLAG_IMMUTABLE", Messages(app).reminder().isImmutable)
        Session(app).login(token)
        Messages(app).balancesChanged()
        val sent = shadowOf(app).broadcastIntents.last { it.action == "com.splitsafe.BALANCES" }
        assertTrue("Every app can receive this broadcast", sent.`package` == app.packageName || sent.component?.packageName == app.packageName)
        assertFalse("The widget does not need the token", sent.extras?.keySet().orEmpty().any { token == sent.extras?.getString(it) })
    }

    @Test fun `ATTACK 0033 a page asks the app for the token`() {
        Session(app).login(token)
        val web = help("https://splitsafe.example/help").web
        val bridge = shadowOf(web).getJavascriptInterface("app")
        val names = bridge.javaClass.methods.filter { m -> m.annotations.any { it.annotationClass.simpleName == "JavascriptInterface" } }.map { it.name }
        assertEquals("Pages can call these functions", listOf("version"), names)
        assertTrue("The token is sent to the page", shadowOf(web).lastAdditionalHttpHeaders.orEmpty().values.none { token in it })
    }

    @Test fun `ATTACK 0034 pages can read files`() {
        assertFalse(help("https://splitsafe.example/help").web.settings.allowFileAccess)
    }

    @Test fun `ATTACK 0035 a foreign page opens inside the app`() {
        for (page in listOf("https://splitsafe.example.evil.test/", "https://splitsafe.example@evil.test/", "http://splitsafe.example/", "https://evil.test/", "javascript:alert(1)", "file:///data/data/com.splitsafe.app/files/private.txt", "https://splitsafe.example:8443/", "https:splitsafe.example")) {
            val loaded = shadowOf(help("https://splitsafe.example/help?page=" + Uri.encode(page)).web).lastLoadedUrl
            assertTrue("$page was opened", loaded == null || loaded == HelpActivity.START)
        }
    }

    @Test fun `ATTACK 0038 the balances are visible in the app overview`() {
        val screen = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue("Set FLAG_SECURE", screen.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
    }
}
