package eu.kanade.presentation.more.settings.screen

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.materialkolor.PaletteStyle
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.AppearanceGlassColorSource
import eu.kanade.domain.ui.model.NavPillStyle
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.setAppCompatDelegateThemeMode
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.appearance.AppCustomThemeColorPickerScreen
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguageScreen
import eu.kanade.presentation.more.settings.screen.appearance.IosModeSettingsScreen
import eu.kanade.tachiyomi.util.system.IosCapability
import eu.kanade.tachiyomi.util.system.IosModeUserChoice
import tachiyomi.presentation.core.design.IosCapabilityTier
import eu.kanade.presentation.more.settings.widget.AppThemeModePreferenceWidget
import eu.kanade.presentation.more.settings.widget.AppThemePreferenceWidget
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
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
        val appearanceStylePref = uiPreferences.appearanceStyle
        val appearanceStyle by appearanceStylePref.collectAsState()
        val blurIntensity by uiPreferences.appearanceBlurIntensity.collectAsState()
        val blurTintAlpha by uiPreferences.blurTintAlpha.collectAsState()
        val blurTintAlphaNavigation by uiPreferences.blurTintAlphaNavigation.collectAsState()
        val blurTintAlphaTopBar by uiPreferences.blurTintAlphaTopBar.collectAsState()
        val blurTintAlphaCards by uiPreferences.blurTintAlphaCards.collectAsState()
        val blurTintAlphaControls by uiPreferences.blurTintAlphaControls.collectAsState()
        val appearanceGlassColorSource by uiPreferences.appearanceGlassColorSource.collectAsState()

        val iosChoice by uiPreferences.iosModeChoice.collectAsState()
        val iosForceEnable by uiPreferences.iosForceEnable.collectAsState()
        val detectedIosTier = remember(context) { IosCapability.detectTier(context) }
        val iosSystemMotionAllowed = remember(context) { IosCapability.areSystemAnimationsAllowed(context) }
        val iosEffectiveTier = if (iosForceEnable) IosCapabilityTier.TIER_2 else detectedIosTier
        val iosEnabled = when (iosChoice) {
            IosModeUserChoice.ON -> true
            IosModeUserChoice.OFF -> false
            IosModeUserChoice.AUTO -> iosEffectiveTier == IosCapabilityTier.TIER_2
        }
        val iosTierNoteRes = when {
            !iosSystemMotionAllowed -> MR.strings.pref_ios_mode_reduced_motion
            iosEffectiveTier == IosCapabilityTier.TIER_2 -> MR.strings.pref_ios_mode_tier_2
            iosEffectiveTier == IosCapabilityTier.TIER_1 -> MR.strings.pref_ios_mode_tier_1
            else -> MR.strings.pref_ios_mode_tier_0
        }

        val blurPreferenceItem = if (appearanceStyle == AppearanceStyle.FROSTED_GLASS) {
            listOf(
                Preference.PreferenceItem.SliderPreference(
                    value = blurIntensity,
                    title = stringResource(MR.strings.pref_blur_intensity),
                    valueRange = 0..48,
                    steps = 47,
                    subtitle = "$blurIntensity dp",
                    onValueChanged = {
                        uiPreferences.appearanceBlurIntensity.set(it)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.blurQuality,
                    entries = mapOf(
                        AppearanceBlurQuality.AUTO to stringResource(MR.strings.pref_blur_quality_auto),
                        AppearanceBlurQuality.PERFORMANCE to stringResource(MR.strings.pref_blur_quality_performance),
                        AppearanceBlurQuality.QUALITY to stringResource(MR.strings.pref_blur_quality_quality),
                    ),
                    title = stringResource(MR.strings.pref_blur_quality),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.appearanceGlassColorSource,
                    entries = mapOf(
                        AppearanceGlassColorSource.AUTO to stringResource(MR.strings.pref_glass_color_auto),
                        AppearanceGlassColorSource.PRIMARY to stringResource(MR.strings.pref_glass_color_primary),
                        AppearanceGlassColorSource.SECONDARY to stringResource(MR.strings.pref_glass_color_secondary),
                        AppearanceGlassColorSource.TERTIARY to stringResource(MR.strings.pref_glass_color_tertiary),
                        AppearanceGlassColorSource.SURFACE to stringResource(MR.strings.pref_glass_color_surface),
                        AppearanceGlassColorSource.ACCENT to stringResource(MR.strings.pref_glass_color_accent),
                    ),
                    title = stringResource(MR.strings.pref_glass_color_source),
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (blurTintAlphaNavigation * 100).toInt(),
                    title = stringResource(MR.strings.pref_blur_tint_alpha_nav),
                    valueRange = 0..100,
                    steps = 99,
                    subtitle = "${(blurTintAlphaNavigation * 100).toInt()}%",
                    onValueChanged = {
                        uiPreferences.blurTintAlphaNavigation.set(it / 100f)
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (blurTintAlphaTopBar * 100).toInt(),
                    title = stringResource(MR.strings.pref_blur_tint_alpha_topbar),
                    valueRange = 0..100,
                    steps = 99,
                    subtitle = "${(blurTintAlphaTopBar * 100).toInt()}%",
                    onValueChanged = {
                        uiPreferences.blurTintAlphaTopBar.set(it / 100f)
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (blurTintAlphaCards * 100).toInt(),
                    title = stringResource(MR.strings.pref_blur_tint_alpha_cards),
                    valueRange = 0..100,
                    steps = 99,
                    subtitle = "${(blurTintAlphaCards * 100).toInt()}%",
                    onValueChanged = {
                        uiPreferences.blurTintAlphaCards.set(it / 100f)
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (blurTintAlphaControls * 100).toInt(),
                    title = stringResource(MR.strings.pref_blur_tint_alpha_controls),
                    valueRange = 0..100,
                    steps = 99,
                    subtitle = "${(blurTintAlphaControls * 100).toInt()}%",
                    onValueChanged = {
                        uiPreferences.blurTintAlphaControls.set(it / 100f)
                        true
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(preference = uiPreferences.blurApplyTopBar, title = stringResource(MR.strings.pref_blur_apply_topbar)),
                Preference.PreferenceItem.SwitchPreference(preference = uiPreferences.blurApplyCards, title = stringResource(MR.strings.pref_blur_apply_cards)),
                Preference.PreferenceItem.SwitchPreference(preference = uiPreferences.blurApplyControls, title = stringResource(MR.strings.pref_blur_apply_controls)),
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
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_ios_mode),
                ) {
                    SwitchPreferenceWidget(
                        title = stringResource(MR.strings.pref_ios_mode),
                        subtitle = stringResource(MR.strings.pref_ios_mode_summary) + "\n" +
                            stringResource(iosTierNoteRes),
                        checked = iosEnabled,
                        onCheckedChanged = { enabled ->
                            uiPreferences.iosModeChoice.set(
                                if (enabled) IosModeUserChoice.ON else IosModeUserChoice.OFF,
                            )
                        },
                    )
                },
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pref_ios_mode_advanced),
                    subtitle = stringResource(MR.strings.pref_ios_mode_advanced_summary),
                    onClick = { navigator.push(IosModeSettingsScreen) },
                ),
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_frost_glass),
                ) {
                    SwitchPreferenceWidget(
                        title = stringResource(MR.strings.pref_frost_glass),
                        checked = appearanceStyle == AppearanceStyle.FROSTED_GLASS,
                        onCheckedChanged = { enabled ->
                            appearanceStylePref.set(
                                if (enabled) AppearanceStyle.FROSTED_GLASS else AppearanceStyle.STANDARD,
                            )
                        },
                    )
                },
                *blurPreferenceItem.toTypedArray(),
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_app_theme),
                ) {
                    Column {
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
                Preference.PreferenceItem.SwitchPreference(preference = uiPreferences.blurApplyNavigation, title = stringResource(MR.strings.pref_blur_apply_nav)),
            ),
        )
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
                    preference = uiPreferences.navPillStyle,
                    entries = NavPillStyle.entries.associateWith { it.label },
                    title = "Floating pill style",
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
