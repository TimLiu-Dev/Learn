// Two ciphertexts made with the same key and nonce: c1 = p1 xor ks, c2 = p2 xor ks.
// You know p1. Return p2 (as long as the shorter of c2 and p1).
fun recover(c1: ByteArray, c2: ByteArray, p1: ByteArray): ByteArray =
    TODO("XOR the three together, byte by byte")

// True if any 16-byte block occurs more than once.
fun looksLikeEcb(ct: ByteArray): Boolean =
    TODO("compare 16-byte blocks; remember arrays don't have value equality")
