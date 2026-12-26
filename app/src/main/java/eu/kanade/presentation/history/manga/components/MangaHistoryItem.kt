package eu.kanade.presentation.history.manga.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.history.components.HistoryMediaCard
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.util.lang.toTimestampString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Favorite
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun MangaHistoryItem(
    history: MangaHistoryWithRelations,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    tapResumes: Boolean = false,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    onMarkRead: ((Boolean) -> Unit)? = null,
    onQuickRemove: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    swipeRightAction: HistorySwipeAction = HistorySwipeAction.MARK_WATCHED_READ,
    swipeLeftAction: HistorySwipeAction = HistorySwipeAction.REMOVE_FROM_HISTORY,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val chapterName = history.chapterName.takeIf { it.isNotBlank() }
    val readState = history.isRead
    val lastPage = history.lastPageRead.takeIf { it > 0L }
    val badgeText = when {
        readState -> "Read"
        lastPage != null -> "p. ${(lastPage + 1).toInt()}"
        else -> null
    }
    val readAt = remember(history.readAt) { history.readAt?.toTimestampString(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)) ?: "" }

    HistoryMediaCard(
        title = history.title,
        coverData = history.coverData,
        isFavorite = history.coverData.isMangaFavorite,
        unitBadge = if (history.chapterNumber > -1) "Ch ${formatChapterNumber(history.chapterNumber)}" else null,
        episodeOrChapterName = chapterName,
        timestampText = readAt,
        activityCountText = "${history.readCount} chapters read",
        coverBadgeText = badgeText,
        coverBadgeCompleted = readState,
        progressFraction = if (readState) 1f else null,
        progressDetailText = if (lastPage != null) "Page ${(lastPage + 1).toInt()}" else null,
        accentColor = MaterialTheme.colorScheme.secondary,
        markActionLabel = if (readState) "Mark as unread" else "Mark as read",
        markActionCompleted = readState,
        onClickCover = onClickCover,
        onClickResume = onClickResume,
        tapResumes = tapResumes,
        onClickDelete = onClickDelete,
        onClickFavorite = onClickFavorite,
        onMarkToggle = onMarkRead?.let { handler -> { handler(!readState) } },
        onQuickRemove = onQuickRemove,
        onToggleFavorite = onToggleFavorite,
        swipeRightAction = swipeRightAction,
        swipeLeftAction = swipeLeftAction,
        selected = selected,
        selectionMode = selectionMode,
        onLongPress = onLongPress,
        compact = compact,
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun HistoryItemPreviews(
    @PreviewParameter(MangaHistoryWithRelationsProvider::class)
    historyWithRelations: MangaHistoryWithRelations,
) {
    TachiyomiPreviewTheme {
        Surface {
            MangaHistoryItem(
                history = historyWithRelations,
                onClickCover = {},
                onClickResume = {},
                onClickDelete = {},
                onClickFavorite = {},
            )
        }
    }
}
