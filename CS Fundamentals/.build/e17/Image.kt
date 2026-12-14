// Build a two-layer OCI image by hand: tar layers, sha256 digests, config, manifest. Then unpack it.
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

class Entry(val path: String, val text: String? = null, val mode: Int = "644".toInt(8))   // text == null: a directory

// A minimal ustar archive: one 512-byte header per entry, data padded to 512, two zero blocks at the end.
fun tar(entries: List<Entry>): ByteArray {
    val out = ByteArrayOutputStream()
    for (e in entries) {
        val data = e.text?.toByteArray() ?: ByteArray(0)
        val h = ByteArray(512)
        fun put(at: Int, s: String) = s.toByteArray().copyInto(h, at)
        fun octal(at: Int, width: Int, v: Long) = put(at, v.toString(8).padStart(width - 1, '0'))  // NUL-terminated
        put(0, e.path + if (e.text == null) "/" else "")
        octal(100, 8, (if (e.text == null) "755".toInt(8) else e.mode).toLong())
        octal(108, 8, 0); octal(116, 8, 0)                     // uid, gid
        octal(124, 12, data.size.toLong())
        octal(136, 12, 0)                                       // mtime 0: same bytes every build
        h[156] = (if (e.text == null) '5' else '0').code.toByte()
        put(257, "ustar\u0000"); put(263, "00")
        put(148, "        ")                                    // checksum counts its own field as spaces
        val sum = h.sumOf { it.toInt() and 0xff }
        put(148, sum.toString(8).padStart(6, '0') + "\u0000 ")
        out.write(h); out.write(data)
        out.write(ByteArray((512 - data.size % 512) % 512))
    }
    out.write(ByteArray(1024))
    return out.toByteArray()
}

fun untar(bytes: ByteArray): List<Pair<String, ByteArray?>> {         // (path, data); data == null: a directory
    val entries = mutableListOf<Pair<String, ByteArray?>>()
    var at = 0
    while (at + 512 <= bytes.size && bytes[at] != 0.toByte()) {
        val name = String(bytes, at, 100).trimEnd('\u0000')
        val size = String(bytes, at + 124, 11).trim('\u0000', ' ').toLong(8).toInt()
        val isDir = bytes[at + 156] == '5'.code.toByte()
        entries += name.trimEnd('/') to if (isDir) null else bytes.copyOfRange(at + 512, at + 512 + size)
        at += 512 + (size + 511) / 512 * 512
    }
    return entries
}

fun sha256(b: ByteArray) = "sha256:" + MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

fun chainIds(diffIds: List<String>): List<String> =                   // OCI config spec: ChainID
    diffIds.drop(1).runningFold(diffIds[0]) { chain, diff -> sha256("$chain $diff".toByteArray()) }

fun desc(mediaType: String, blob: ByteArray) = """{"mediaType":"$mediaType","digest":"${sha256(blob)}","size":${blob.size}}"""

// Writes an OCI image layout and returns the manifest digest.
fun buildImage(dir: Path, layers: List<ByteArray>): String {
    val blobs = dir.resolve("blobs/sha256").also { Files.createDirectories(it) }
    fun store(b: ByteArray) = b.also { Files.write(blobs.resolve(sha256(it).removePrefix("sha256:")), it) }
    layers.forEach { store(it) }
    val diffIds = layers.joinToString(",") { "\"${sha256(it)}\"" }   // uncompressed, so DiffID == layer digest
    val config = store("""{"architecture":"arm64","os":"linux","rootfs":{"type":"layers","diff_ids":[$diffIds]}}""".toByteArray())
    val layerDescs = layers.joinToString(",") { desc("application/vnd.oci.image.layer.v1.tar", it) }
    val manifest = store(("""{"schemaVersion":2,"mediaType":"application/vnd.oci.image.manifest.v1+json",""" +
        """"config":${desc("application/vnd.oci.image.config.v1+json", config)},"layers":[$layerDescs]}""").toByteArray())
    Files.writeString(dir.resolve("index.json"),
        """{"schemaVersion":2,"manifests":[${desc("application/vnd.oci.image.manifest.v1+json", manifest)}]}""")
    Files.writeString(dir.resolve("oci-layout"), """{"imageLayoutVersion":"1.0.0"}""")
    return sha256(manifest)
}

// Reads index.json -> manifest -> layers, checks every digest, applies the layers in order.
fun unpack(dir: Path, root: Path) {
    fun blob(digest: String): ByteArray {
        val b = Files.readAllBytes(dir.resolve("blobs/sha256/" + digest.removePrefix("sha256:")))
        check(sha256(b) == digest) { "digest mismatch for ${digest.take(19)}…" }
        return b
    }
    val digests = Regex("\"digest\":\"(sha256:[0-9a-f]{64})\"")
    val manifestDigest = digests.find(Files.readString(dir.resolve("index.json")))!!.groupValues[1]
    val manifest = String(blob(manifestDigest))
    val layerDigests = digests.findAll(manifest.substringAfter("\"layers\"")).map { it.groupValues[1] }
    for (d in layerDigests) for ((path, data) in untar(blob(d))) {
        val target = root.resolve(path)
        val name = target.fileName.toString()
        when {
            name.startsWith(".wh.") -> target.resolveSibling(name.removePrefix(".wh.")).toFile().deleteRecursively()
            data == null -> Files.createDirectories(target)
            else -> { Files.createDirectories(target.parent); Files.write(target, data) }
        }
    }
}

fun main(args: Array<String>) {
    val dir = if (args.isNotEmpty()) Path.of(args[0]) else Files.createTempDirectory("img")
    val base = tar(listOf(Entry("bin"), Entry("bin/hello", "#!/bin/sh\necho hello\n", "755".toInt(8)),
        Entry("etc"), Entry("etc/motd", "v1\n"), Entry("etc/old.conf", "legacy=true\n")))
    val app = tar(listOf(Entry("app"), Entry("app/app.txt", "my app\n"), Entry("etc"),
        Entry("etc/motd", "v2\n"), Entry("etc/.wh.old.conf", "")))
    val image = dir.resolve("image")
    println("manifest ${buildImage(image, listOf(base, app)).take(19)}…")
    for ((i, l) in listOf(base, app).withIndex()) println("layer ${i + 1}  ${sha256(l).take(19)}…  ${l.size} bytes")

    val root = dir.resolve("rootfs")
    unpack(image, root)
    Files.walk(root).use { s -> s.filter { Files.isRegularFile(it) }.sorted().forEach {
        println("  /${root.relativize(it)}  ${Files.readString(it).trim().lines().last()}") } }

    val short = { ids: List<String> -> ids.joinToString("  ") { it.substring(7, 19) } }
    println("chain IDs           " + short(chainIds(listOf(sha256(base), sha256(app)))))
    val app2 = tar(listOf(Entry("app"), Entry("app/app.txt", "my app, edited\n")))
    println("edit the app layer  " + short(chainIds(listOf(sha256(base), sha256(app2)))))
    val base2 = tar(listOf(Entry("bin"), Entry("bin/hello", "#!/bin/sh\necho hi\n", "755".toInt(8))))
    println("edit the base layer " + short(chainIds(listOf(sha256(base2), sha256(app)))))

    val victim = image.resolve("blobs/sha256/" + sha256(app).removePrefix("sha256:"))
    Files.write(victim, Files.readAllBytes(victim).also { it[600] = 'X'.code.toByte() })   // tamper with one byte
    try { unpack(image, dir.resolve("rootfs2")) } catch (e: IllegalStateException) { println("tampered: ${e.message}") }
}
