// A toy stand-in for AES Key Wrap, so this runs anywhere. XOR is NOT encryption.
fun wrap(kek: Int, dek: Int): Int = dek xor kek
fun unwrap(kek: Int, wrapped: Int): Int = wrapped xor kek

data class Record(val id: String, val kekVersion: Int, val wrappedDek: Int, val ciphertext: String)

// KEK versions to key material. The highest version is the one new data uses.
class KeyRing(val keks: MutableMap<Int, Int>) {
    val current: Int get() = keks.keys.max()
}

fun rotate(records: List<Record>, ring: KeyRing): List<Record> {
    val newVersion = ring.current
    val newKek = ring.keks.getValue(newVersion)
    return records.map { r ->
        if (r.kekVersion == newVersion) r
        else {
            val oldKek = ring.keks[r.kekVersion] ?: throw IllegalStateException("no KEK v${r.kekVersion} for ${r.id}")
            r.copy(kekVersion = newVersion, wrappedDek = wrap(newKek, unwrap(oldKek, r.wrappedDek)))
        }
    }
}

fun retire(ring: KeyRing, version: Int, records: List<Record>) {
    check(version != ring.current) { "v$version is the current KEK" }
    val users = records.filter { it.kekVersion == version }
    check(users.isEmpty()) { "v$version still protects ${users.map { it.id }}" }
    ring.keks.remove(version)
}
