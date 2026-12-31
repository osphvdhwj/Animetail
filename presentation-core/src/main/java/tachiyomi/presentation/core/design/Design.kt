package tachiyomi.presentation.core.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * App-wide material treatment. Kept in presentation-core so shared components can
 * react without depending on the application module.
 */
enum class AppearanceStyle {
    STANDARD,
    FROSTED_GLASS,
}

enum class AppearanceBlurQuality { AUTO, PERFORMANCE, QUALITY }
enum class AppearanceSurfaceCategory { NAVIGATION, TOP_BAR, CARD, CONTROL }

enum class AppearanceGlassColorSource { AUTO, PRIMARY, SECONDARY, TERTIARY, SURFACE, ACCENT }

/**
 * Optional category override for a component subtree. Top bars provide TOP_BAR so every
 * floating control inside them (media switcher, icon buttons, search field) uses the same
 * top-bar blur setting.
 */
val LocalAppearanceSurfaceCategory = staticCompositionLocalOf<AppearanceSurfaceCategory?> { null }

/**
 * True inside a header backdrop that already applies backdrop blur. Child glass surfaces then
 * skip their own blur pass so the same content is not blurred several times.
 */
val LocalAppearanceBackdropBlur = staticCompositionLocalOf { false }

/** Composition-scoped appearance contract consumed by shared presentation components. */
val LocalAppearanceStyle = staticCompositionLocalOf { AppearanceStyle.STANDARD }

/**
 * Extra bottom clearance added to scrollable tab content when a floating navigation
 * bar overlays the content instead of taking its own layout space.
 */
val LocalNavigationBarOverlayClearance = compositionLocalOf { 0.dp }

/** Shared Haze source used by glass surfaces throughout the main Compose window. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** Backdrop blur radius in dp; zero disables blur while retaining frosted surface translucency. */
val LocalAppearanceBlurIntensity = staticCompositionLocalOf { 24 }
val LocalAppearanceBlurQuality = staticCompositionLocalOf { AppearanceBlurQuality.AUTO }
val LocalAppearanceBlurTintAlpha = staticCompositionLocalOf { 0.62f }
val LocalAppearanceGlassColorSource = staticCompositionLocalOf { AppearanceGlassColorSource.AUTO }
val LocalAppearanceBlurTintAlphaNavigation = staticCompositionLocalOf { 0.62f }
val LocalAppearanceBlurTintAlphaTopBar = staticCompositionLocalOf { 0.62f }
val LocalAppearanceBlurTintAlphaCards = staticCompositionLocalOf { 0.62f }
val LocalAppearanceBlurTintAlphaControls = staticCompositionLocalOf { 0.62f }
val LocalAppearanceBlurApplyNavigation = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyTopBar = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyCards = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyControls = staticCompositionLocalOf { true }

/**
 * Core Animetail design language, shared across `presentation-core` and `:app`.
 *
 * Layered on Material 3 Expressive (M3E), semantic flat surfaces, and shared spring motion.
 */
