package ex16

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ManifestJudgeTest {
    @TempDir lateinit var folder: File

    private fun manifest(name: String) = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "ex16/manifests/$name") }.first(File::exists)
    private fun problems(body: String, app: String = """android:allowBackup="false"""", before: String = "") = File(folder, "m.xml").run {
        writeText("""<manifest xmlns:android="$ANDROID">$before<application $app>$body</application></manifest>""")
        audit(this).toSet()
    }

    @Test fun `finds all problems in the old manifest`() = assertEquals(
        setOf("open: .data.ReceiptProvider", "open: .sync.SyncService", "open: .pay.PaymentDoneReceiver", "link: .InviteActivity",
            "switch: debuggable", "switch: allowBackup", "switch: usesCleartextTraffic"),
        audit(manifest("splitsafe-before.xml")).toSet())

    @Test fun `is quiet about the repaired manifest`() = assertEquals(setOf("link: .InviteActivity"), audit(manifest("splitsafe-after.xml")).toSet())

    @Test fun `a provider that guards only reading is still open for writing`() = assertEquals(setOf("open: .P"), problems(
        """<provider android:name=".P" android:exported="true" android:readPermission="S" />""", before = """<permission android:name="S" android:protectionLevel="signature" />"""))

    @Test fun `a provider with one general signature permission is guarded`() = assertEquals(emptySet<String>(), problems(
        """<provider android:name=".P" android:exported="true" android:permission="S" />""", before = """<permission android:name="S" android:protectionLevel="signature" />"""))

    @Test fun `a signature permission with a flag is a guard`() = assertEquals(emptySet<String>(), problems(
        """<service android:name=".S" android:exported="true" android:permission="S" />""", before = """<permission android:name="S" android:protectionLevel="signature|knownSigner" />"""))

    @Test fun `an unknown permission is no guard`() = assertEquals(setOf("open: .S"), problems("""<service android:name=".S" android:exported="true" android:permission="com.partner.USE" />"""))

    @Test fun `aliases are doors too`() = assertEquals(setOf("open: .Old"), problems("""<activity-alias android:name=".Old" android:targetActivity=".New" android:exported="true" />"""))

    @Test fun `a manifest with a DOCTYPE is refused`() {
        val file = File(folder, "d.xml").apply { writeText("""<!DOCTYPE manifest [<!ENTITY a "b">]><manifest xmlns:android="$ANDROID"><application android:allowBackup="false">&a;</application></manifest>""") }
        assertThrows(Exception::class.java) { audit(file) }
    }
}
