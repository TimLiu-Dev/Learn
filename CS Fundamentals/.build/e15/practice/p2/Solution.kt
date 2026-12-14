// Two ciphertexts made with the same key and nonce: c1 = p1 xor ks, c2 = p2 xor ks.
// You know p1. Return p2 (as long as the shorter of c2 and p1).
fun recover(c1: ByteArray, c2: ByteArray, p1: ByteArray): ByteArray =
    ByteArray(minOf(c2.size, p1.size)) { i -> (c1[i].toInt() xor c2[i].toInt() xor p1[i].toInt()).toByte() }

// True if any 16-byte block occurs more than once.
fun looksLikeEcb(ct: ByteArray): Boolean {
    val seen = HashSet<List<Byte>>()                 // a List has value equality; a ByteArray doesn't
    for (start in 0..ct.size - 16 step 16) {
        if (!seen.add(ct.copyOfRange(start, start + 16).toList())) return true
    }
    return false
}
