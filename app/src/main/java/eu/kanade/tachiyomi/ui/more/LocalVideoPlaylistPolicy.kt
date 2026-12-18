package eu.kanade.tachiyomi.ui.more

/** Stable, side-effect-free playlist mutations used by the local media browser. */
internal object LocalVideoPlaylistPolicy {
    fun <T> deduplicateItems(items: Iterable<T>, key: (T) -> String): List<T> =
        items.filter { key(it).isNotBlank() }.distinctBy(key)

    fun <T> append(existing: List<T>, additions: Iterable<T>, key: (T) -> String): List<T> =
        deduplicateItems(existing + additions, key)

    fun <T> remove(items: List<T>, keys: Set<String>, key: (T) -> String): List<T> =
        items.filterNot { key(it) in keys }

    /**
     * Applies an editor selection without unexpectedly reordering saved entries.
     * Existing selected entries keep their stored positions; newly selected entries
     * are appended in the order supplied by the visible library.
     */
    fun <T> mergeSelection(
        existing: List<T>,
        selectedAvailable: List<T>,
        removeUnavailable: Boolean,
        key: (T) -> String,
    ): List<T> {
        val selectedByKey = selectedAvailable
            .filter { key(it).isNotBlank() }
            .distinctBy(key)
            .associateBy(key)
        val existingKeys = existing.mapTo(mutableSetOf(), key)
        val retained = existing.mapNotNull { old ->
            val itemKey = key(old)
            selectedByKey[itemKey] ?: old.takeIf { !removeUnavailable && itemKey !in selectedByKey.keys }
        }
        return deduplicateItems(retained + selectedAvailable.filter { key(it) !in existingKeys }, key)
    }

    private fun <T> availableKeys(items: Map<String, T>): Set<String> = items.keys

    fun <T> availableInStoredOrder(stored: List<T>, available: Iterable<T>, key: (T) -> String): List<T> {
        val byKey = available.filter { key(it).isNotBlank() }.associateBy(key)
        return stored.mapNotNull { byKey[key(it)] }.distinctBy(key)
    }

    fun <T> replace(playlists: List<T>, replacement: T, name: (T) -> String): List<T> {
        val target = name(replacement)
        val index = playlists.indexOfFirst { name(it).equals(target, ignoreCase = true) }
        return if (index < 0) playlists + replacement else playlists.toMutableList().apply { set(index, replacement) }
    }

    fun <T> rename(
        playlists: List<T>,
        oldName: String,
        newName: String,
        name: (T) -> String,
        copyWithName: (T, String) -> T,
    ): List<T>? {
        val normalized = normalizeName(newName)
        if (normalized.isBlank()) return null
        if (playlists.any { name(it) != oldName && name(it).equals(normalized, ignoreCase = true) }) return null
        val index = playlists.indexOfFirst { name(it) == oldName }
        if (index < 0) return null
        return playlists.toMutableList().apply { set(index, copyWithName(get(index), normalized)) }
    }

    fun <T> delete(playlists: List<T>, targetName: String, name: (T) -> String): List<T> =
        playlists.filterNot { name(it) == targetName }

    fun normalizeName(value: String): String = value.trim().replace(Regex("\\s+"), " ")
}
