package eu.kanade.presentation.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.entries.components.ItemCover
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Clock

private val COVER_SHAPE = RoundedCornerShape(11.dp)
private val ROW_SHAPE = RoundedCornerShape(16.dp)

internal enum class HistoryTimeFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    FAVORITES("In Library"),
}

internal inline fun <T> filterHistoryByTimeRange(
    entries: List<T>,
    filter: HistoryTimeFilter,
    crossinline headerDateOrNull: (T) -> LocalDate?,
    crossinline isFavoriteItem: (T) -> Boolean = { true },
): List<T> {
    if (filter == HistoryTimeFilter.ALL || entries.isEmpty()) return entries
    if (filter == HistoryTimeFilter.FAVORITES) {
        return buildList {
            var pendingHeader: T? = null
            for (entry in entries) {
                if (headerDateOrNull(entry) != null) {
                    pendingHeader = entry
                } else if (isFavoriteItem(entry)) {
                    if (pendingHeader != null) {
                        add(pendingHeader)
                        pendingHeader = null
                    }
                    add(entry)
                }
            }
        }
    }
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val minEpochDay = (if (filter == HistoryTimeFilter.TODAY) today else today.minus(7, DateTimeUnit.DAY))
        .toEpochDays()
        .toLong()
    val headerEpochDays = LongArray(entries.size) { idx ->
        headerDateOrNull(entries[idx])?.toEpochDays()?.toLong() ?: Long.MIN_VALUE
    }
    val keptIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterHistoryIndices(headerEpochDays, minEpochDay)
    return List(keptIndices.size) { i -> entries[keptIndices[i]] }
}

private fun historySortLabel(sortMode: Int): String = when (sortMode) {
    1 -> "Oldest"
    2 -> "A–Z"
    else -> "Newest"
}

