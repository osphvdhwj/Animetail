package eu.kanade.tachiyomi.ui.more

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache

/** Bounded process-local decoded-thumbnail cache, limited by bitmap memory. */
internal object LocalVideoThumbnailCache {
    private const val MAX_CACHE_BYTES = 24 * 1024 * 1024
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }
    fun get(uri: Uri, width: Int, height: Int): Bitmap? = synchronized(cache) {
        val key = LocalVideoThumbnailPolicy.cacheKey(uri.toString(), width, height)
        cache.get(key)?.takeUnless(Bitmap::isRecycled) ?: run {
            cache.remove(key)
            null
        }
    }
    fun put(uri: Uri, width: Int, height: Int, bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        synchronized(cache) { cache.put(LocalVideoThumbnailPolicy.cacheKey(uri.toString(), width, height), bitmap) }
    }
    fun invalidate(uri: Uri) {
        val prefix = uri.toString() + "#"
        synchronized(cache) { cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach(cache::remove) }
    }
    fun clear() = synchronized(cache) { cache.evictAll() }
}
