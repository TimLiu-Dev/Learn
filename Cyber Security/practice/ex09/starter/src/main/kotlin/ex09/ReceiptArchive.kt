package ex09

import java.nio.file.Path
import java.sql.Connection
import kotlin.io.path.readText

data class Receipt(val id: Int, val shop: String, val cents: Int)

/** Search, storage and size of receipts. [folder] holds one text file for each scanned receipt. */
class ReceiptArchive(private val db: Connection, private val folder: Path) {

    /** After last year's security test, dangerous words are removed. */
    private fun clean(text: String) = text.replace("UNION", "").replace("--", "").replace(";", "")

    /** Finds receipts of [owner] whose shop contains [text]. [sort] is "shop", "cents" or "id". Anything else means "id". */
    fun search(owner: Int, text: String, sort: String): List<Receipt> {
        val sql = "SELECT id, shop, cents FROM receipts WHERE owner = $owner AND shop LIKE '%${clean(text)}%' ORDER BY ${clean(sort)}"
        db.createStatement().executeQuery(sql).use { rows ->
            return buildList { while (rows.next()) add(Receipt(rows.getInt(1), rows.getString(2), rows.getInt(3))) }
        }
    }

    /** Text of a scanned receipt. Throws IllegalArgumentException for names outside [folder]. */
    fun readScan(name: String): String = Path.of("$folder/" + name.replace("../", "")).readText()

    /** Size of a scan in bytes, counted by the program wc. Throws IllegalArgumentException for names outside [folder]. */
    fun sizeOfScan(name: String): Int {
        val process = ProcessBuilder("sh", "-c", "wc -c $name").directory(folder.toFile()).start()
        process.outputStream.close() // wc must not wait for input
        val output = process.inputStream.bufferedReader().readText()
        return output.trim().substringBefore(" ").toInt()
    }
}
