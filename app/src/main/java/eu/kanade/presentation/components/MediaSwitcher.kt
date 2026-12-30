package eu.kanade.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Shared Anime/Manga media switcher used by Library, History, Browse, and Updates top bars.
 * Both counts are shown as compact shaped badges whenever they are available.
 */
@Composable
fun LibraryMediaSwitcher(
    isAnime: Boolean,
    onSelectAnime: () -> Unit,
    onSelectManga: () -> Unit,
    animeCount: Int? = null,
    mangaCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    val animeLabel = stringResource(MR.strings.label_anime)
    val mangaLabel = stringResource(MR.strings.label_manga)
    val options = remember(isAnime, animeCount, mangaCount, animeLabel, mangaLabel) {
        listOf(
            SegmentedPillOption(
                label = animeLabel,
                icon = Icons.Rounded.Movie,
                count = animeCount?.takeIf { it > 0 },
            ),
            SegmentedPillOption(
                label = mangaLabel,
                icon = Icons.Rounded.AutoStories,
                count = mangaCount?.takeIf { it > 0 },
            ),
        )
    }
    SegmentedPillSwitcher(
        selectedIndex = if (isAnime) 0 else 1,
        options = options,
        onSelect = { index ->
            if (index == 0) onSelectAnime() else onSelectManga()
        },
        modifier = modifier,
    )
}
