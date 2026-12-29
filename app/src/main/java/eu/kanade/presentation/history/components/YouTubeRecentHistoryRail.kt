package eu.kanade.presentation.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import tachiyomi.presentation.core.components.material.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable

data class RecentHistoryEntry(
    val id: Long,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val coverData: Any? = null,
    val progress: Float = 0f, // 0.0 to 1.0
    val isAnime: Boolean = true,
    val onClick: () -> Unit,
    val onResumeClick: () -> Unit,
)

@Composable
fun YouTubeRecentHistoryRail(
    historyItems: List<RecentHistoryEntry>,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (historyItems.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        // Section Header with "View All"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    modifier = Modifier.size(DS.Spacing.xl),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            TextButton(onClick = onViewAllClick) {
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.width(DS.Spacing.xs))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "View all history",
                    modifier = Modifier.size(DS.Spacing.lg),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = DS.Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = historyItems,
                key = { "${it.isAnime}_${it.id}" },
                contentType = { "history_card" },
            ) { item ->
                YouTubeHistoryCard(item = item)
            }
        }
    }
}

@Composable
private fun YouTubeHistoryCard(
    item: RecentHistoryEntry,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(DS.Size.historyRailCardWidth)
            .clip(DS.radiusMedium)
            .bouncyClickable(onClick = item.onClick)
            .padding(DS.Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(DS.radiusMedium),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = item.coverData ?: item.coverUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Bottom Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                                startY = 40f,
                            ),
                        ),
                )

                // Quick Resume Play Button Overlay
                Surface(
                    onClick = item.onResumeClick,
                    shape = CircleShape,
                    color = Color(0xCC121118),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(DS.Spacing.compact)
                        .size(DS.Size.youtubeResumeButtonSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (item.isAnime) Icons.Outlined.PlayArrow else Icons.Outlined.AutoStories,
                            contentDescription = "Resume",
                            modifier = Modifier.size(DS.Size.iconSmallPlus),
                            tint = Color.White,
                        )
                    }
                }

                // Bottom Progress Bar
                if (item.progress > 0f) {
                    LinearProgressIndicator(
                        progress = { item.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(DS.Size.historyProgressHeight),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.3f),
                    )
                }
            }
        }

        // Title and Subtitle Info
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = DS.TypeScale.compactLabel,
        )

        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
