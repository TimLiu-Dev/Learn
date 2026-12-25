package ondevice

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.readLines
import kotlin.io.path.readText
import kotlin.io.path.writeText

fun sha256(file: Path): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(1 shl 16)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

class ModelStore(private val dir: Path) {
    private val pointer = dir.resolve("current.txt") // line 1: active file, line 2: previous file
    private val trying = dir.resolve("trying.txt")   // exists only during a health check

    fun active(): Path? = names().getOrNull(0)?.let(dir::resolve)

    suspend fun install(
        download: Path,
        version: String,
        expectedSha256: String,
        healthCheck: suspend (Path) -> Boolean,
    ): Boolean {
        if (!sha256(download).equals(expectedSha256, ignoreCase = true)) {
            download.deleteIfExists()
            return false
        }
        val old = names().firstOrNull()
        val name = "model-$version.litertlm"
        if (name == old) { // already active: never touch a file that is in use
            download.deleteIfExists()
            return true
        }
        val file = dir.resolve(name)
        Files.move(download, file, ATOMIC_MOVE, REPLACE_EXISTING)
        trying.writeText(name) // a native crash skips everything below, but this file stays
        var healthy = false
        try {
            healthy = healthCheck(file)
        } finally {
            if (healthy) writePointer(listOfNotNull(name, old)) else file.deleteIfExists()
            trying.deleteIfExists()
        }
        return healthy
    }

    fun recover(): String? {
        if (!trying.exists()) return null
        val name = trying.readText()
        val crashed = name != names().firstOrNull() // the switch did not happen
        if (crashed) dir.resolve(name).deleteIfExists()
        trying.deleteIfExists()
        return name.takeIf { crashed }
    }

    fun rollback(): Boolean {
        val previous = names().getOrNull(1) ?: return false
        if (!dir.resolve(previous).exists()) return false
        writePointer(listOf(previous))
        return true
    }

    private fun names(): List<String> = if (pointer.exists()) pointer.readLines() else emptyList()

    private fun writePointer(names: List<String>) {
        val temp = dir.resolve("current.tmp")
        temp.writeText(names.joinToString("\n"))
        Files.move(temp, pointer, ATOMIC_MOVE, REPLACE_EXISTING)
    }
}
