package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import kotlin.time.Duration.Companion.seconds

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(DS.Spacing.none),
) {
    val state = rememberLazyListState()
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = items.findHighlightedIndex(highlightKey)
            if (i >= 0) {
                delay(0.5.seconds)
                state.animateScrollToItem(i)
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
    ) {
        items.fastForEachIndexed { i, preference ->
            when (preference) {
                // Create Preference Group
                is Preference.PreferenceGroup -> {
                    if (!preference.enabled) return@fastForEachIndexed

                    item(
                        key = "group_header_${i}_${preference.title}",
                        contentType = "group_header",
                    ) {
                        Column {
                            PreferenceGroupHeader(title = preference.title, icon = preference.icon)
                        }
                    }
                    val lastGroupIdx = preference.preferenceItems.lastIndex
                    itemsIndexed(
                        items = preference.preferenceItems,
                        key = { _, item -> "${i}_${item.title}_${item.hashCode()}" },
                        contentType = { _, _ -> "pref_item" },
                    ) { idx, item ->
                        val position = when {
                            lastGroupIdx <= 0 -> PreferencePosition.Single
                            idx == 0 -> PreferencePosition.First
                            idx == lastGroupIdx -> PreferencePosition.Last
                            else -> PreferencePosition.Middle
                        }
                        CompositionLocalProvider(LocalPreferenceGroupPosition provides position) {
                            PreferenceItem(
                                item = item,
                                highlightKey = highlightKey,
                            )
                        }
                    }
                    item(
                        key = "group_spacer_$i",
                        contentType = "group_spacer",
                    ) {
                        if (i < items.lastIndex) {
                            HorizontalDivider(
                                thickness = DS.strokeHairline,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                }

                // Create Preference Item
                is Preference.PreferenceItem<*> -> item(
                    key = "root_item_${i}_${preference.title}",
                    contentType = "pref_item",
                ) {
                    CompositionLocalProvider(
                        LocalPreferenceGroupPosition provides PreferencePosition.Standalone,
                    ) {
                        PreferenceItem(
                            item = preference,
                            highlightKey = highlightKey,
                        )
                    }
                }
            }
        }
    }
}

private fun List<Preference>.findHighlightedIndex(highlightKey: String): Int {
    return flatMap {
        if (it is Preference.PreferenceGroup) {
            buildList<String?> {
                add(null) // Header
                addAll(it.preferenceItems.map { groupItem -> groupItem.title })
                add(null) // Spacer
            }
        } else {
            listOf(it.title)
        }
    }.indexOfFirst { it == highlightKey }
}
