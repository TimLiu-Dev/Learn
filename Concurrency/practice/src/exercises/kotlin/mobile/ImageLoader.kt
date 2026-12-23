package mobile

import kotlinx.coroutines.CoroutineScope

/** Shares downloads, limits them, caches results, and stops work nobody is waiting for. */
class ImageLoader(
    private val parent: CoroutineScope,
    private val maxDownloads: Int,
    private val cacheSize: Int,
    private val download: suspend (String) -> String,
) {
    suspend fun load(url: String): String {
        // TODO 1: return cached images (keep the cacheSize most recently used)
        // TODO 2: callers with the same url share one download
        // TODO 3: at most maxDownloads at a time
        // TODO 4: cancel a download when its last caller leaves, and only then
        return download(url)
    }
}
