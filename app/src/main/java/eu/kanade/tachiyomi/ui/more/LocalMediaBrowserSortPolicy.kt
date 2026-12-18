package eu.kanade.tachiyomi.ui.more

/** Keeps MPV Extended-style Recents chronological regardless of the library's chosen sort mode. */
internal object LocalMediaBrowserSortPolicy {
    fun effectiveOrder(
        requestedOrder: String,
        isRecentDestination: Boolean,
    ): String = if (isRecentDestination) "recent" else requestedOrder

    /** True only for the exact persisted order represented by the active sort selection. */
    fun isSelectedOrder(optionKey: String, selectedKey: String): Boolean =
        optionKey.isNotBlank() && optionKey == selectedKey
}