object DS {
    /** Canonical spacing scale. Prefer these values over page-local dp literals. */
    object Spacing {
        val none = 0.dp
        val xxs = 2.dp
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 20.dp
        val xxl = 24.dp
        val xxxl = 32.dp
        val section = 24.dp
        val screenHorizontal = 16.dp
        val screenVertical = 16.dp
        val topBarStartInset = 8.dp
        val topBarEndInset = 4.dp
        val categoryPillRowInset = 12.dp
        val categoryPillRowTopGap = 12.dp
        val listItemVertical = 10.dp
        val compactItemVertical = 8.dp
        val tight = 2.dp
        val compact = 6.dp
        val inline = 4.dp
        val pillHorizontal = 8.dp
        val pillVertical = 2.dp
        val settingsItemHorizontal = 24.dp
        val settingsItemVertical = 10.dp
        val preferenceHorizontal = 16.dp
        val preferenceVertical = 16.dp
        val preferenceIconGap = 8.dp
        val preferenceGroupTop = 14.dp
        val preferenceGroupBottom = 8.dp
        val logoHeaderPadding = 32.dp
        val logoHeaderPaddingLarge = 56.dp
        val segmentedInset = 2.dp
        val segmentedHorizontal = 8.dp
        val segmentedVertical = 3.dp
        val switcherTabsGap = 12.dp
        val navigationBarHorizontal = 16.dp
        val navigationBarVertical = 10.dp
        val navigationContentHorizontal = 6.dp
        val navigationContentVertical = 4.dp
        val navigationItemCompactHorizontal = 9.dp
        val navigationItemCompactExpandedHorizontal = 11.dp
        val navigationItemIconOnlyHorizontal = 12.dp
        val navigationItemStandardHorizontal = 11.dp
        val navigationItemStandardExpandedHorizontal = 14.dp
        val navigationLabelGap = 6.dp
        val fabActionGap = 12.dp
        val fabLabelGap = 10.dp
        val categoryHeaderContentInset = 28.dp
        val browsePortalGap = 10.dp
        val browseHeroHorizontal = 14.dp
        val browseEmptyContentGap = 14.dp
        val browseEmptyCardInset = 24.dp
        val browseEmptyContentInset = 28.dp
        val fabActionInset = 4.dp
        val fabLabelHorizontal = 12.dp
        val fabLabelVertical = 6.dp
        val tabScrollableEdge = 13.dp
        val dialogHorizontal = 24.dp
        val dialogVertical = 8.dp
        val dialogIconBottom = 16.dp
        val dialogTitleBottom = 16.dp
        val dialogTextBottom = 24.dp
        val badgeHorizontal = 3.dp
        val badgeVertical = 1.dp
        val sheetHandleTop = 10.dp
        val sheetHandleBottom = 6.dp
        val actionButtonHorizontal = 16.dp
        val actionButtonVertical = 8.dp
        val playerControlGap = 4.dp
        val playerHudHorizontal = 14.dp
        val playerHudVertical = 16.dp
        val libraryGridInset = 8.dp
        val libraryListInset = 8.dp
        val libraryListHorizontal = 16.dp
        val libraryListVertical = 3.dp
        val libraryBadgeInset = 4.dp
        val libraryContinueGridInset = 6.dp
        val libraryContinueListGap = 8.dp
        val updatesBottomClearance = 16.dp
        val updatesRowHorizontal = 16.dp
        val updatesCoverVertical = 6.dp
        val updatesIndicatorGap = 4.dp
        val updatesMetadataGap = 2.dp
        val updatesSummaryHorizontal = 16.dp
        val updatesSummaryTop = 8.dp
        val updatesSummaryBottom = 16.dp
        val skipPillHorizontal = 16.dp
        val skipPillVertical = 10.dp
        val skipPillIconGap = 10.dp
        val skipPillTrailingGap = 6.dp
        val categoryChipVertical = 5.dp
        val historyCompactVerticalInset = 1.dp
        val historyMetadataCompactGap = 3.dp
        val historyMetadataGap = 5.dp
        val paceCardSectionGap = 14.dp
        val paceCardHeaderGap = 10.dp
        val statsCardHeaderGap = 10.dp
        val statsCardSectionGap = 14.dp
        val statsHeroVerticalInset = 28.dp
        val episodeDownloadInset = 10.dp
    }