@Composable
internal fun HistoryQuickFilterBar(
    selectedFilter: HistoryTimeFilter,
    onSelectFilter: (HistoryTimeFilter) -> Unit,
    entryCount: Int,
    sortMode: Int = 0,
    onCycleSortMode: () -> Unit = {},
    compactMode: Boolean = false,
    onToggleCompactMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(HistoryTimeFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (selected) {
                    null
                } else {
                    BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant)
                },
                onClick = { onSelectFilter(filter) },
            ) {
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // Inline sort mode switcher (Newest / Oldest / A-Z)
        item(key = "history_sort_chip") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant),
                onClick = onCycleSortMode,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = "Sort",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = historySortLabel(sortMode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Compact vs Comfortable density toggle
        item(key = "history_density_toggle") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (compactMode) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (compactMode) {
                    null
                } else {
                    BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant)
                },
                onClick = onToggleCompactMode,
            ) {
                Icon(
                    imageVector = if (compactMode) Icons.Outlined.ViewStream else Icons.Outlined.ViewAgenda,
                    contentDescription = if (compactMode) "Compact density" else "Comfortable density",
                    tint = if (compactMode) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .size(18.dp),
                )
            }
        }

        item(key = "history_count_pill") {
            Text(
                text = "$entryCount",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun HistoryDateHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryMediaCard(
    title: String,
    coverData: Any?,
    isFavorite: Boolean,
    unitBadge: String?,
    episodeOrChapterName: String?,
    timestampText: String,
    @Suppress("UNUSED_PARAMETER") coverBadgeText: String?,
    coverBadgeCompleted: Boolean,
    progressFraction: Float?,
    progressDetailText: String?,
    accentColor: Color,
    markActionLabel: String?,
    markActionCompleted: Boolean,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    onMarkToggle: (() -> Unit)?,
    onQuickRemove: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onMarkToggle?.invoke()
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                (onQuickRemove ?: onClickDelete).invoke()
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> {}
        }
    }

    val isInProgress = progressFraction != null && progressFraction in 0.01f..0.98f
    val rowBackground = if (isInProgress) {
        accentColor.copy(alpha = 0.08f)
    } else {
        Color.Transparent
    }
    val statusDetail = progressDetailText ?: if (coverBadgeCompleted) "Completed" else null
    val metaLine = listOfNotNull(
        timestampText.takeIf { it.isNotBlank() },
        statusDetail?.takeIf { it.isNotBlank() },
    ).joinToString(" • ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = if (compact) 1.dp else 2.dp),
    ) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = onMarkToggle != null,
            enableDismissFromEndToStart = true,
            backgroundContent = {
                val direction = dismissState.dismissDirection
                val isMarkSwipe = direction == SwipeToDismissBoxValue.StartToEnd
                val bgColor = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> accentColor.copy(alpha = 0.18f)
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(ROW_SHAPE)
                        .background(bgColor)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isMarkSwipe) Arrangement.Start else Arrangement.End,
                ) {
                    if (isMarkSwipe && markActionLabel != null) {
                        Icon(
                            imageVector = if (markActionCompleted) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = markActionLabel,
                            tint = accentColor,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = markActionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                        )
                    } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(MR.strings.action_delete),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ROW_SHAPE)
                    .background(rowBackground, ROW_SHAPE)
                    .combinedClickable(
                        onClick = onClickResume,
                        onLongClick = { showSheet = true },
                    )
                    .padding(horizontal = 8.dp, vertical = if (compact) 7.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (compact) 48.dp else 68.dp)
                        .height(if (compact) 68.dp else 96.dp)
                        .clip(COVER_SHAPE),
                ) {
                    ItemCover.Book(
                        modifier = Modifier.fillMaxSize(),
                        data = coverData,
                        onClick = onClickCover,
                    )
                }

                Spacer(modifier = Modifier.width(if (compact) 12.dp else 14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
                ) {
                    // Line 1: Title (SemiBold)
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (compact) 14.sp else 15.sp,
                            lineHeight = if (compact) 18.sp else 20.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    // Line 2: Tonal unit pill + episode/chapter name
                    if (unitBadge != null || !episodeOrChapterName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (unitBadge != null) {
                                Surface(
                                    shape = DS.radiusPill,
                                    color = accentColor.copy(alpha = 0.13f),
                                ) {
                                    Text(
                                        text = unitBadge,
                                        color = accentColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (!episodeOrChapterName.isNullOrBlank()) {
                                Text(
                                    text = episodeOrChapterName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }
                    }

                    // Sleek progress bar outside artwork, directly beneath metadata
                    if (progressFraction != null && progressFraction > 0f) {
                        LinearProgressIndicator(
                            progress = { progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .height(3.dp)
                                .clip(DS.radiusPill),
                            color = accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }

                    // Line 3: Relative time + status / remaining time in muted text
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Right-aligned tonal Resume button + secondary Options sheet trigger
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onClickResume,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(
                        onClick = { showSheet = true },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(start = if (compact) 68.dp else 90.dp, end = 8.dp),
            thickness = DS.strokeHairline,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            shape = DS.radiusSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(68.dp)
                            .clip(COVER_SHAPE),
                    ) {
                        ItemCover.Book(
                            modifier = Modifier.fillMaxSize(),
                            data = coverData,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(unitBadge, episodeOrChapterName).joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = DS.strokeHairline,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                Spacer(modifier = Modifier.height(4.dp))

                HistorySheetActionRow(
                    icon = Icons.Outlined.PlayArrow,
                    label = "Resume",
                    tint = accentColor,
                    onClick = {
                        showSheet = false
                        onClickResume()
                    },
                )
                HistorySheetActionRow(
                    icon = Icons.Outlined.Info,
                    label = stringResource(MR.strings.action_show_manga),
                    onClick = {
                        showSheet = false
                        onClickCover()
                    },
                )
                if (onMarkToggle != null && markActionLabel != null) {
                    HistorySheetActionRow(
                        icon = if (markActionCompleted) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        label = markActionLabel,
                        onClick = {
                            showSheet = false
                            onMarkToggle()
                        },
                    )
                }
                if (!isFavorite) {
                    HistorySheetActionRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        label = stringResource(MR.strings.add_to_library),
                        onClick = {
                            showSheet = false
                            onClickFavorite()
                        },
                    )
                }
                HistorySheetActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(MR.strings.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        showSheet = false
                        onClickDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun HistorySheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DS.radiusMedium)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}
