package drills

/**
 * Three-way merge of a note edited on this phone and on the server.
 *  base   = the last version both sides agreed on
 *  For each field:
 *   - only one side changed it          -> take that side
 *   - both changed it to the same value -> take it
 *   - both changed it differently       -> take remote, and add the field name to conflicts
 * Field names: "title", "body", "done".
 */
fun merge(base: NoteFields, local: NoteFields, remote: NoteFields): Merge = TODO("Lesson 22")
