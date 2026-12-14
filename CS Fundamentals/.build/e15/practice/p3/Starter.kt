// A toy stand-in for AES Key Wrap, so this runs anywhere. XOR is NOT encryption.
fun wrap(kek: Int, dek: Int): Int = dek xor kek
fun unwrap(kek: Int, wrapped: Int): Int = wrapped xor kek

data class Record(val id: String, val kekVersion: Int, val wrappedDek: Int, val ciphertext: String)

// KEK versions to key material. The highest version is the one new data uses.
class KeyRing(val keks: MutableMap<Int, Int>) {
    val current: Int get() = keks.keys.max()
}

fun rotate(records: List<Record>, ring: KeyRing): List<Record> =
    TODO("unwrap with the record's KEK, wrap with the current one")

fun retire(ring: KeyRing, version: Int, records: List<Record>) {
    TODO("refuse while any record (or new data) still needs this KEK")
}
