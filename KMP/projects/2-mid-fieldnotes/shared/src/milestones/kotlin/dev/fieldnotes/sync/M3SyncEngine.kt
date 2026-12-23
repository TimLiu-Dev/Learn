package dev.fieldnotes.sync

import dev.fieldnotes.local.NoteDao
import dev.fieldnotes.model.SyncOutcome
import dev.fieldnotes.remote.NotesRemote

/**
 * MILESTONE 3 - the sync engine (lessons 22 and 24). The hardest and most valuable one.
 *
 * sync() pushes every dirty note, then pulls changes page by page. Only one sync runs at a time.
 *
 * Push
 *  - Before sending, store the NoteChange in sentJson. If it is still there next time, the answer
 *    got lost: send exactly the same change again first, not the newer text.
 *  - Accepted: store the server's version and base, and forget sentJson. Clear dirty ONLY if the
 *    note still says what you sent; otherwise the user typed during the upload.
 *  - Conflict with a server note equal to what you sent: that is your own change. Treat it as Accepted.
 *  - Any other conflict: merge(base, local, server), store it on top of the server's version, push
 *    again. A new note has no base; use what you sent. Give up after 3 tries and return TryLater.
 *  - Add new lostText below any that is still there.
 *  - An edit beats a delete, whichever side it happened on.
 *  - Rejected: count it, keep the text, forget sentJson and carry on with the others.
 *  - Unavailable -> TryLater. SignedOut -> SignedOut.
 *
 * Pull
 *  - Never overwrite a dirty note. Its own push will meet the conflict.
 *  - Save the page and its cursor in the same transaction.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M3*"
 */
class SyncEngine(private val dao: NoteDao, private val remote: NotesRemote) {
    suspend fun sync(): SyncOutcome = SyncOutcome.TryLater
}
