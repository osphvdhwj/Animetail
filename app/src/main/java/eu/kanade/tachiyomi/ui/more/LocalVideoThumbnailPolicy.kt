package eu.kanade.tachiyomi.ui.more

/** Stable cache-key policy for decoded local media thumbnails. */
internal object LocalVideoThumbnailPolicy {
    const val MAX_DIMENSION_PX = 2048
    fun normalizeDimension(value: Int): Int = value.coerceIn(1, MAX_DIMENSION_PX)
    fun cacheKey(uri: String, width: Int, height: Int): String {
        require(uri.isNotBlank()) { "A thumbnail URI is required." }
        return uri + "#" + normalizeDimension(width) + "x" + normalizeDimension(height)
    }
}
