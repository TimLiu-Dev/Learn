package ondevice

import java.nio.file.Path

/** Lesson L14. The SHA-256 of a file as lowercase hex. Read in chunks: the file may be 3 GB. */
fun sha256(file: Path): String = TODO("Lesson L14")

/**
 * Lesson L14. Keeps model files so that the app always has a complete one to open.
 *
 * Do not rename "active" to "backup" and then "new" to "active": if the app dies between the
 * two steps, no active model is left. Use version files plus a small pointer file instead:
 *
 *   model-1.litertlm   model-2.litertlm   current.txt  (line 1: active file, line 2: previous)
 *
 * Write the pointer to a temp file, then move it with ATOMIC_MOVE. That one step is the switch.
 *
 * A bad model can crash the whole process in native code. No catch block runs then. So write the
 * file name to trying.txt before the health check, and delete trying.txt after it.
 */
class ModelStore(private val dir: Path) {

    /** The active model file, or null before the first install. */
    fun active(): Path? = TODO("Lesson L14")

    /**
     * 1. Wrong checksum: delete [download], change nothing, return false.
     * 2. This version is already active: delete [download], return true.
     * 3. Move the file to its own name and run [healthCheck] on it, protected by trying.txt.
     * 4. Healthy: switch the pointer. Not healthy, or an exception: delete the new file.
     *    An exception goes to the caller.
     */
    suspend fun install(
        download: Path,
        version: String,
        expectedSha256: String,
        healthCheck: suspend (Path) -> Boolean,
    ): Boolean = TODO("Lesson L14")

    /**
     * Call it once at app start. If trying.txt exists, the last health check killed the app: delete
     * that model and trying.txt, and return the file name, so you do not download it again.
     * Otherwise return null. Never delete the active file.
     */
    fun recover(): String? = TODO("Lesson L14")

    /** Makes the previous version active again. False when there is none. */
    fun rollback(): Boolean = TODO("Lesson L14")
}
