package ondevice

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ModelHolder<M : AutoCloseable>(private val load: suspend () -> M) {
    private val mutex = Mutex()
    private var model: M? = null

    suspend fun <R> use(block: suspend (M) -> R): R = mutex.withLock {
        val ready = model ?: load().also { model = it }
        block(ready)
    }

    suspend fun release() = mutex.withLock {
        model?.close()
        model = null
    }
}
