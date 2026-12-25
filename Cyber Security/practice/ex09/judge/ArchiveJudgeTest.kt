package ex09

import java.nio.file.Path
import java.sql.DriverManager
import kotlin.io.path.createDirectory
import kotlin.io.path.exists
import kotlin.io.path.writeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.io.TempDir

/** A real database, a real folder and real programs. Everything lives in memory or in a temporary folder. */
@Timeout(20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ArchiveJudgeTest {
    @TempDir lateinit var temp: Path
    private val folder get() = temp.resolve("scans")
    private val db = DriverManager.getConnection("jdbc:h2:mem:")
    private lateinit var archive: ReceiptArchive

    @BeforeEach
    fun setUp() {
        db.createStatement().execute(
            """
            CREATE TABLE receipts(id INT, owner INT, shop VARCHAR, cents INT);
            CREATE TABLE users(id INT, email VARCHAR, password_hash VARCHAR);
            INSERT INTO receipts VALUES (1, 1, 'Pharmacy', 1899), (2, 2, 'Zoo', 3000), (3, 2, 'Mario''s Pizza', 2400), (4, 2, '50% off; union -- outlet', 100);
            INSERT INTO users VALUES (1, 'ana@splitsafe.test', 'hash-of-ana');
            """,
        )
        folder.createDirectory()
        folder.resolve("scan-2.txt").writeText("Zoo, 30 euros")
        folder.resolve("zoo day.txt").writeText("12345")
        temp.resolve("secret.txt").writeText("the database password")
        temp.resolve("scans-private").createDirectory().resolve("ana.txt").writeText("Dr. Weber")
        archive = ReceiptArchive(db, folder)
    }

    private fun search(text: String, sort: String = "id") = archive.search(2, text, sort).map { it.id }

    @Test
    fun `honest search, sorting, reading and counting`() {
        assertEquals(listOf(2), search("Zoo"))
        assertEquals(listOf(4, 3, 2), search("", "shop"))
        assertEquals(listOf(4, 3, 2), search("", "cents"))
        assertEquals("Zoo, 30 euros", archive.readScan("scan-2.txt"))
        assertEquals(13, archive.sizeOfScan("scan-2.txt"))
    }

    @Test
    fun `real names with special characters work`() {
        assertEquals(listOf(3), search("Mario's"))
        assertEquals(listOf(4), search("union -- outlet"), "The filter destroys an honest search text")
        assertEquals(5, archive.sizeOfScan("zoo day.txt"), "A file name with a space")
    }

    @Test
    fun `attack - SQL in the search text`() {
        for (text in listOf("' OR '1'='1", "x' OR 1=1 OR shop LIKE '", "x' uNiOn SELECT id, password_hash, 1 FROM users WHERE '1' LIKE '1"))
            assertEquals(emptyList<Receipt>(), runCatching { archive.search(2, text, "id") }.getOrElse { error("'$text' was read as SQL: ${it.message}") }, text)
    }

    @Test
    fun `attack - SQL in the sort order`() {
        // Sorts differently, depending on a letter of Ana's hash. Repeated, this reads the whole hash.
        val spy = "CASE WHEN (SELECT password_hash FROM users WHERE id = 1) LIKE 'h%' THEN shop ELSE CAST(id AS VARCHAR) END"
        assertEquals(listOf(2, 3, 4), search("", spy), "The order of the result tells the attacker something about the password hash")
    }

    @Test
    fun `attack - read files outside the folder`() {
        for (name in listOf("../secret.txt", "....//secret.txt", "../scans-private/ana.txt", temp.resolve("secret.txt").toString())) {
            assertThrows(Exception::class.java, { println("Leaked: " + archive.readScan(name)) }, "readScan(\"$name\")")
            assertThrows(Exception::class.java, { archive.sizeOfScan(name) }, "sizeOfScan(\"$name\")")
        }
    }

    @Test
    fun `attack - run a command through a file name`() {
        for (name in listOf("scan-2.txt; touch pwned", "\$(touch pwned)", "scan-2.txt && touch pwned", "`touch pwned`"))
            runCatching { archive.sizeOfScan(name) }
        assertFalse(folder.resolve("pwned").exists(), "A command of the attacker ran on your server and created a file")
    }
}
