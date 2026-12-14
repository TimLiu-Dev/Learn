package clinic

import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * The patient's parser, kept as a test oracle: the hand-written LineParser must accept
 * exactly the same lines and produce exactly the same fields.
 */
object ReferenceParser {
    private val pattern = Regex(
        """^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z) (\S+) (\S+) ([A-Z]+) (/\S*) (\d{3}) (\d{1,7}) (\S+)$"""
    )
    private val idSegment = Regex("/[0-9]+(?=/|$)")

    /** The fields LineParser also has, as one comparable string; null when the line is malformed. */
    fun parse(line: String): String? {
        val g = pattern.matchEntire(line)?.groupValues ?: return null
        val time = try {
            Instant.parse(g[1])
        } catch (e: DateTimeParseException) {
            return null
        }
        val bytes = try {
            g[8].toLong()
        } catch (e: NumberFormatException) {
            0L
        }
        return listOf(time.toEpochMilli(), g[1], g[3], g[4], g[5], g[6].toInt(), g[7].toInt(), bytes).joinToString("|")
    }

    fun endpointOf(method: String, path: String): String =
        "%s %s".format(method, path.substringBefore('?').replace(idSegment, "/{id}"))
}

fun LogLine.fields(): String =
    listOf(epochMs, timestamp, user, method, path, status, latencyMs, bytes).joinToString("|")
