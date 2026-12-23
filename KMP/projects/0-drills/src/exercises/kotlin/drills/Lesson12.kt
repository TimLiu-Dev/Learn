package drills

/**
 * Turn a deep link into a back stack, so Back always leads somewhere sensible.
 *
 *  https://fieldnotes.dev/notes/42        -> [Home, Note(42)]
 *  https://fieldnotes.dev/notes/42/edit   -> [Home, Note(42), EditNote(42)]
 *  fieldnotes://notes/42                  -> [Home, Note(42)]
 *  anything else                          -> [Home]
 *
 * Ignore query strings, fragments and a trailing slash.
 * Links come from outside your app. Accept only ids made of letters, digits, '-' or '_',
 * and only your own https host.
 */
fun backStackFor(url: String): List<Route> = TODO("Lesson 12")
