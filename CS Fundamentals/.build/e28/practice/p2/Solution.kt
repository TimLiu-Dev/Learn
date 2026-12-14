data class TraceParent(val traceId: String, val parentId: String, val sampled: Boolean)

private fun isLowerHex(s: String) = s.isNotEmpty() && s.all { it in '0'..'9' || it in 'a'..'f' }

fun parse(header: String?): TraceParent? {
    val h = header ?: return null
    if (h.length < 55 || h[2] != '-' || h[35] != '-' || h[52] != '-') return null
    val version = h.substring(0, 2)
    if (!isLowerHex(version) || version == "ff") return null
    if (version == "00" && h.length != 55) return null          // version 00 has exactly four fields
    if (h.length > 55 && h[55] != '-') return null              // a future version may add fields after a dash
    val traceId = h.substring(3, 35)
    val parentId = h.substring(36, 52)
    val flags = h.substring(53, 55)
    if (!isLowerHex(traceId) || !isLowerHex(parentId) || !isLowerHex(flags)) return null
    if (traceId.all { it == '0' } || parentId.all { it == '0' }) return null
    return TraceParent(traceId, parentId, flags.toInt(16) and 1 == 1)
}

fun child(parent: TraceParent, newSpanId: String): String =
    "00-${parent.traceId}-$newSpanId-${if (parent.sampled) "01" else "00"}"
