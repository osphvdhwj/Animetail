package eu.kanade.tachiyomi.ui.more

/** Pure formatting and validation rules for metadata supplied by MediaStore. */
internal object LocalVideoMetadataPolicy {
    fun normalizeDimension(value: Int): Int = value.coerceAtLeast(0)

    /** Converts MediaStore epoch seconds to milliseconds without accepting missing or overflowing values. */
    fun dateAddedMillis(timestampSeconds: Long): Long? {
        if (timestampSeconds <= 0L || timestampSeconds > Long.MAX_VALUE / 1000L) return null
        return timestampSeconds * 1000L
    }

    fun formatResolution(width: Int, height: Int): String {
        val safeWidth = normalizeDimension(width)
        val safeHeight = normalizeDimension(height)
        return if (safeWidth == 0 || safeHeight == 0) "Unknown" else safeWidth.toString() + " × " + safeHeight
    }

    fun aspectRatio(width: Int, height: Int): String {
        val safeWidth = normalizeDimension(width)
        val safeHeight = normalizeDimension(height)
        if (safeWidth == 0 || safeHeight == 0) return "Unknown"
        val divisor = gcd(safeWidth, safeHeight)
        return (safeWidth / divisor).toString() + ":" + (safeHeight / divisor)
    }

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
