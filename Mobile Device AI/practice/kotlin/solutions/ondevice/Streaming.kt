package ondevice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun Flow<String>.coalesce(windowMs: Long): Flow<String> = channelFlow {
    val lock = Mutex()
    val buffer = StringBuilder()
    var flushPlanned = false
    collect { token ->
        lock.withLock {
            buffer.append(token)
            if (!flushPlanned) {
                flushPlanned = true
                launch {
                    delay(windowMs)
                    lock.withLock {
                        flushPlanned = false
                        send(buffer.toString())
                        buffer.clear()
                    }
                }
            }
        }
    }
    // channelFlow waits for the launched flush, so the last tokens are never lost.
}