    /** Canonical component dimensions and touch-target sizes. */
    object Size {
        val iconSmall = 16.dp
        val iconMedium = 20.dp
        val iconLarge = 24.dp
        val controlCompact = 32.dp
        val controlStandard = 40.dp
        val controlLarge = 48.dp
        val touchTarget = 48.dp
        val listRowMinimum = 56.dp
        val toolbar = 56.dp
        val toolbarCompact = 48.dp
        val pillTabMinWidth = 96.dp
        val segmentedOptionMinWidth = 84.dp
        val segmentedVisualHeight = 44.dp
        val pillTabVisualHeight = 40.dp
        val pickerTouchHeight = 48.dp
        val countBadgeMinSize = 20.dp
        val logoHeaderIcon = 64.dp
        val navigationItem = 64.dp
        val navigationBarHeight = 80.dp
        val navigationRailMinWidth = 80.dp
        val navigationBarCompactHeight = 46.dp
        val navigationBarIconOnlyHeight = 48.dp
        val navigationBarStandardHeight = 54.dp
        val navigationItemCompactHeight = 38.dp
        val navigationItemIconOnlyHeight = 40.dp
        val navigationItemStandardHeight = 44.dp
        val fab = 56.dp
        val fabSmall = 44.dp
        val fabIcon = 24.dp
        val fabIconLarge = 26.dp
        val fabSmallIcon = 20.dp
        val sheetMaxWidth = 460.dp
        val sheetHandleWidth = 36.dp
        val sheetHandleHeight = 4.dp
        val scrollerThumbThickness = 12.dp
        val wheelPicker = 128.dp
        val wheelPickerColumnWidth = 64.dp
        val settingsOptionMinWidth = 140.dp
        val settingsThemePreviewWidth = 114.dp
        val settingsOptionGridCell = 128.dp
        val browseSearchCardWidth = 96.dp
        val browsePortalIconContainer = 34.dp
        val browseEmptyIconContainer = 64.dp
        val browseEmptyIcon = 32.dp
        val entryGridPadding = 14.dp
        val castArtworkWidth = 100.dp
        val castArtworkHeight = 160.dp
        val castAvatarSize = 72.dp
        val entryHeaderMaxWidth = 100.dp
        val historyRailCardWidth = 160.dp
        val historyCardHeight = 96.dp
        val historyCoverSize = 68.dp
        val historyDividerStart = 90.dp
        val historyProgressHeight = 3.dp
        val historyActionIconSize = 22.dp
        val historyActionButtonSize = 38.dp
        val youtubeResumeButtonSize = 30.dp
        val downloadIndicatorArrow = 19.dp
        val paceProgressTrackHeight = 8.dp
        val paceMetricDividerHeight = 28.dp
        val timeWidgetIconContainer = 52.dp
        val statsBarHeight = 10.dp
        val statsLegendMarkerSize = 10.dp
        val scoreDistributionChartHeight = 130.dp
        val statsMetricIconContainer = 36.dp
        val statsMetricMarkerSize = 10.dp
        val statsMetricProgressHeight = 6.dp
        val storageMetricDividerHeight = 30.dp
        val statsHeroArtworkSize = 72.dp
        val statsHeroIconSize = 40.dp
        val statsDonutStrokeWidth = 18.dp
        val categoryIndicatorHeight = 28.dp
        val compactIconContainer = 36.dp
        val iconSmallPlus = 18.dp
        val categoryHeaderLeadingIcon = 15.dp
        val categoryHeaderSmallIcon = 13.dp
        val categoryHeaderArtwork = 64.dp
        val homeCarouselControlSize = 28.dp
        val extensionIcon = 112.dp
        val browseFeedRowHeight = 48.dp
        val browseLoadingIndicatorStroke = 2.dp
        val browseDividerHeight = 20.dp
        val entryListRowHeight = 76.dp
        val entrySwipeActionThreshold = 56.dp
        val entryCoverTemplateBig = 16.dp
        val entryCoverTemplateMedium = 24.dp
        val entryCoverTemplateNormal = 32.dp
        val entryCoverProgressSize = 32.dp
        val entryHeaderScrimHeight = 24.dp
        val entryListVerticalInset = 3.dp
        val entryCoverNormalStroke = 3.dp
        val entryEpisodeMetadataGap = 6.dp
        val dialogMinWidth = 280.dp
        val dialogMaxWidth = 560.dp
        val iconButtonStateLayer = 40.dp
        val iconToggleButtonHeight = 48.dp
        val playerControlButton = 45.dp
        val playerControlIcon = 20.dp
        val playerControlIconSmall = 18.dp
        val playerSliderHeight = 124.dp
        val playerSliderWidth = 10.dp
        val playerSpeedMinWidth = 248.dp
        val playerSpeedMaxWidth = 336.dp
        val playerCompactIndicatorHeight = 42.dp
        val playerSwitchTrackWidth = 46.dp
        val playerSwitchTrackHeight = 24.dp
        val playerChapterMaxWidth = 180.dp
        val playerMoreDialogWidth = 360.dp
        val playerQualityFallbackIcon = 28.dp
        val playerCastDialogWidth = 200.dp
        val playerCastArtworkSize = 120.dp
        val playerPanelMaxWidth = 420.dp
        val playerLandscapePanelMaxWidth = 720.dp
        val playerSubtitlePreviewHeight = 100.dp
        val playerCastPreviewHeight = 200.dp
        val playerCastControlRowHeight = 36.dp
        val playerCastMiniControllerHeight = 64.dp
        val sliderTrackLength = 180.dp
        val sliderControlThickness = 50.dp
        val libraryAdaptiveGridCell = 128.dp
        val libraryDefaultListRow = 76.dp
        val libraryContinueButtonSmall = 28.dp
        val libraryContinueButtonLarge = 32.dp
        val libraryContinueIconSmall = 16.dp
        val libraryContinueIconLarge = 20.dp
        val updatesRowHeight = 68.dp
        val updatesUnreadIndicator = 8.dp
        val skipPillLeadingIcon = 24.dp
        val skipPillLeadingIconGlyph = 16.dp
        val skipPillTrailingIcon = 18.dp
    }

