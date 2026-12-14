data class TraceParent(val traceId: String, val parentId: String, val sampled: Boolean)

// Too trusting: anything with four dash-separated parts gets in.
fun parse(header: String?): TraceParent? {
    val parts = header?.split("-") ?: return null
    if (parts.size < 4) return null
    return TraceParent(parts[1], parts[2], parts[3] == "01")
}

fun child(parent: TraceParent, newSpanId: String): String =
    TODO("00-traceid-newspanid-flags")
