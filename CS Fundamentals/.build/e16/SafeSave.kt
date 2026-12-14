import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardOpenOption.*

// Replace a file so that after a crash you see the old contents or the new, never half of each.
fun saveAtomically(target: Path, text: String) {
    val tmp = target.resolveSibling("${target.fileName}.tmp")
    FileChannel.open(tmp, CREATE, TRUNCATE_EXISTING, WRITE).use {
        it.write(ByteBuffer.wrap(text.toByteArray()))
        it.force(true)                                    // 1. the new bytes reach the device
    }
    Files.move(tmp, target, ATOMIC_MOVE)                  // 2. one rename: old name or new, nothing between
    FileChannel.open(target.parent, READ).use { it.force(true) }   // 3. fsync the directory: the rename itself
}

fun main() {
    val dir = Files.createTempDirectory("safesave")
    val target = dir.resolve("settings.json")
    saveAtomically(target, """{"theme":"dark"}""")       // warm-up, and the file now exists
    val n = 50
    val start = System.nanoTime()
    repeat(n) { saveAtomically(target, """{"theme":"dark","n":$it}""") }
    val ms = (System.nanoTime() - start) / 1e6 / n
    println("final contents: ${Files.readString(target)}")
    println("leftover files: ${Files.list(dir).use { s -> s.map { it.fileName.toString() }.toList() }}")
    println("about %.1f ms per safe save".format(ms))
    Files.delete(target); Files.delete(dir)
}
