package eu.kanade.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = DS.TypeScale.toolbarSearch,
            fontWeight = FontWeight.Bold,
        ),
        modifier = modifier.padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.md),
    )
}

@Composable
fun MediaFormatFilterChips(
    selectedMediaType: MediaType,
    onMediaTypeSelected: (MediaType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mediaTypes = remember { MediaType.entries.toTypedArray() }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        items(
            items = mediaTypes,
            key = { it.name },
            contentType = { "media_filter" },
        ) { mediaType ->
            val isSelected = selectedMediaType == mediaType
            val label = mediaType.getLabel()
            FilterChip(
                modifier = Modifier.bouncyPress(),
                selected = isSelected,
                onClick = { onMediaTypeSelected(mediaType) },
                label = {
                    Text(
                        text = label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = mediaType.icon,
                        contentDescription = label,
                        modifier = Modifier.size(16.dp),
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else mediaType.color,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = mediaType.color,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White,
                ),
                shape = DS.radiusPill,
            )
        }
    }
}

val POPULAR_GENRES = listOf(
    "All Genres",
    "Action",
    "Adventure",
    "Comedy",
    "Drama",
    "Fantasy",
    "Romance",
    "Sci-Fi",
    "Mystery",
    "Supernatural",
    "Slice of Life",
    "Sports",
    "Horror",
    "Thriller",
)

@Composable
fun GenreFilterChips(
    selectedGenre: String,
    onGenreSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = DS.Spacing.lg, vertical = DS.Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
    ) {
        items(
            items = POPULAR_GENRES,
            key = { it },
            contentType = { "genre_filter" },
        ) { genre ->
            val isSelected = selectedGenre == genre || (selectedGenre.isEmpty() && genre == "All Genres")
            FilterChip(
                modifier = Modifier.bouncyPress(),
                selected = isSelected,
                onClick = {
                    onGenreSelected(if (genre == "All Genres") "" else genre)
                },
                label = {
                    Text(
                        text = genre,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                shape = DS.radiusPill,
            )
        }
    }
}

@Composable
fun HomeFeedSection(
    title: String,
    items: List<HomeItemData>,
    selectedMediaType: MediaType,
    selectedGenre: String = "",
    itemsPerSection: Int = 12,
    shouldFilterByType: Boolean = true,
    onItemClick: (HomeItemData) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val filteredItems = remember(items, selectedMediaType, selectedGenre, itemsPerSection, shouldFilterByType) {
        var result = if (!shouldFilterByType || selectedMediaType == MediaType.ALL) {
            items
        } else {
            items.filter { it.mediaType == selectedMediaType }
        }
        if (selectedGenre.isNotBlank()) {
            result = result.filter { it.genres.contains(selectedGenre, ignoreCase = true) }
        }
        result.take(itemsPerSection)
    }

    if (filteredItems.isNotEmpty()) {
        Column(modifier = modifier) {
            SectionHeader(title = title)
            LazyRow(
                contentPadding = PaddingValues(horizontal = DS.Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md),
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { index, item -> "${item.mediaType.name}_${item.id}_${item.title.hashCode()}_$index" },
                    contentType = { _, _ -> "poster_card" },
                ) { _, item ->
                    MediaPosterCard(
                        item = item,
                        onClick = { onItemClick(item) },
                    )
                }
            }
        }
    }
}
