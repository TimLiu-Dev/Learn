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

    fun setAttribute(key: String, value: Any) {
        if (ended) return
        if (key !in attributes && attributes.size >= attributeLimit) { dropped++; return }
        attributes[key] = value          // overwriting an existing key never counts against the limit
    }

    fun setStatus(code: Status, desc: String? = null) {
        if (ended || code == Status.UNSET || status == Status.OK) return
        status = code
        description = if (code == Status.ERROR) desc else null
    }

    fun end() { ended = true }
}
