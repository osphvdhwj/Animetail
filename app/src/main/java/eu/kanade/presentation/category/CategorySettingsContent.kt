package eu.kanade.presentation.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceItem
import eu.kanade.presentation.more.settings.screen.getCategoriesLabel
import eu.kanade.presentation.more.settings.widget.TriStateListDialog
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.inverted
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun CategorySettingsContent(
    isAnime: Boolean,
    categories: List<Category>,
) {
    val context = LocalContext.current
    val libraryPreferences = context.appGraph.libraryPreferences

    val defaultPreference = if (isAnime) libraryPreferences.defaultAnimeCategory else libraryPreferences.defaultCategory
    val defaultEntries = buildMap {
        put(defaultPreference.defaultValue(), stringResource(MR.strings.default_category_summary))
        categories.forEach { put(it.id.toInt(), it.visualName) }
    }
    PreferenceItem(
        item = Preference.PreferenceItem.ListPreference(
            preference = defaultPreference,
            entries = defaultEntries,
            title = stringResource(if (isAnime) AYMR.strings.default_anime_category else AYMR.strings.default_manga_category),
            widget = { SettingsDisclosureChevron() },
        ),
        highlightKey = null,
    )

    val includedPreference = if (isAnime) libraryPreferences.animeUpdateCategories else libraryPreferences.updateCategories
    val excludedPreference = if (isAnime) libraryPreferences.animeUpdateCategoriesExclude else libraryPreferences.updateCategoriesExclude
    val included by includedPreference.collectAsState()
    val excluded by excludedPreference.collectAsState()
    var showCategoriesDialog by rememberSaveable(isAnime) { mutableStateOf(false) }

    if (showCategoriesDialog) {
        TriStateListDialog(
            title = stringResource(if (isAnime) AYMR.strings.anime_categories else AYMR.strings.manga_categories),
            message = stringResource(if (isAnime) AYMR.strings.pref_anime_library_update_categories_details else AYMR.strings.pref_manga_library_update_categories_details),
            items = categories,
            initialChecked = included.mapNotNull { id -> categories.find { it.id.toString() == id } },
            initialInversed = excluded.mapNotNull { id -> categories.find { it.id.toString() == id } },
            itemLabel = { it.visualName },
            onDismissRequest = { showCategoriesDialog = false },
            onValueChanged = { newIncluded, newExcluded ->
                includedPreference.set(newIncluded.map { it.id.toString() }.toSet())
                excludedPreference.set(newExcluded.map { it.id.toString() }.toSet())
                showCategoriesDialog = false
            },
        )
    }

    PreferenceItem(
        item = Preference.PreferenceItem.TextPreference(
            title = stringResource(if (isAnime) AYMR.strings.anime_categories else AYMR.strings.manga_categories),
            subtitle = getCategoriesLabel(categories, included, excluded),
            widget = { SettingsDisclosureChevron() },
            onClick = { showCategoriesDialog = true },
        ),
        highlightKey = null,
    )

    PreferenceItem(
        item = Preference.PreferenceItem.SwitchPreference(
            preference = libraryPreferences.categorizedDisplaySettings,
            title = stringResource(MR.strings.categorized_display_settings),
            onValueChanged = { enabled ->
                if (!enabled) context.appGraph.resetMangaCategoryFlags.await()
                true
            },
        ),
        highlightKey = null,
    )
    PreferenceItem(
        item = Preference.PreferenceItem.SwitchPreference(
            preference = libraryPreferences.hideHiddenCategoriesSettings.inverted(),
            title = stringResource(TLMR.strings.pref_show_hidden_categories),
        ),
        highlightKey = null,
    )
}

/** Trailing chevron for clickable rows that open a dialog or a picker. */
@Composable
private fun SettingsDisclosureChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
