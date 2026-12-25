package ondevice

/**
 * Lesson L04. Owns the one loaded model.
 *
 * - Two callers at the same time must share one model. A second 2 GB copy can kill the app.
 * - release() must wait until a running [use] is finished. Closing a model during a native
 *   call crashes the process.
 * - After release(), the next [use] loads the model again.
 */
class ModelHolder<M : AutoCloseable>(private val load: suspend () -> M) {

    suspend fun <R> use(block: suspend (M) -> R): R = TODO("Lesson L04")

    suspend fun release(): Unit = TODO("Lesson L04")
}
