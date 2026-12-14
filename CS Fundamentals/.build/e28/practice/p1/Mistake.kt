enum class Status { UNSET, ERROR, OK }

class Span(private val attributeLimit: Int = 128) {
    val attributes = linkedMapOf<String, Any>()
    var dropped = 0
        private set
    var status = Status.UNSET
        private set
    var description: String? = null
        private set
    private var ended = false

    // The mistake: checking the size before looking at the key, so an update at the limit is dropped
    fun setAttribute(key: String, value: Any) {
        if (ended) return
        if (attributes.size >= attributeLimit) { dropped++; return }
        attributes[key] = value
    }

    fun setStatus(code: Status, desc: String? = null) {
        if (ended || code == Status.UNSET || status == Status.OK) return
        status = code
        description = if (code == Status.ERROR) desc else null
    }

    fun end() { ended = true }
}
