package drills

fun merge(base: NoteFields, local: NoteFields, remote: NoteFields): Merge {
    val conflicts = mutableSetOf<String>()
    fun <T> pick(name: String, field: (NoteFields) -> T): T {
        val (b, l, r) = Triple(field(base), field(local), field(remote))
        if (l == b || l == r) return r
        if (r != b) { conflicts += name; return r }
        return l
    }
    val result = NoteFields(pick("title") { it.title }, pick("body") { it.body }, pick("done") { it.done })
    return Merge(result, conflicts)
}
