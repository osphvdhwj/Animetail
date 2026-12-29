package eu.kanade.tachiyomi.ui.history

internal data class HistoryPageRequest(
    val query: String,
    val sortMode: Int,
    val generation: Long,
)

internal fun isCurrentHistoryPageRequest(
    request: HistoryPageRequest,
    current: HistoryPageRequest,
): Boolean = request == current
