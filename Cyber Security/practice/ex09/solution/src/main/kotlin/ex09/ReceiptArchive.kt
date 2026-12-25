package ex09

import java.nio.file.Path
import java.sql.Connection
import kotlin.io.path.readText

data class Receipt(val id: Int, val shop: String, val cents: Int)

/** Search, storage and size of receipts. [folder] holds one text file for each scanned receipt. */
class ReceiptArchive(private val db: Connection, folder: Path) {
    private val folder = folder.toRealPath()

    /** Finds receipts of [owner] whose shop contains [text]. [sort] is "shop", "cents" or "id". Anything else means "id". */
    fun search(owner: Int, text: String, sort: String): List<Receipt> {
        val column = if (sort in setOf("shop", "cents", "id")) sort else "id"
        val sql = "SELECT id, shop, cents FROM receipts WHERE owner = ? AND shop LIKE ? ORDER BY $column"
        db.prepareStatement(sql).use { statement ->
            statement.setInt(1, owner)
            statement.setString(2, "%$text%")
            val rows = statement.executeQuery()
            return buildList { while (rows.next()) add(Receipt(rows.getInt(1), rows.getString(2), rows.getInt(3))) }
        }
    }

    /** Text of a scanned receipt. Throws IllegalArgumentException for names outside [folder]. */
    fun readScan(name: String): String = scan(name).readText()

    /** Size of a scan in bytes, counted by the program wc. Throws IllegalArgumentException for names outside [folder]. */
    fun sizeOfScan(name: String): Int {
        // No shell. The path starts with /, so wc cannot read it as an option. (scan(name).fileSize() needs no program at all.)
        val process = ProcessBuilder("wc", "-c", scan(name).toString()).start()
        return process.inputStream.bufferedReader().readText().trim().substringBefore(" ").toInt()
    }

    private fun scan(name: String): Path {
        val path = folder.resolve(name).normalize()
        require(path.startsWith(folder) && path != folder) { "Not a scan" }
        return path
    }
}
