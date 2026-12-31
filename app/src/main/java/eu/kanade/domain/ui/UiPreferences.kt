package eu.kanade.domain.ui

import com.materialkolor.PaletteStyle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.history.HistoryLayout
import eu.kanade.domain.ui.model.AppTheme
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.AppearanceGlassColorSource
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.domain.ui.model.IosMotionSpeed
import eu.kanade.domain.ui.model.TimeFormat
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.tachiyomi.util.system.DeviceUtil
import eu.kanade.tachiyomi.util.system.IosModeUserChoice
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt

@Inject
@SingleIn(AppScope::class)
class UiPreferences(
    preferenceStore: PreferenceStore,
) {

    val themeMode: Preference<ThemeMode> = preferenceStore.getEnum("pref_theme_mode_key", ThemeMode.SYSTEM)

    private val appearanceStyleStorage = preferenceStore.getString("appearance_style", AppearanceStyle.FROSTED_GLASS.name)

    init {
        if (appearanceStyleStorage.get() == "LIQUID_GLASS") {
            appearanceStyleStorage.set(AppearanceStyle.FROSTED_GLASS.name)
        }
        val liquidGlassMigration = preferenceStore.getBoolean("appearance_liquid_glass_default_v1", false)
        if (!liquidGlassMigration.get()) {
            if (appearanceStyleStorage.get() == AppearanceStyle.STANDARD.name) {
                appearanceStyleStorage.set(AppearanceStyle.FROSTED_GLASS.name)
            }
            val oldBlurIntensity = preferenceStore.getInt("appearance_blur_intensity", 16)
            if (oldBlurIntensity.get() == 16) {
                oldBlurIntensity.set(24)
            }
            val oldTintAlpha = preferenceStore.getFloat("pref_blur_tint_alpha", 0.88f)
            if (oldTintAlpha.get() == 0.88f) {
                oldTintAlpha.set(0.62f)
            }
            liquidGlassMigration.set(true)
        }

        val categoryTintMigration = preferenceStore.getBoolean("appearance_category_tint_alpha_v1", false)
        if (!categoryTintMigration.get()) {
            val currentTintAlpha = preferenceStore.getFloat("pref_blur_tint_alpha", 0.62f).get()
            preferenceStore.getFloat("pref_blur_tint_alpha_nav", 0.62f).set(currentTintAlpha)
            preferenceStore.getFloat("pref_blur_tint_alpha_topbar", 0.62f).set(currentTintAlpha)
            preferenceStore.getFloat("pref_blur_tint_alpha_cards", 0.62f).set(currentTintAlpha)
            preferenceStore.getFloat("pref_blur_tint_alpha_controls", 0.62f).set(currentTintAlpha)
            categoryTintMigration.set(true)
        }
    }
    /** Global shared-component surface treatment. */
    val appearanceStyle: Preference<AppearanceStyle> =
        preferenceStore.getEnum("appearance_style", AppearanceStyle.FROSTED_GLASS)

    val appearanceBlurIntensity: Preference<Int> = preferenceStore.getInt("appearance_blur_intensity", 24)
    val blurQuality: Preference<AppearanceBlurQuality> = preferenceStore.getEnum("pref_blur_quality", AppearanceBlurQuality.AUTO)
    val blurTintAlpha: Preference<Float> = preferenceStore.getFloat("pref_blur_tint_alpha", 0.62f)
    val blurTintAlphaNavigation: Preference<Float> = preferenceStore.getFloat("pref_blur_tint_alpha_nav", 0.62f)
    val blurTintAlphaTopBar: Preference<Float> = preferenceStore.getFloat("pref_blur_tint_alpha_topbar", 0.62f)
    val blurTintAlphaCards: Preference<Float> = preferenceStore.getFloat("pref_blur_tint_alpha_cards", 0.62f)
    val blurTintAlphaControls: Preference<Float> = preferenceStore.getFloat("pref_blur_tint_alpha_controls", 0.62f)
    val appearanceGlassColorSource: Preference<AppearanceGlassColorSource> =
        preferenceStore.getEnum("appearance_glass_color_source", AppearanceGlassColorSource.AUTO)
    val blurApplyNavigation: Preference<Boolean> = preferenceStore.getBoolean("pref_blur_apply_nav", true)
    val blurApplyTopBar: Preference<Boolean> = preferenceStore.getBoolean("pref_blur_apply_topbar", true)
    val blurApplyCards: Preference<Boolean> = preferenceStore.getBoolean("pref_blur_apply_cards", true)
    val blurApplyControls: Preference<Boolean> = preferenceStore.getBoolean("pref_blur_apply_controls", true)

    // iOS Mode: fluid motion and liquid glass system.
    // AUTO resolves to ON only on capability Tier 2 devices; ON/OFF are explicit user choices.
    val iosModeChoice: Preference<IosModeUserChoice> =
        preferenceStore.getEnum("pref_ios_mode_choice", IosModeUserChoice.AUTO)
    val iosMotion: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_motion", true)
    val iosGlass: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_glass", true)
    val iosHaptics: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_haptics", true)
    val iosSharedElements: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_shared_elements", true)
    val iosHeaderCollapse: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_header_collapse", true)
    val iosStaggerEntrances: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_stagger_entrances", true)
    val iosParallax: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_parallax", true)
    val iosMotionSpeed: Preference<IosMotionSpeed> =
        preferenceStore.getEnum("pref_ios_motion_speed", IosMotionSpeed.NORMAL)
    val iosForceEnable: Preference<Boolean> = preferenceStore.getBoolean("pref_ios_force_enable", false)

    val appTheme: Preference<AppTheme> = preferenceStore.getEnum(
        "pref_app_theme",
        if (DeviceUtil.isDynamicColorAvailable) {
            AppTheme.MONET
        } else {
            AppTheme.DEFAULT
        },
    )

    val colorTheme: Preference<Int> = preferenceStore.getInt("pref_color_theme", 0)

    val themeDarkAmoled: Preference<Boolean> = preferenceStore.getBoolean("pref_theme_dark_amoled_key", false)
    val imagesInDescription: Preference<Boolean> = preferenceStore.getBoolean("pref_render_images_description", true)

    val relativeTime: Preference<Boolean> = preferenceStore.getBoolean("relative_time_v2", true)

    val dateFormat: Preference<String> = preferenceStore.getString("app_date_format", "")

    val timeFormat: Preference<TimeFormat> = preferenceStore.getEnum("app_time_format", TimeFormat.FOLLOW_LANGUAGE)

    val showEpisodeTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_episode_release_timestamp", true)

    val showChapterTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_chapter_release_timestamp", true)

    val tabletUiMode: Preference<TabletUiMode> = preferenceStore.getEnum("tablet_ui_mode", TabletUiMode.AUTOMATIC)

    val startScreen: Preference<StartScreen> = preferenceStore.getEnum("start_screen", StartScreen.HOME)

    val navStyle: Preference<NavStyle> = preferenceStore.getEnum("bottom_rail_nav_style", NavStyle.MOVE_HISTORY_TO_MORE)

    // SY -->
    val showNavAnime: Preference<Boolean> = preferenceStore.getBoolean("pref_show_anime_button", true)
    val showNavManga: Preference<Boolean> = preferenceStore.getBoolean("pref_show_manga_button", true)
    val showNavUpdates: Preference<Boolean> = preferenceStore.getBoolean("pref_show_updates_button", true)
    val showNavHistory: Preference<Boolean> = preferenceStore.getBoolean("pref_show_history_button", false)
    val showNavDiscover: Preference<Boolean> = preferenceStore.getBoolean("pref_show_discover_button", true)
    val showNavBrowse: Preference<Boolean> = preferenceStore.getBoolean("pref_show_browse_button", true)
    val showHomeTab: Preference<Boolean> = preferenceStore.getBoolean("pref_show_home_tab", false)
    val bottomBarLabels: Preference<Boolean> = preferenceStore.getBoolean("pref_show_bottom_bar_labels", true)
    val navBarStyle: Preference<eu.kanade.domain.ui.model.NavBarStyle> = preferenceStore.getEnum(
        "pref_nav_bar_style",
        eu.kanade.domain.ui.model.NavBarStyle.STANDARD,
    )
    val navPillStyle: Preference<eu.kanade.domain.ui.model.NavPillStyle> = preferenceStore.getEnum(
        "pref_nav_pill_style",
        eu.kanade.domain.ui.model.NavPillStyle.EXPANDING_PILL,
    )
    val lastUsedTabName: Preference<String> = preferenceStore.getString("pref_last_used_tab", "")
    val hideFeedTab: Preference<Boolean> = preferenceStore.getBoolean("hide_latest_tab", false)
    val feedTabInFront: Preference<Boolean> = preferenceStore.getBoolean("latest_tab_position", false)
    val expandFilters: Preference<Boolean> = preferenceStore.getBoolean("eh_expand_filters", false)
    val useNewSourceNavigation: Preference<Boolean> = preferenceStore.getBoolean("use_new_source_navigation", true)

    val homeMediaFilter: Preference<Int> = preferenceStore.getInt("home_media_filter", 0)
    val homeAutoScrollHero: Preference<Boolean> = preferenceStore.getBoolean("home_auto_scroll_hero", true)
    val homeHeroSource: Preference<Int> = preferenceStore.getInt("home_hero_source", 0)
    val homeItemsPerSection: Preference<Int> = preferenceStore.getInt("home_items_per_section", 12)
    val homeHideCompleted: Preference<Boolean> = preferenceStore.getBoolean("home_hide_completed", false)
    val homeEnableTmdb: Preference<Boolean> = preferenceStore.getBoolean("home_enable_tmdb", true)
    val homeEnableAnilist: Preference<Boolean> = preferenceStore.getBoolean("home_enable_anilist", true)

    /** Newline-ordered recent global-search queries, most recent first (max 10). */
    val recentAnimeSearches: Preference<String> = preferenceStore.getString("recent_anime_searches", "")
    val recentMangaSearches: Preference<String> = preferenceStore.getString("recent_manga_searches", "")

    /** History list ordering: 0 = newest first, 1 = oldest first, 2 = title A–Z. */
    val historySortMode: Preference<Int> = preferenceStore.getInt("history_sort_mode", 0)
    val historyHideCompleted: Preference<Boolean> = preferenceStore.getBoolean("history_hide_completed", false)
    val historyRelativeDates: Preference<Boolean> = preferenceStore.getBoolean("history_relative_dates", true)
    /** 0 = day, 1 = week, 2 = month. */
    val historyGroupingMode: Preference<Int> = preferenceStore.getInt("history_grouping_mode", 0)
    val animeHistoryCollapsedGroups: Preference<String> = preferenceStore.getString("anime_history_collapsed_groups", "")
    val mangaHistoryCollapsedGroups: Preference<String> = preferenceStore.getString("manga_history_collapsed_groups", "")

    val historySwipeGesturesEnabled: Preference<Boolean> = preferenceStore.getBoolean("history_swipe_gestures_enabled", false)

    val historySwipeRightAction: Preference<HistorySwipeAction> = preferenceStore.getEnum(
        "history_swipe_right_action",
        HistorySwipeAction.DISABLED,
    )

    val historySwipeLeftAction: Preference<HistorySwipeAction> = preferenceStore.getEnum(
        "history_swipe_left_action",
        HistorySwipeAction.DISABLED,
    )

    val historyLayout: Preference<HistoryLayout> = preferenceStore.getEnum("history_layout", HistoryLayout.Detailed)

    val historyBlurAdultCovers: Preference<Boolean> = preferenceStore.getBoolean("history_blur_adult_covers", true)

    val homeShowFeatured: Preference<Boolean> = preferenceStore.getBoolean("home_show_featured", true)
    val homeShowContinue: Preference<Boolean> = preferenceStore.getBoolean("home_show_continue", true)
    val homeShowAiringToday: Preference<Boolean> = preferenceStore.getBoolean("home_show_airing_today", true)
    val homeShowBecauseYouWatched: Preference<Boolean> = preferenceStore.getBoolean(
        "home_show_because_you_watched",
        true,
    )
    val homeShowRecommended: Preference<Boolean> = preferenceStore.getBoolean("home_show_recommended", true)
    val homeShowPopularAnime: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_anime", true)
    val homeShowPopularManga: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_manga", true)
    val homeShowPopularMovies: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_movies", true)
    val homeShowPopularSeries: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_series", true)
    val homeSectionOrder: Preference<String> = preferenceStore.getString(
        "home_section_order",
        "featured,continue,airing_today,because_you_watched,recommended,popular_movies,popular_series,popular_anime,popular_manga",
    )

    // SY <--
    // KMK -->
    val expandRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("expand_related_animes", true)

    val relatedAnimesInOverflow: Preference<Boolean> = preferenceStore.getBoolean("related_animes_in_overflow", false)

    val showHomeOnRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("show_home_on_related_animes", true)

    val showCast: Preference<Boolean> = preferenceStore.getBoolean("show_cast", true)

    // KMK - Cover-based theme -->
    val customThemeStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_custom_theme_style_key", PaletteStyle.Fidelity)

    val themeCoverBased: Preference<Boolean> =
        preferenceStore.getBoolean("pref_theme_cover_based_key", true)

    val themeCoverBasedStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_theme_cover_based_style_key", PaletteStyle.Vibrant)

    val usePanoramaCoverMangaInfo: Preference<Boolean> =
        preferenceStore.getBoolean("use_panorama_cover_manga_info", false)

    val topAlignCover: Preference<Boolean> =
        preferenceStore.getBoolean("top_align_cover", false)
    // KMK <--

    companion object {
        fun dateFormat(format: String): DateTimeFormatter = when (format) {
            "" -> DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
            else -> DateTimeFormatter.ofPattern(format, Locale.getDefault())
        }

        fun timeFormat(timeFormat: TimeFormat, locale: Locale, is24HourSystem: Boolean): DateTimeFormatter {
            val use24Hours = when (timeFormat) {
                TimeFormat.FOLLOW_LANGUAGE -> {
                    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                }

                TimeFormat.FOLLOW_SYSTEM -> is24HourSystem

                TimeFormat.HOURS_24 -> true

                TimeFormat.HOURS_12 -> false
            }

            val skeleton = if (use24Hours) "Hm" else "hm"
            val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
            return try {
                DateTimeFormatter.ofPattern(pattern, locale)
            } catch (e: IllegalArgumentException) {
                val fallbackPattern = if (use24Hours) "HH:mm" else "h:mm a"
                DateTimeFormatter.ofPattern(fallbackPattern, locale)
            }
        }
    }
}

