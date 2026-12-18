package eu.kanade.tachiyomi.ui.more

/** Small bounded cache so navigating deeper does not re-query every ancestor breadcrumb. */
internal object LocalMediaBrowserBreadcrumbCache {
    const val MAX_ENTRIES = 256

    private data class Key(val treeUri: String, val documentId: String)
    private val names = LinkedHashMap<Key, String>(32, 0.75f, true)

    @Synchronized
    fun getOrLoad(treeUri: String, documentId: String, loader: () -> String?): String? {
        val key = Key(treeUri, documentId)
        names[key]?.let { return it }
        val loaded = loader()?.takeIf(String::isNotBlank) ?: return null
        names[key] = loaded
        while (names.size > MAX_ENTRIES) {
            val eldest = names.entries.iterator()
            if (eldest.hasNext()) {
                eldest.next()
                eldest.remove()
            } else break
        }
        return loaded
    }

    @Synchronized
    fun invalidateTree(treeUri: String) {
        names.keys.removeAll { it.treeUri == treeUri }
    }

    @Synchronized
    fun invalidateDocument(treeUri: String, documentId: String) {
        names.remove(Key(treeUri, documentId))
    }

    @Synchronized
    fun clear() {
        names.clear()
    }

    @Synchronized
    internal fun size(): Int = names.size
}
