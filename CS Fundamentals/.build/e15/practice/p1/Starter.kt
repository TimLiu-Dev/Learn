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
fun nameMatches(pattern: String, host: String): Boolean =
    TODO("exact match ignoring case, or *.rest where * stands for exactly one label")

// chain[0] is the server's own (leaf) certificate; each later one should have issued the one before it.
// anchors: the subjects of the root CAs this client trusts.
fun validate(chain: List<Cert>, anchors: Set<String>, today: Int, host: String): String {
    return "OK" // the "trust everything" bug: replace with the real checks
}
