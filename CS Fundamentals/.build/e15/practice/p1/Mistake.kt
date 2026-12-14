// A certificate, reduced to what a validator checks. A real validator also verifies each
// signature with the issuer's public key; here "issued by" is just issuer == next.subject.
data class Cert(
    val subject: String,
    val issuer: String,
    val names: List<String>,   // the Subject Alternative Names (DNS names)
    val notAfter: Int,         // last valid day
    val isCa: Boolean,         // basicConstraints cA=true
)

// The mistake: treating * like a regex .*, so it also covers dots (several labels, or none)
fun nameMatches(pattern: String, host: String): Boolean =
    Regex(Regex.escape(pattern.lowercase()).replace("*", "\\E.*\\Q")).matches(host.lowercase())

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
