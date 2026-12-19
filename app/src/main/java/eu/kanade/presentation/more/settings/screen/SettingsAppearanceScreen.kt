package eu.kanade.presentation.more.settings.screen

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.ActivityCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.materialkolor.PaletteStyle
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import tachiyomi.presentation.core.design.AppearanceStyle
import eu.kanade.domain.ui.model.NavPillDensity
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.setAppCompatDelegateThemeMode
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.appearance.AppCustomThemeColorPickerScreen
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguageScreen
import eu.kanade.presentation.more.settings.widget.AppThemeModePreferenceWidget
import eu.kanade.presentation.more.settings.widget.AppThemePreferenceWidget
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import kotlin.time.Clock

object SettingsAppearanceScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_appearance

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }

        return listOf(
            getThemeGroup(uiPreferences = uiPreferences),
            // KMK -->
            getAnimeInfoThemeGroup(uiPreferences = uiPreferences),
            // KMK <--
            getDisplayGroup(uiPreferences = uiPreferences),
            // SY -->
            getNavbarGroup(uiPreferences = uiPreferences),
            getForkGroup(uiPreferences = uiPreferences),
            // SY <--
        )
    }

    @Composable
    @Suppress("SpreadOperator")
    private fun getThemeGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val amoledPref = uiPreferences.themeDarkAmoled
        val amoled by amoledPref.collectAsState()
        val appearanceStyle by uiPreferences.appearanceStyle.collectAsState()
        val blurIntensity by uiPreferences.appearanceBlurIntensity.collectAsState()

        val blurPreferenceItem = if (
            appearanceStyle == AppearanceStyle.FROSTED_GLASS || appearanceStyle == AppearanceStyle.LIQUID_GLASS
        ) {
            listOf(
                Preference.PreferenceItem.SliderPreference(
                    value = blurIntensity,
                    title = "Blur intensity",
                    valueRange = 0..32,
                    steps = 31,
                    subtitle = "$blurIntensity dp",
                    onValueChanged = {
                        uiPreferences.appearanceBlurIntensity.set(it)
                        true
                    },
                ),
            )
        } else {
            emptyList()
        }

        val customPreferenceItem = if (appTheme == AppTheme.CUSTOM) {
            listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_custom_color),
                    subtitle = stringResource(TLMR.strings.custom_color_description),
                    onClick = { navigator.push(AppCustomThemeColorPickerScreen()) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.customThemeStyle,
                    entries = paletteStyleEntries(),
                    title = stringResource(TLMR.strings.pref_custom_theme_style),
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
            )
        } else {
            emptyList()
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_theme),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceStyle,
                    entries = AppearanceStyle.entries.associateWith { it.label },
                    title = "Global material style",
                    subtitle = "Applies to shared glass surfaces across the app.",
                ),
                *blurPreferenceItem.toTypedArray(),
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_app_theme),
                ) {
                    Column {
                        LiveThemePreviewCard(amoled = amoled)

                        AppThemeModePreferenceWidget(
                            value = themeMode,
                            onItemClick = {
                                themeModePref.set(it)
                                setAppCompatDelegateThemeMode(it)
                            },
                        )

                        AppThemePreferenceWidget(
                            value = appTheme,
                            amoled = amoled,
                            onItemClick = { appThemePref.set(it) },
                        )
                    }
                },
                *customPreferenceItem.toTypedArray(),
                Preference.PreferenceItem.SwitchPreference(
                    preference = amoledPref,
                    title = stringResource(MR.strings.pref_dark_theme_pure_black),
                    enabled = themeMode != ThemeMode.LIGHT,
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
            ),
        )
    }

    // KMK -->
    @Composable
    private fun LiveThemePreviewCard(amoled: Boolean) {
        val primary = MaterialTheme.colorScheme.primary
        val surfaceBg = if (amoled) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
        Surface(
            shape = DS.radiusBento,
            color = surfaceBg,
            tonalElevation = if (amoled) DS.elevationNone else DS.elevationSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
        ) {
            Column(
                modifier = Modifier.padding(DS.Spacing.md),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = DS.Size.controlStandard, height = DS.Size.toolbar)
                        .clip(DS.radiusMedium)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Surface(
                        shape = DS.radiusPill,
                        color = primary,
                        modifier = Modifier.padding(DS.Spacing.xs),
                    ) {
                        Text(
                            text = "EP 12",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.xxs),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                ) {
                    Text(
                        text = "Live Theme Preview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { 0.68f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(DS.strokeThick)
                            .clip(DS.radiusPill),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                        gapSize = DS.Spacing.none,
                        drawStopIndicator = {},
                    )
                }
                Surface(
                    shape = DS.radiusPill,
                    color = primary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(DS.Size.iconSmall),
                        )
                        Text(
                            text = "Resume",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            Surface(
                shape = DS.radiusPill,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                Surface(
                    shape = DS.radiusPill,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(DS.strokeHairline, primary.copy(alpha = 0.3f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(DS.Size.iconSmall),
                        )
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.CollectionsBookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(DS.Size.iconSmall),
                )
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(DS.Size.iconSmall),
                )
                }
            }
        }
    }
    }

    @Composable
    private fun paletteStyleEntries(): Map<PaletteStyle, String> {
        return mapOf(
            PaletteStyle.TonalSpot to stringResource(TLMR.strings.pref_theme_cover_based_style_tonalspot),
            PaletteStyle.Neutral to stringResource(TLMR.strings.pref_theme_cover_based_style_neutral),
            PaletteStyle.Vibrant to stringResource(TLMR.strings.pref_theme_cover_based_style_vibrant),
            PaletteStyle.Expressive to stringResource(TLMR.strings.pref_theme_cover_based_style_expressive),
            PaletteStyle.Rainbow to stringResource(TLMR.strings.pref_theme_cover_based_style_rainbow),
            PaletteStyle.FruitSalad to stringResource(TLMR.strings.pref_theme_cover_based_style_fruitsalad),
            PaletteStyle.Monochrome to stringResource(TLMR.strings.pref_theme_cover_based_style_monochrome),
            PaletteStyle.Fidelity to stringResource(TLMR.strings.pref_theme_cover_based_style_fidelity),
            PaletteStyle.Content to stringResource(TLMR.strings.pref_theme_cover_based_style_content),
        )
    }

    @Composable
    private fun getAnimeInfoThemeGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val themeCoverBased by uiPreferences.themeCoverBased.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_anime_info),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.themeCoverBased,
                    title = stringResource(TLMR.strings.pref_theme_cover_based),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.themeCoverBasedStyle,
                    entries = paletteStyleEntries(),
                    title = stringResource(TLMR.strings.pref_theme_cover_based_style),
                    enabled = themeCoverBased,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.usePanoramaCoverMangaInfo,
                    title = stringResource(TLMR.strings.pref_panorama_cover),
                    subtitle = stringResource(TLMR.strings.pref_panorama_cover_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.topAlignCover,
                    title = stringResource(TLMR.strings.pref_top_align_cover),
                    subtitle = stringResource(TLMR.strings.pref_top_align_cover_summary),
                ),
            ),
        )
    }
    // KMK <--

    @Composable
    private fun getDisplayGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val now = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime() }

        val dateFormat by uiPreferences.dateFormat.collectAsState()
        val formattedNow = remember(dateFormat) {
            UiPreferences.dateFormat(dateFormat).format(now)
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_display),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pref_app_language),
                    onClick = { navigator.push(AppLanguageScreen()) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.tabletUiMode,
                    entries = TabletUiMode.entries
                        .associateWith { stringResource(it.titleRes) },
                    title = stringResource(MR.strings.pref_tablet_ui_mode),
                    onValueChanged = {
                        context.toast(MR.strings.requires_app_restart)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.startScreen,
                    entries = StartScreen.entries
                        .associateWith { it.titleRes?.let { res -> stringResource(res) } ?: it.fallbackTitle }
                        .toMap(),
                    title = stringResource(AYMR.strings.pref_start_screen),
                    onValueChanged = {
                        context.toast(MR.strings.requires_app_restart)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.navStyle,
                    entries = NavStyle.entries
                        .associateWith { stringResource(it.titleRes) }
                        .toMap(),
                    title = stringResource(MR.strings.pref_navigation_style),
                    onValueChanged = { true },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showHomeTab,
                    title = stringResource(MR.strings.pref_show_home_tab),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.dateFormat,
                    entries = DateFormats
                        .associateWith {
                            val formattedDate = UiPreferences.dateFormat(it).format(now)
                            "${it.ifEmpty { stringResource(MR.strings.label_default) }} ($formattedDate)"
                        },
                    title = stringResource(MR.strings.pref_date_format),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.relativeTime,
                    title = stringResource(MR.strings.pref_relative_format),
                    subtitle = stringResource(
                        MR.strings.pref_relative_format_summary,
                        stringResource(MR.strings.relative_time_today),
                        formattedNow,
                    ),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showEpisodeTimestamps,
                    title = stringResource(TLMR.strings.pref_show_episode_timestamp),
                    subtitle = stringResource(TLMR.strings.pref_show_episode_timestamp_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showChapterTimestamps,
                    title = stringResource(TLMR.strings.pref_show_chapter_timestamp),
                    subtitle = stringResource(TLMR.strings.pref_show_chapter_timestamp_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.imagesInDescription,
                    title = stringResource(MR.strings.pref_display_images_description),
                ),
            ),
        )
    }

    // SY -->
    @Composable
    fun getForkGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
//        val previewsRowCount by uiPreferences.previewsRowCount().collectAsState()
        // KMK -->
        val context = LocalContext.current
        val sourcePreferences = remember { context.appGraph.sourcePreferences }
        val relatedAnimes by sourcePreferences.relatedAnimes.collectAsState()
        val relatedMangasInOverflow by uiPreferences.expandRelatedAnimes.collectAsState()
        val showCast by uiPreferences.showCast.collectAsState()
        // KMK <--

        return Preference.PreferenceGroup(
            stringResource(TLMR.strings.pref_category_fork),
            preferenceItems = listOf(
                // KMK -->
//                Preference.PreferenceItem.SwitchPreference(
//                    pref = uiPreferences.usePanoramaCoverFlow(),
//                    title = stringResource(KMR.strings.pref_panorama_cover_flow),
//                    subtitle = stringResource(KMR.strings.pref_panorama_cover_flow_summary),
//                ),
                // KMK <--
//                Preference.PreferenceItem.SwitchPreference(
//                    pref = uiPreferences.expandFilters,
//                    title = stringResource(SYMR.strings.toggle_expand_search_filters),
//                ),
//                // KMK -->
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.expandRelatedAnimes,
                    title = stringResource(TLMR.strings.pref_expand_related_animes),
                    subtitle = stringResource(TLMR.strings.pref_expand_related_animes_summary),
                    enabled = relatedAnimes,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.relatedAnimesInOverflow,
                    enabled = !relatedMangasInOverflow,
                    title = stringResource(TLMR.strings.put_related_animes_in_overflow),
                    subtitle = stringResource(TLMR.strings.put_related_animes_in_overflow_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showHomeOnRelatedAnimes,
                    title = stringResource(TLMR.strings.pref_show_home_on_related_animes),
                    subtitle = stringResource(TLMR.strings.pref_show_home_on_related_animes_summary),
                    enabled = relatedAnimes,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showCast,
                    title = stringResource(TLMR.strings.pref_show_cast),
                    subtitle = stringResource(TLMR.strings.pref_show_cast_summary),
                ),
                // KMK <--
//                Preference.PreferenceItem.SwitchPreference(
//                    pref = uiPreferences.recommendsInOverflow(),
//                    title = stringResource(SYMR.strings.put_recommends_in_overflow),
//                    subtitle = stringResource(SYMR.strings.put_recommends_in_overflow_summary),
//                ),
//                Preference.PreferenceItem.SwitchPreference(
//                    pref = uiPreferences.mergeInOverflow(),
//                    title = stringResource(SYMR.strings.put_merge_in_overflow),
//                    subtitle = stringResource(SYMR.strings.put_merge_in_overflow_summary),
//                ),
//                Preference.PreferenceItem.SliderPreference(
//                    value = previewsRowCount,
//                    title = stringResource(SYMR.strings.pref_previews_row_count),
//                    subtitle = if (previewsRowCount > 0) {
//                        pluralStringResource(
//                            SYMR.plurals.row_count,
//                            previewsRowCount,
//                            previewsRowCount,
//                        )
//                    } else {
//                        stringResource(MR.strings.disabled)
//                    },
//                    min = 0,
//                    max = 10,
//                    onValueChanged = {
//                        uiPreferences.previewsRowCount().set(it)
//                        true
//                    },
//                ),
            ),
        )
    }

    @Composable
    fun getNavbarGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        val navBarStyle by uiPreferences.navBarStyle.collectAsState()
        return Preference.PreferenceGroup(
            stringResource(TLMR.strings.pref_category_navbar),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavAnime,
                    title = "Show Anime library button",
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavManga,
                    title = "Show Manga library button",
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavUpdates,
                    title = stringResource(TLMR.strings.pref_hide_updates_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavHistory,
                    title = stringResource(TLMR.strings.pref_hide_history_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavDiscover,
                    title = "Show Tracking/Discover button",
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavBrowse,
                    title = "Show Browse button",
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.bottomBarLabels,
                    title = stringResource(TLMR.strings.pref_show_bottom_bar_labels),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.navBarStyle,
                    entries = eu.kanade.domain.ui.model.NavBarStyle.entries.associateWith { it.label },
                    title = "Navigation bar style",
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.navPillDensity,
                    entries = NavPillDensity.entries.associateWith { it.label },
                    title = "Floating pill density",
                    enabled = navBarStyle == eu.kanade.domain.ui.model.NavBarStyle.FLOATING_PILL,
                ),
            ),
        )
    }
// SY <--
}

private val DateFormats = listOf(
    "", // Default
    "MM/dd/yy",
    "dd/MM/yy",
    "yyyy-MM-dd",
    "dd MMM yyyy",
    "MMM dd, yyyy",
)