    /** Shared opacity values for overlays, disabled states, and subtle emphasis. */
    object Opacity {
        const val disabled = 0.38f
        const val secondary = 0.78f
        const val subtle = 0.60f
        const val medium = 0.74f
        const val strong = 0.88f
        const val overlay = 0.92f
        const val selectionLight = 0.22f
        const val selectionDark = 0.16f
        const val scrim = 0.32f
        const val badgeLight = 0.08f
        const val badgeDark = 0.12f
        const val ripple = 0.10f
        const val playerSurface = 0.72f
        const val playerSliderTrack = 0.22f
        const val playerHint = 0.72f
    }

    /** Shared text-size tokens for compact labels used by common components. */
    object TypeScale {
        val micro = 9.sp
        val categoryMetadata = 10.5.sp
        val tiny = 10.sp
        val dense = 11.sp
        val compact = 12.sp
        val supporting = 13.sp
        val body = 14.sp
        val bodyMedium = 15.sp
        val bodyLarge = 16.sp
        val titleSmall = 18.sp
        val titleMedium = 20.sp
        val titleLarge = 22.sp
        val headlineSmall = 24.sp
        val headlineMedium = 28.sp
        val headlineLarge = 32.sp
        val displaySmall = 36.sp
        val displayMedium = 48.sp
        val displayLarge = 64.sp
        val badge = 10.sp
        val badgeLineHeight = 11.sp
        val compactLabel = 12.sp
        val headerWeight = FontWeight.SemiBold
        val toolbarSearch = 18.sp
        val playerHint = 10.sp
        val libraryGridTitle = 12.sp
        val libraryGridTitleLineHeight = 18.sp
        val settingsTitle = 16.sp
    }



    /** Semantic colors shared by status and emphasis UI. */
    object SemanticColor {
        val activeLight = Color(255, 193, 7)
        val activeDark = Color(255, 235, 59)
        val coverPlaceholder = Color(0x1F888888)
    }

    /** Thumbnails, inline images, avatar frames, and tight cover badges. */
    val radiusSmall = RoundedCornerShape(8.dp)

    /** Pills, badges, inner controls inside a card, and grid selection frames. */
    val radiusMedium = RoundedCornerShape(12.dp)

    /** Standard cards, grouped list cards, menus, and action rows. */
    val radiusCard = RoundedCornerShape(16.dp)

    /** Hero banners, FABs, and full-width highlight surfaces. */
    val radiusHero = RoundedCornerShape(20.dp)

    /** Large bento containers, sheets, section groupings, and modal dialogs. */
    val radiusBento = RoundedCornerShape(24.dp)

