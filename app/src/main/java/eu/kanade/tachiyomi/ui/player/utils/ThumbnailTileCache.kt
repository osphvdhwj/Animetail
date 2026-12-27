package eu.kanade.tachiyomi.ui.player.utils

/**
 * Small access-order LRU cache whose reads, writes, eviction and clear operations are atomic.
 *
 * LinkedHashMap access-order reads mutate the map, so every operation must share the same lock.
 */
internal class ThumbnailTileCache<K, V>(private val maxEntries: Int) {
    init {
        require(maxEntries > 0)
    }

    private val entries = object : LinkedHashMap<K, V>(maxEntries + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(key: K): V? = entries[key]

    @Synchronized
    fun put(key: K, value: V) {
        entries[key] = value
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    @Synchronized
    fun size(): Int = entries.size
}
