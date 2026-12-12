package eu.kanade.domain.ui.model

enum class HistorySwipeAction(val label: String) {
    DISABLED("Disabled"),
    MARK_WATCHED_READ("Mark watched / read"),
    REMOVE_FROM_HISTORY("Remove from history"),
    TOGGLE_LIBRARY("Add / remove from library"),
    OPEN_INFO("Open info"),
}
