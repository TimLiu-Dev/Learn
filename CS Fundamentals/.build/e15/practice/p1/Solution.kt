// A certificate, reduced to what a validator checks. A real validator also verifies each
// signature with the issuer's public key; here "issued by" is just issuer == next.subject.
data class Cert(
    val subject: String,
    val issuer: String,
    val names: List<String>,   // the Subject Alternative Names (DNS names)
    val notAfter: Int,         // last valid day
    val isCa: Boolean,         // basicConstraints cA=true
)

// Does one certificate name (maybe a wildcard) cover this host name?
fun nameMatches(pattern: String, host: String): Boolean {
    val p = pattern.lowercase().split(".")
    val h = host.lowercase().split(".")
    if (p.size != h.size) return false                       // * stands for exactly one label
    if (p.drop(1).any { "*" in it }) return false            // a wildcard anywhere else is invalid
    return (p[0] == "*" || p[0] == h[0]) && p.drop(1) == h.drop(1)
}

// chain[0] is the server's own (leaf) certificate; each later one should have issued the one before it.
// anchors: the subjects of the root CAs this client trusts.
fun validate(chain: List<Cert>, anchors: Set<String>, today: Int, host: String): String {
    for ((i, cert) in chain.withIndex()) {
        if (today > cert.notAfter) return "EXPIRED"
        if (i > 0) {
            if (chain[i - 1].issuer != cert.subject) return "BROKEN_CHAIN"
            if (!cert.isCa) return "NOT_A_CA"
        }
    }
    if (chain.last().issuer !in anchors) return "UNTRUSTED"
    if (chain[0].names.none { nameMatches(it, host) }) return "WRONG_HOST"
    return "OK"
}
