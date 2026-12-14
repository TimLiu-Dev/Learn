package libsys.adapters

import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.Files
import java.nio.file.Path
import libsys.application.Event
import libsys.application.EventSource

/** Driven adapter: events from a UTF-8 file. Blank lines and # comments are skipped but still counted. */
class FileEventSource private constructor(private val path: Path) : EventSource {

    override fun forEach(handler: (Event) -> Unit) {
        var lineNumber = 0
        try {
            Files.newBufferedReader(path).use { reader ->
                reader.lineSequence().forEach { line ->
                    lineNumber++
                    // Java's trim() strips chars <= ' '; Kotlin's trim() strips Unicode whitespace. Match Java.
                    val trimmed = line.trim { it <= ' ' }
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                        // LegacyCsv is still Java: Kotlin sees its result as (Mutable)List<String!>!
                        handler(Event(lineNumber, line, LegacyCsv.fields(line)))
                    }
                }
            }
        } catch (e: IOException) {
            throw UncheckedIOException("read failed at line $lineNumber: ${e.message}", e)
        }
    }

    companion object {
        /** Fails early, before any output, if the file can't be read (as the legacy did). */
        fun open(path: Path): FileEventSource {
            if (!Files.isRegularFile(path) || !Files.isReadable(path)) throw IOException("cannot read $path")
            return FileEventSource(path)
        }
    }
}
