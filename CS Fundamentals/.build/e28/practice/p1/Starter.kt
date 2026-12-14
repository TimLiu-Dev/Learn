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
        attributes[key] = value          // TODO: ended? new key beyond the limit?
    }

    fun setStatus(code: Status, desc: String? = null) {
        status = code                    // TODO: the status rules
        description = desc
    }

    fun end() { ended = true }
}