    /** Top-only sheet shape so docked mobile sheets meet the navigation bar cleanly. */
    val radiusSheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    /** Full-width frosted header behind the top bar and its tab strip. */
    val radiusHeader = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)

    /** Flat, straight-edged top header surface with zero corner radius. */
    val radiusHeaderFlat: Shape = androidx.compose.ui.graphics.RectangleShape

    /** Pill capsules, floating islands, and active indicators. */
    val radiusPill = RoundedCornerShape(100.dp)

    /**
     * Single shape token for every icon-only action button (back, search, sort, overflow, etc.).
     * A full pill keeps toolbar actions circular and separate, like the floating navigation pill.
     * Change this token to restyle all icon buttons together.
     */
    val radiusIconButton = RoundedCornerShape(100.dp)

    /** Bottom clearance token matching the floating bottom navigation island height + margin. */
    val navIslandBottomClearance = 96.dp

    /** Border thickness tokens. */
    val strokeNone = 0.dp
    val strokeHairline = 0.5.dp
    val strokeGlass = 0.75.dp
    val strokeThin = 1.dp
    val strokeMedium = 1.5.dp
    val strokeThick = 2.dp

    /** Elevation tokens. */
    val elevationNone = 0.dp
    val elevationLow = 2.dp
    val elevationMedium = 6.dp
    val elevationPlayerCast = 4.dp
    val elevationHigh = 10.dp
    val elevationIsland = 8.dp
    val elevationSubtle = 1.dp
    val elevationNavigation = 3.dp

    /**
     * Motion vocabulary. Expressive spring curves and emphasized easing curves.
     */
    object Motion {
        /** Fast feedback: chips, icon swaps, toggle taps. */
        const val durationFast = 150

        /** Standard transitions: section switches, collapse, tab shifts. */
        const val durationNormal = 250

        /** Emphasized entrances: hero cards, first-in content. */
        const val durationSlow = 350

        /** Paging and full-screen screen transitions. */
        const val durationPaging = 400

        /** Continuous rotation cycle for determinate progress feedback. */
        const val durationProgressRotation = 2000
        const val durationPlayerSpeedPulse = 520

        /** Signature easing — accelerate then settle (M3 "emphasized" curve). */
        val easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

        fun <T> emphasized() = tween<T>(durationNormal, easing = easing)

        fun <T> emphasizedSlow() = tween<T>(durationSlow, easing = easing)

        /** Deliberate, interruptible spring fold/unfold curve for collapsible headers, bars, and accordions. */
        fun <T> fold() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

        /** Snappy fold curve for compact inline banners and chips. */
        fun <T> foldFast() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )

        /** Fluid spring for liquid glass presses and shared interaction feedback. */
        fun <T> liquid() = spring<T>(
            dampingRatio = 0.62f,
            stiffness = 520f,
        )

        fun <T> fast() = tween<T>(durationFast, easing = easing)

        /** Interactive pop: presses, selections, icon swaps, bouncy feedback. */
        fun <T> pop() = spring<T>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

        /** Bouncy spring for vibrant badges and playful UI feedback. */
        fun <T> bouncy() = spring<T>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        )

        /** Smooth positional movement: collapsing headers, indicator slides. */
        fun <T> slide() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 120f,
        )

        /** Gentle settle for background fades and non-jarring state updates. */
        fun <T> gentle() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )

        // ---- iOS Mode motion tokens (single source of truth for the fluid iOS-style motion) ----

        /** Tap press feedback duration target (ms). */
        const val durationTap = 170

        /** Standard transition duration target (ms). */
        const val durationStandard = 280

        /** Large or shared-element transition duration target (ms). */
        const val durationLarge = 420

        /** Extra delay per item for staggered list entrances (ms). */
        const val durationStagger = 48

        /** Card press scale for the iOS press response. */
        const val pressScale = 0.97f

        /** Critically damped, interruptible spring parameters for tap feedback. */
        const val pressDamping = 0.90f
        const val pressStiffness = 480f

        /** Standard screen-level spring parameters. */
        const val standardDamping = 0.92f
        const val standardStiffness = 420f

        /** Slow spring for large surfaces and shared-element morphs. */
        const val sharedDamping = 0.88f
        const val sharedStiffness = 380f

        /** Quick spring for sliding thumbs, indicators, and badge bumps. */
        const val thumbDamping = 0.86f
        const val thumbStiffness = 500f

        /** Critically damped spring for pill switchers: no bounce or overshoot. */
        const val pillDamping = 1.0f
        const val pillStiffness = 500f

        /** Apple-like decelerating easing for iOS Mode fades and fades used on Tier 2. */
        val easingIos: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

        /** Preset iOS Mode springs. Prefer the speed-aware composable helpers in IosMode.kt. */
        fun <T> iosTap() = spring<T>(dampingRatio = pressDamping, stiffness = pressStiffness)
        fun <T> iosStandard() = spring<T>(dampingRatio = standardDamping, stiffness = standardStiffness)
        fun <T> iosSharedElement() = spring<T>(dampingRatio = sharedDamping, stiffness = sharedStiffness)
        fun <T> iosThumb() = spring<T>(dampingRatio = thumbDamping, stiffness = thumbStiffness)
        fun <T> iosFast() = tween<T>(durationTap, easing = easingIos)
    }

    /**
     * Surface and subtle hairline outline tokens aligned with Material 3 flat surfaces.
     */
    /**
     * Semantic Material 3 surfaces. Prefer these names in new code; they describe
     * hierarchy and purpose rather than a visual effect such as glass or blur.
     */
    object Surface {
        @Composable
        fun screen(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.background.copy(alpha = alpha)

        @Composable
        fun content(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.surface.copy(alpha = alpha)

        @Composable
        fun container(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)

        @Composable
        fun raised(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)

        @Composable
        fun highest(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)

        @Composable
        fun overlay(alpha: Float = 1f): Color =
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)

        @Composable
        fun outline(alpha: Float = 0.24f): Color =
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)

        @Composable
        fun activeOutline(alpha: Float = 0.58f): Color =
            MaterialTheme.colorScheme.primary.copy(alpha = alpha)
    }

    object Glass {
        /** Legacy compatibility: use [Surface] in new code. */
        @Composable
        fun containerColor(alpha: Float = 1f): Color = Surface.container(alpha)

        @Composable
        fun containerColorHigh(alpha: Float = 1f): Color = Surface.raised(alpha)

        @Composable
        fun containerColorHighest(alpha: Float = 1f): Color = Surface.highest(alpha)

        @Composable
        fun containerColorOverlay(alpha: Float = 1f): Color = Surface.overlay(alpha)

        @Composable
        fun borderColor(alpha: Float = 0.24f): Color = Surface.outline(alpha)

        @Composable
        fun activeBorderColor(alpha: Float = 0.58f): Color = Surface.activeOutline(alpha)
    }
}

