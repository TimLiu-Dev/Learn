fun recover(c1: ByteArray, c2: ByteArray, p1: ByteArray): ByteArray =
    ByteArray(minOf(c2.size, p1.size)) { i -> (c1[i].toInt() xor c2[i].toInt() xor p1[i].toInt()).toByte() }

// The mistake: a set of ByteArray compares references, so two equal blocks never collide
fun looksLikeEcb(ct: ByteArray): Boolean {
    val seen = HashSet<ByteArray>()
    for (start in 0..ct.size - 16 step 16) {
        if (!seen.add(ct.copyOfRange(start, start + 16))) return true
    }
    return false
}
