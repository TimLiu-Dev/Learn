package drills

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.seconds

fun resilientFeed(connect: (afterId: Long?) -> Flow<LiveEvent>): Flow<LiveEvent> = flow {
    var lastId: Long? = null
    var wait = 1.seconds
    while (true) {
        // catch{} handles only failures from the connection. A failure in our collector,
        // and cancellation, still pass straight through.
        connect(lastId).catch { }.collect { event ->
            wait = 1.seconds
            if (lastId.let { it == null || event.id > it }) {
                lastId = event.id
                emit(event)
            }
        }
        delay(wait)
        wait = minOf(wait * 2, 30.seconds)
    }
}