/**
 * Applies the active app-wide appearance treatment to a semantic component surface.
 *
 * This is the canonical surface entry point for shared components. The legacy glass-named
 * modifiers below remain as compatibility wrappers for existing call sites.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.appearanceSurface(
    shape: Shape,
    containerColor: Color,
    accentTint: Color,
    borderColor: Color,
    borderWidth: Dp,
    shadowElevation: Dp,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
): Modifier {
    val style = LocalAppearanceStyle.current
    val blurIntensity = LocalAppearanceBlurIntensity.current
    val blurQuality = LocalAppearanceBlurQuality.current
    val effectiveCategory = LocalAppearanceSurfaceCategory.current ?: category
    val tintAlpha = when (effectiveCategory) {
        AppearanceSurfaceCategory.NAVIGATION -> LocalAppearanceBlurTintAlphaNavigation.current
        AppearanceSurfaceCategory.TOP_BAR -> LocalAppearanceBlurTintAlphaTopBar.current
        AppearanceSurfaceCategory.CARD -> LocalAppearanceBlurTintAlphaCards.current
        AppearanceSurfaceCategory.CONTROL -> LocalAppearanceBlurTintAlphaControls.current
    }.coerceIn(0f, 1f)
    val categoryEnabled = when (effectiveCategory) {
        AppearanceSurfaceCategory.NAVIGATION -> LocalAppearanceBlurApplyNavigation.current
        AppearanceSurfaceCategory.TOP_BAR -> LocalAppearanceBlurApplyTopBar.current
        AppearanceSurfaceCategory.CARD -> LocalAppearanceBlurApplyCards.current
        AppearanceSurfaceCategory.CONTROL -> LocalAppearanceBlurApplyControls.current
    }
    val hazeState = LocalHazeState.current
    val qualityScale = blurQuality.scale()
    val isFrosted = style == AppearanceStyle.FROSTED_GLASS
    val colorScheme = MaterialTheme.colorScheme
    val glassColorSource = LocalAppearanceGlassColorSource.current
    // iOS Mode uses neutral charcoal glass on large surfaces; dynamic accents stay on small pills,
    // badges, switches, and progress. This prevents brown/rose tinted headers and navigation.
    val iosEnabled = LocalIosMode.current.enabled
    val darkBase = colorScheme.background.luminance() < 0.5f
    val iosNeutralSurface = if (darkBase) Color(0xFF121214) else Color(0xFFF5F5F7)
    val iosNeutralGlassTint = if (darkBase) Color(0xFF1C1C1E) else Color.White
    val glassTint = if (iosEnabled) {
        iosNeutralGlassTint
    } else {
        when (glassColorSource) {
            AppearanceGlassColorSource.AUTO -> when (effectiveCategory) {
                AppearanceSurfaceCategory.NAVIGATION -> colorScheme.primary
                AppearanceSurfaceCategory.TOP_BAR -> colorScheme.secondary
                AppearanceSurfaceCategory.CARD -> colorScheme.tertiary
                AppearanceSurfaceCategory.CONTROL -> accentTint
            }
            AppearanceGlassColorSource.PRIMARY -> colorScheme.primary
            AppearanceGlassColorSource.SECONDARY -> colorScheme.secondary
            AppearanceGlassColorSource.TERTIARY -> colorScheme.tertiary
            AppearanceGlassColorSource.SURFACE -> colorScheme.surfaceContainerHigh
            AppearanceGlassColorSource.ACCENT -> accentTint
        }
    }
    val effectiveAccentTint = if (iosEnabled) iosNeutralGlassTint else accentTint
    // AMOLED keeps a true black glass base and drops the white rim/haze so dark surfaces stay black.
    val amoledBase = colorScheme.background.luminance() < 0.01f
    val tintStrength = (tintAlpha * if (amoledBase) 0.42f else 0.62f).coerceIn(0f, 1f)
    val hazeTints = listOf(
        HazeTint(
            Brush.linearGradient(
                listOf(
                    glassTint.copy(alpha = tintStrength),
                    effectiveAccentTint.copy(alpha = (tintStrength * 0.38f).coerceIn(0f, 1f)),
                    colorScheme.surface.copy(alpha = (tintStrength * 0.16f).coerceIn(0f, 1f)),
                ),
            ),
        ),
    )
    val blurModifier = if (
        isFrosted && categoryEnabled && !LocalAppearanceBackdropBlur.current &&
        blurIntensity > 0 && hazeState != null
    ) {
        Modifier.hazeEffect(state = hazeState) {
            blurRadius = (blurIntensity * qualityScale).dp
            noiseFactor = 0f
            tints = hazeTints
            fallbackTint = HazeTint(containerColor.copy(alpha = tintAlpha))
        }
    } else Modifier
    val glassBaseColor = when {
        amoledBase -> Color.Black
        iosEnabled -> iosNeutralSurface
        else -> containerColor
    }
    val surfaceColor = if (isFrosted) {
        glassBaseColor.copy(alpha = minOf(containerColor.alpha, tintAlpha))
    } else if (iosEnabled) {
        iosNeutralSurface.copy(alpha = containerColor.alpha)
    } else {
        containerColor
    }
    val surface = background(surfaceColor, shape)
    val lightRim = glassBaseColor.luminance() < 0.5f
    val glassBorder = if (iosEnabled) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (darkBase) 0.14f else 0.55f),
                Color.White.copy(alpha = if (darkBase) 0.05f else 0.25f),
            ),
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (amoledBase) 0.10f else if (lightRim) 0.34f else 0.72f),
                glassTint.copy(alpha = if (amoledBase) 0.28f else if (lightRim) 0.42f else 0.34f),
                Color.White.copy(alpha = if (amoledBase) 0.04f else if (lightRim) 0.10f else 0.24f),
            ),
        )
    }
    val borderModifier = when {
        isFrosted -> Modifier.border(
            width = if (borderWidth > 0.dp) borderWidth else DS.strokeGlass,
            brush = glassBorder,
            shape = shape,
        )
        borderWidth > 0.dp -> Modifier.border(borderWidth, borderColor, shape)
        else -> Modifier
    }
    return this
        .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape) else Modifier)
        .clip(shape)
        .then(blurModifier)
        .then(surface)
        .then(borderModifier)
}

@Composable
fun Modifier.glassSurface(
    shape: Shape = DS.radiusCard,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
    borderWidth: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
): Modifier = appearanceSurface(
    shape = shape,
    containerColor = containerColor,
    accentTint = MaterialTheme.colorScheme.primary,
    borderColor = borderColor,
    borderWidth = borderWidth,
    shadowElevation = shadowElevation,
)

@Composable
fun Modifier.glassIsland(
    shape: Shape = DS.radiusPill,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
    elevation: Dp = 0.dp,
): Modifier = appearanceSurface(
    shape = shape,
    containerColor = containerColor,
    accentTint = MaterialTheme.colorScheme.primary,
    borderColor = borderColor,
    borderWidth = if (LocalAppearanceStyle.current == AppearanceStyle.STANDARD) 0.dp else DS.strokeGlass,
    shadowElevation = elevation,
)

/**
 * Dark-scrim frosted glass pill tuned for video player HUD controls overlaid on bright video frames.
 * Applies Haze backdrop blur when the shared Haze source and the controls blur setting are active;
 * otherwise it falls back to the dark scrim alone.
 */
