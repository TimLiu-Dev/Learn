package dev.fieldnotes.model

data class Merge(val result: NoteFields, val lostText: String?)

/** The three-way merge from the lesson 22 drill, plus keeping any text that lost. */
fun merge(base: NoteFields, local: NoteFields, remote: NoteFields): Merge {
    val lost = mutableListOf<String>()
    fun pickText(b: String, l: String, r: String): String = when {
        l == b || l == r -> r
        r == b -> l
        else -> { lost += l; r }
    }
    val title = pickText(base.title, local.title, remote.title)
    val body = pickText(base.body, local.body, remote.body)
    // A two-value field cannot truly conflict: if both sides changed it, they agree.
    val done = if (local.done != base.done) local.done else remote.done
    return Merge(NoteFields(title, body, done), lost.joinToString("\n").ifBlank { null })
}
