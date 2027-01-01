package eu.kanade.presentation.history.components.compact

import eu.kanade.presentation.design.DS

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.util.system.IosCapability
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.design.LocalIosMode
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgressState
import eu.kanade.domain.history.HistoryRow
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistorySelectedMark
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.rememberViewedTime
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.finishedLabel
import eu.kanade.presentation.history.itemTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

internal val CoverWidth = 50.dp
internal val CompactTextSpacing = DS.Spacing.xs
private val CoverShape = DS.radiusSmall

/** Cover, title and where the latest episode was left. The cover opens the title and the rest resumes. */
@Composable
internal fun HistoryCompactRow(
    row: HistoryRow,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val entry = row.latest
    val selected = selection.isSelected(row.entryIds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableRow(selection, row.entryIds) { actions.onClickResume(entry) }
            .padding(start = DS.Spacing.sm, top = DS.Spacing.sm, end = DS.Spacing.md, bottom = DS.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        CompactCover(
            entry = entry,
            selected = selected,
            modifier = Modifier.combinedClickable(
                onClickLabel = stringResource(MR.strings.history_open_details),
                onLongClickLabel = stringResource(MR.strings.action_menu),
                onClick = {
                    if (selection.isActive) selection.toggle(row.entryIds) else actions.onClickCover(entry)
                },
                onLongClick = onOpenMenu,
            ),
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = DS.Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(CompactTextSpacing),
        ) {
            Text(
                text = entry.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            // A movie without a number is named after its title, which is already above
            val itemTitle = media.itemTitle(entry).takeIf { it != entry.title }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                itemTitle?.let {
                    Text(
                        text = it,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (row.entries.size > 1) {
                    OlderEpisodesButton(row.entries.size - 1, expanded, onToggleExpanded)
                }
            }
            CompactStatus(entry = entry, media = media, timeFormatter = timeFormatter)
        }
        if (!selection.isActive) {
            if (entry.isInLibrary) {
                RemoveEpisodeButton(onClick = { actions.onRemove(listOf(entry.historyId)) })
            } else {
                AddToLibraryButton(onClick = { actions.onClickFavorite(entry) })
            }
        }
        HistoryProgressRing(state = entry.progressState(media))
    }
}

@Composable
internal fun CompactStatus(
    entry: HistoryEntry,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
) {
    val state = entry.progressState(media)
    val status = if (state == HistoryProgressState.Finished) media.finishedLabel() else media.progressText(entry)
    Text(
        text = supportingLine(rememberViewedTime(entry, timeFormatter), status),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CompactCover(entry: HistoryEntry, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    val blurAdultCovers by remember { context.appGraph.uiPreferences.historyBlurAdultCovers }.collectAsState()
    val shouldBlur = entry.isNsfwSource && blurAdultCovers
    var revealed by remember(entry.historyId) { mutableStateOf(false) }
    val blurred = shouldBlur && !revealed
    val iosMode = LocalIosMode.current
    val blurFallback = iosMode.tier != IosCapabilityTier.TIER_2 ||
        !iosMode.systemMotionAllowed ||
        IosCapability.isBatterySaverOn(context)
    val liveBlur = blurred && !blurFallback
    val coverStateLabel = stringResource(
        if (blurred) MR.strings.history_cover_hidden else MR.strings.history_cover_shown,
    )
    val revealLabel = stringResource(MR.strings.history_reveal_cover)
    val hideLabel = stringResource(MR.strings.history_hide_cover)
    Box(
        modifier = Modifier
            .clip(CoverShape)
            .then(modifier)
            .semantics(mergeDescendants = true) {
                if (shouldBlur) {
                    stateDescription = coverStateLabel
                    liveRegion = LiveRegionMode.Polite
                    customActions = buildList {
                        if (blurred) {
                            add(CustomAccessibilityAction(revealLabel) { revealed = true; true })
                        } else {
                            add(CustomAccessibilityAction(hideLabel) { revealed = false; true })
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = entry.coverData,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            error = androidx.compose.ui.res.painterResource(eu.kanade.tachiyomi.R.drawable.cover_error_vector),
            modifier = Modifier
                .size(width = CoverWidth, height = 70.dp)
                .background(colors.surfaceContainerHighest)
                .blur(if (liveBlur) 12.dp else 0.dp),
        )
        if (blurred) {
            Box(
                modifier = Modifier
                    .size(width = CoverWidth, height = 70.dp)
                    .background(colors.scrim.copy(alpha = if (blurFallback) 0.85f else 0.35f))
                    .clickable(
                        onClickLabel = stringResource(MR.strings.history_reveal_cover),
                        onClick = { revealed = true },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Filled.Visibility,
                    contentDescription = stringResource(MR.strings.history_reveal_cover),
                    tint = colors.onSurface,
                )
            }
        }
        if (selected) HistorySelectedMark()
    }
}

@Composable
private fun OlderEpisodesButton(count: Int, expanded: Boolean, onClick: () -> Unit) {
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "olderEpisodes")
    val label = if (expanded) {
        stringResource(MR.strings.history_show_less)
    } else {
        stringResource(MR.strings.history_show_more, count)
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, top = DS.Spacing.xxs, end = 6.dp, bottom = DS.Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "+$count",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(DS.Size.iconSmall).rotate(chevronRotation),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Tapping resumes, or picks the row while selecting; holding starts the selection. */
@Composable
internal fun Modifier.selectableRow(
    selection: HistorySelectionState,
    historyIds: List<Long>,
    dragKey: String = historyIds.joinToString(","),
    onResume: () -> Unit,
): Modifier {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isSelected = selection.isSelected(historyIds)
    return semantics { if (selection.isActive) selected = isSelected }
        .combinedClickable(
            onClickLabel = stringResource(
                if (selection.isActive) TLMR.strings.history_select else MR.strings.action_resume,
            ),
            onClick = { if (selection.isActive) selection.toggle(historyIds) else onResume() },
            onLongClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                if (!selection.isSelected(historyIds)) selection.toggle(historyIds)
            },
        )
}