@Composable
fun Modifier.playerFrostedGlass(
    shape: Shape = DS.radiusPill,
    alpha: Float = 0.56f,
): Modifier {
    val blurIntensity = LocalAppearanceBlurIntensity.current
    val blurQuality = LocalAppearanceBlurQuality.current
    val controlsEnabled = LocalAppearanceBlurApplyControls.current
    val hazeState = LocalHazeState.current
    val activeHaze = hazeState.takeIf { controlsEnabled && blurIntensity > 0 }
    // Lighten the scrim when blur is active so the backdrop blur stays visible.
    val scrimAlpha = if (activeHaze != null) alpha * 0.6f else alpha
    return this
        .clip(shape)
        .then(
            if (activeHaze != null) {
                Modifier.hazeEffect(state = activeHaze) {
                    blurRadius = (blurIntensity * blurQuality.scale()).dp
                    noiseFactor = 0f
                }
            } else {
                Modifier
            },
        )
        .background(Color(0xFF14121A).copy(alpha = scrimAlpha), shape)
}

private fun AppearanceBlurQuality.scale(): Float = when (this) {
    AppearanceBlurQuality.AUTO -> 1f
    AppearanceBlurQuality.PERFORMANCE -> 0.75f
    AppearanceBlurQuality.QUALITY -> 1.4f
}

