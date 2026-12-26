package eu.kanade.presentation.history.anime.components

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
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.util.lang.toTimestampString
import mihon.app.di.appGraph
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import java.util.concurrent.TimeUnit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun AnimeHistoryItem(
    history: AnimeHistoryWithRelations,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    tapResumes: Boolean = false,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    onMarkSeen: ((Boolean) -> Unit)? = null,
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
    val episodeName = history.episodeName.takeIf { it.isNotBlank() }
    val isSeen = history.seen
    val lastSeen = if (!isSeen && history.lastSecondSeen > 0L) history.lastSecondSeen else null
    val totalSec = if (!isSeen && history.lastSecondSeen > 0L && history.totalSeconds > 0L) history.totalSeconds else null

    val progressFraction = remember(lastSeen, totalSec) {
        if (lastSeen != null && totalSec != null && totalSec > 0L) {
            (lastSeen.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
    }
    val coverBadgeText = when {
        isSeen -> "Watched"
        lastSeen != null -> formatProgress(lastSeen)
        else -> null
    }
    val progressDetailText = when {
        isSeen -> "Completed"
        lastSeen != null && totalSec != null && totalSec > lastSeen -> {
            val remainingMin = TimeUnit.MILLISECONDS.toMinutes(totalSec - lastSeen)
            if (remainingMin > 0L) "${remainingMin}m left" else "<1m left"
        }
        lastSeen != null -> formatProgress(lastSeen)
        else -> null
    }
    val seenAt = remember(history.seenAt) { history.seenAt?.toTimestampString(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)) ?: "" }

    HistoryMediaCard(
        title = history.title,
        coverData = history.coverData,
        isFavorite = history.coverData.isAnimeFavorite,
        unitBadge = if (history.episodeNumber > -1) "Ep ${formatEpisodeNumber(history.episodeNumber)}" else null,
        episodeOrChapterName = episodeName,
        timestampText = seenAt,
        activityCountText = "${history.watchedCount} episodes watched",
        coverBadgeText = coverBadgeText,
        coverBadgeCompleted = isSeen,
        progressFraction = progressFraction,
        progressDetailText = progressDetailText,
        accentColor = MaterialTheme.colorScheme.primary,
        markActionLabel = if (isSeen) "Mark as unseen" else "Mark as seen",
        markActionCompleted = isSeen,
        onClickCover = onClickCover,
        onClickResume = onClickResume,
        tapResumes = tapResumes,
        onClickDelete = onClickDelete,
        onClickFavorite = onClickFavorite,
        onMarkToggle = onMarkSeen?.let { handler -> { handler(!isSeen) } },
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

private fun formatProgress(milliseconds: Long): String {
    return if (milliseconds > 3600000L) {
        String.format(
            "%d:%02d:%02d",
            TimeUnit.MILLISECONDS.toHours(milliseconds),
            TimeUnit.MILLISECONDS.toMinutes(milliseconds) -
                TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(milliseconds)),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    } else {
        String.format(
            "%d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(milliseconds),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryItemPreviews(
    @PreviewParameter(AnimeHistoryWithRelationsProvider::class)
    historyWithRelations: AnimeHistoryWithRelations,
) {
    TachiyomiPreviewTheme {
        Surface {
            AnimeHistoryItem(
                history = historyWithRelations,
                onClickCover = {},
                onClickResume = {},
                onClickDelete = {},
                onClickFavorite = {},
            )
        }
    }
}
