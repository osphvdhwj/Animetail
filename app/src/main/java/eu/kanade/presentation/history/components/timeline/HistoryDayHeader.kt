package eu.kanade.presentation.history.components.timeline

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryDayLabel
import eu.kanade.domain.history.historyDayLabel
import eu.kanade.presentation.history.subtitle
import eu.kanade.presentation.history.title
import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.datetime.LocalDate
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource

// Phones in landscape: the sticky header gives up its second line to leave room for the cards.
private const val COMPACT_HEIGHT_DP = 480

/** Sticky day header: clean Google Photos style, transparent, left-aligned. */
@Composable
fun HistoryDayHeader(
    date: LocalDate,
    titleCount: Int,
    insets: TimelineInsets,
    isFirstDay: Boolean,
    singleLine: Boolean,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val label = remember(date) { date.historyDayLabel(System.currentTimeMillis().toLocalDate()) }
    val colors = MaterialTheme.colorScheme
    val isCompact = singleLine || LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    val haptics = LocalHapticFeedback.current
    val titlesText = pluralStringResource(MR.plurals.history_day_titles, titleCount, titleCount)

    val primaryText = if (label is HistoryDayLabel.Today ||
        label is HistoryDayLabel.Yesterday
    ) {
        label.title(date)
    } else {
        "${label.title(date)}, ${label.subtitle(date)}"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(
                start = insets.start,
                end = DS.Spacing.lg,
                top = if (isCompact) 6.dp else DS.Spacing.md,
                bottom = if (isCompact) 6.dp else 10.dp,
            )
            .semantics(mergeDescendants = true) {
                heading()
                this.selected = selected
            },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.primary else colors.onSurface,
        )
        Text(
            text = titlesText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}