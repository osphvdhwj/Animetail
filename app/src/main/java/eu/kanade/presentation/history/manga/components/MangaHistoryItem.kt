package eu.kanade.presentation.history.manga.components

import androidx.collection.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.util.lang.toTimestampString
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.items.chapter.interactor.GetChapter
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

private data class ChapterMetadata(
    val chapterName: String?,
    val isRead: Boolean,
)

private val chapterMetadataCache = LruCache<Long, ChapterMetadata>(300)
private val THUMBNAIL_GRADIENT = Brush.verticalGradient(
    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
)

@Composable
fun MangaHistoryItem(
    history: MangaHistoryWithRelations,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    onMarkRead: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cached = remember(history.chapterId) { chapterMetadataCache[history.chapterId] }
    var chapterName: String? by remember(history.chapterId) { mutableStateOf(cached?.chapterName) }
    var isRead: Boolean? by remember(history.chapterId) { mutableStateOf(cached?.isRead) }
    var showMenu by remember { mutableStateOf(false) }
    val lastPage = history.lastPageRead.takeIf { it > 0L }

    if (cached == null) {
        LaunchedEffect(history.chapterId) {
            val getChapter: GetChapter = Injekt.get()
            val ch = try {
                getChapter.await(history.chapterId)
            } catch (_: Throwable) {
                null
            }
            if (ch != null) {
                val name = ch.name.takeIf { it.isNotBlank() }
                chapterName = name
                isRead = ch.read
                chapterMetadataCache.put(history.chapterId, ChapterMetadata(name, ch.read))
            }
        }
    }

    Surface(
        shape = DS.radiusCard,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        border = BorderStroke(
            width = DS.strokeHairline,
            color = DS.Glass.borderColor(0.24f),
        ),
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .bouncyPress(pressedScale = 0.97f)
            .clip(DS.radiusCard)
            .clickable(onClick = onClickResume),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(94.dp)
                    .clip(DS.radiusMedium),
            ) {
                ItemCover.Book(
                    modifier = Modifier.fillMaxSize(),
                    data = history.coverData,
                    onClick = onClickCover,
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(THUMBNAIL_GRADIENT),
                )

                val badgeText = when {
                    isRead == true -> "Read"
                    lastPage != null -> "p. ${(lastPage + 1).toInt()}"
                    else -> null
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 4.dp, end = 4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            if (isRead == true) {
                                Icon(
                                    imageVector = Icons.Outlined.DoneAll,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                            Text(
                                text = badgeText,
                                color = if (isRead == true) MaterialTheme.colorScheme.primary else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = history.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (history.chapterNumber > -1) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "CH ${formatChapterNumber(history.chapterNumber)}",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    val chName = chapterName
                    if (!chName.isNullOrBlank()) {
                        Text(
                            text = chName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val readAt = remember(history.readAt) { history.readAt?.toTimestampString() ?: "" }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = readAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                    )

                    if (lastPage != null) {
                        Text(
                            text = " • Page ${(lastPage + 1).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(MR.strings.label_more),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(MR.strings.action_show_manga)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Info, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onClickCover()
                        },
                    )
                    if (onMarkRead != null && isRead != null) {
                        val currentRead = isRead!!
                        DropdownMenuItem(
                            text = { Text(if (currentRead) "Mark as unread" else "Mark as read") },
                            leadingIcon = {
                                Icon(
                                    if (currentRead) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showMenu = false
                                onMarkRead(!currentRead)
                            },
                        )
                    }
                    if (!history.coverData.isMangaFavorite) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.add_to_library)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null)
                            },
                            onClick = {
                                showMenu = false
                                onClickFavorite()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(MR.strings.action_delete)) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onClickDelete()
                        },
                    )
                }
            }
        }
    }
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