/**
 * Bouncy spring press scale feedback matching the nav bar spring feel across interactive surfaces.
 */
fun Modifier.bouncyPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    liquidStretch: Float = 1.015f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    if (!enabled) return@composed this

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = DS.Motion.liquid(),
        label = "designSystemPressScale",
    )
    val stretch by animateFloatAsState(
        targetValue = if (isPressed) liquidStretch else 1f,
        animationSpec = DS.Motion.liquid(),
        label = "designSystemPressStretch",
    )

    this.graphicsLayer {
        scaleX = scale * stretch
        scaleY = scale / stretch
    }
}

/**
 * Convenience clickable with Material 3 ripple sharing one [MutableInteractionSource].
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    shape: Shape = DS.radiusCard,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .bouncyPress(enabled = enabled, pressedScale = pressedScale, interactionSource = interactionSource)
        .clip(shape)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = onClick,
        )
}

/**
 * Convenience combinedClickable with Material 3 ripple sharing one [MutableInteractionSource].
 */
fun Modifier.bouncyCombinedClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    shape: Shape = DS.radiusCard,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .bouncyPress(enabled = enabled, pressedScale = pressedScale, interactionSource = interactionSource)
        .clip(shape)
        .combinedClickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

/**
 * Bento card modifier for 16-24dp rounded cards with subtle glass borders.
 */
@Composable
fun Modifier.glassBento(
    shape: Shape = DS.radiusBento,
    containerColor: Color = DS.Glass.containerColorHigh(),
    borderColor: Color = DS.Glass.borderColor(),
    elevation: Dp = DS.elevationLow,
): Modifier {
    return this.glassSurface(
        shape = shape,
        containerColor = containerColor,
        borderColor = borderColor,
        shadowElevation = elevation,
    )
}

/**
 * Pill badge / capsule modifier for small glass chips, pills, and filter buttons.
 */
@Composable
fun Modifier.glassPill(
    containerColor: Color = DS.Glass.containerColorHigh(0.80f),
    borderColor: Color = DS.Glass.borderColor(0.30f),
): Modifier {
    return this.glassSurface(
        shape = DS.radiusPill,
        containerColor = containerColor,
        borderColor = borderColor,
        borderWidth = DS.strokeHairline,
        shadowElevation = 0.dp,
    )
}
