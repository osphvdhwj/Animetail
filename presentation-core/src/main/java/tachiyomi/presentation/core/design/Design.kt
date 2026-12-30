package tachiyomi.presentation.core.design

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import dev.chrisbanes.haze.HazeState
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
import androidx.compose.material3.Typography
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
    LIQUID_GLASS,
    FROST_LIQUID,
    ;

    val hasBlur: Boolean get() = this == FROSTED_GLASS || this == FROST_LIQUID
    val isLiquid: Boolean get() = this == LIQUID_GLASS || this == FROST_LIQUID
}

enum class AppearanceBlurQuality { AUTO, PERFORMANCE, QUALITY }
enum class AppearanceSurfaceCategory { NAVIGATION, TOP_BAR, CARD, CONTROL }

/** Strength of press and interactive motion feedback. */
enum class AppearanceMotionSpeed { SUBTLE, NORMAL, EXPRESSIVE }

/** Optional app-wide font family override. */
enum class AppearanceFontFamily { DEFAULT, SANS_SERIF, SERIF, MONOSPACE }

/** Optional app-wide font weight boost. */
enum class AppearanceFontWeight { DEFAULT, MEDIUM, BOLD }

/**
 * Optional category override for a component subtree. Top bars provide TOP_BAR so every
 * floating control inside them (media switcher, icon buttons, search field) uses the same
 * top-bar blur setting.
 */
val LocalAppearanceSurfaceCategory = staticCompositionLocalOf<AppearanceSurfaceCategory?> { null }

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
val LocalAppearanceBlurTintAlpha = staticCompositionLocalOf { 0.76f }
val LocalAppearanceBlurApplyNavigation = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyTopBar = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyCards = staticCompositionLocalOf { true }
val LocalAppearanceBlurApplyControls = staticCompositionLocalOf { true }

/** UI style toggles exposed in Appearance settings and consumed by shared components. */
val LocalAppearanceRoundedTabs = staticCompositionLocalOf { true }
val LocalAppearanceCompactChips = staticCompositionLocalOf { true }
val LocalAppearanceMotionEnabled = staticCompositionLocalOf { true }
val LocalAppearanceSearchAnimation = staticCompositionLocalOf { true }

/** Glass effect toggles: gloss highlight, specular border, elevation shadows, stronger contrast. */
val LocalAppearanceGlassGloss = staticCompositionLocalOf { true }
val LocalAppearanceGlassBorder = staticCompositionLocalOf { true }
val LocalAppearanceGlassShadow = staticCompositionLocalOf { true }
val LocalAppearanceHighContrast = staticCompositionLocalOf { false }

/** Press scale feedback and motion strength. */
val LocalAppearancePressBounce = staticCompositionLocalOf { true }
val LocalAppearanceMotionSpeed = staticCompositionLocalOf { AppearanceMotionSpeed.NORMAL }

/** App-wide font overrides applied to the Material typography. */
val LocalAppearanceFontFamily = staticCompositionLocalOf { AppearanceFontFamily.DEFAULT }
val LocalAppearanceFontWeight = staticCompositionLocalOf { AppearanceFontWeight.DEFAULT }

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
        val listItemVertical = 10.dp
        val compactItemVertical = 8.dp
        val tight = 2.dp
        val compact = 6.dp
        val inline = 4.dp
        val pillHorizontal = 8.dp
        val pillVertical = 2.dp
        val settingsItemHorizontal = 16.dp
        val settingsItemVertical = 10.dp
        val segmentedInset = 3.dp
        val segmentedHorizontal = 10.dp
        val segmentedVertical = 6.dp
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
    val tintAlpha = LocalAppearanceBlurTintAlpha.current
    val effectiveCategory = LocalAppearanceSurfaceCategory.current ?: category
    val categoryEnabled = when (effectiveCategory) {
        AppearanceSurfaceCategory.NAVIGATION -> LocalAppearanceBlurApplyNavigation.current
        AppearanceSurfaceCategory.TOP_BAR -> LocalAppearanceBlurApplyTopBar.current
        AppearanceSurfaceCategory.CARD -> LocalAppearanceBlurApplyCards.current
        AppearanceSurfaceCategory.CONTROL -> LocalAppearanceBlurApplyControls.current
    }
    val hazeState = LocalHazeState.current
    val glossEnabled = LocalAppearanceGlassGloss.current
    val borderEnabled = LocalAppearanceGlassBorder.current
    val shadowEnabled = LocalAppearanceGlassShadow.current
    val highContrast = LocalAppearanceHighContrast.current
    val qualityScale = blurQuality.scale()
    val blurModifier = if (style.hasBlur && categoryEnabled && blurIntensity > 0 && hazeState != null) {
        Modifier.hazeEffect(state = hazeState) {
            blurRadius = (blurIntensity * qualityScale).dp
            noiseFactor = 0f
        }
    } else Modifier
    val surfaceColor = if (style.hasBlur || style.isLiquid) {
        val alpha = if (highContrast) minOf(1f, tintAlpha + 0.12f) else tintAlpha
        containerColor.copy(alpha = minOf(containerColor.alpha, alpha))
    } else {
        containerColor
    }
    val surface = background(surfaceColor, shape)
    val lightSurface = containerColor.luminance() > 0.5f
    val liquidGloss = if (style.isLiquid && glossEnabled) {
        Modifier.background(
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (lightSurface) 0.55f else 0.16f),
                    Color.Transparent,
                    Color.White.copy(alpha = if (lightSurface) 0.0f else 0.05f),
                ),
            ),
            shape,
        )
    } else {
        Modifier
    }
    val liquidBorderColor = if (lightSurface) {
        Color.White.copy(alpha = 0.7f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val liquidBorderActive = style.isLiquid && borderEnabled
    val effectiveBorderColor = when {
        liquidBorderActive -> liquidBorderColor
        highContrast -> borderColor.copy(alpha = minOf(1f, borderColor.alpha + 0.25f))
        else -> borderColor
    }
    val effectiveBorderWidth = when {
        liquidBorderActive -> maxOf(borderWidth, if (highContrast) 1.25.dp else 0.75.dp)
        highContrast && borderWidth > 0.dp -> maxOf(borderWidth, 1.25.dp)
        else -> borderWidth
    }
    return this
        .then(if (shadowElevation > 0.dp && shadowEnabled) Modifier.shadow(shadowElevation, shape) else Modifier)
        .clip(shape)
        .then(blurModifier)
        .then(surface)
        .then(liquidGloss)
        .then(if (effectiveBorderWidth > 0.dp) Modifier.border(effectiveBorderWidth, effectiveBorderColor, shape) else Modifier)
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
    borderWidth = if (LocalAppearanceStyle.current == AppearanceStyle.STANDARD) 0.dp else 0.75.dp,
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
    val liquid = LocalAppearanceStyle.current.isLiquid
    val glossEnabled = LocalAppearanceGlassGloss.current
    val borderEnabled = LocalAppearanceGlassBorder.current
    val highContrast = LocalAppearanceHighContrast.current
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
        .then(
            if (liquid && glossEnabled) {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.05f),
                        ),
                    ),
                    shape,
                )
            } else {
                Modifier
            },
        )
        .then(
            if (liquid && borderEnabled) {
                Modifier.border(
                    if (highContrast) 1.25.dp else 0.75.dp,
                    Color.White.copy(alpha = if (highContrast) 0.36f else 0.22f),
                    shape,
                )
            } else {
                Modifier
            },
        )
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
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    if (!enabled || !LocalAppearanceMotionEnabled.current || !LocalAppearancePressBounce.current) {
        return@composed this
    }

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val speed = LocalAppearanceMotionSpeed.current
    val scaleDepth = when (speed) {
        AppearanceMotionSpeed.SUBTLE -> 0.5f
        AppearanceMotionSpeed.NORMAL -> 1f
        AppearanceMotionSpeed.EXPRESSIVE -> 1.4f
    }
    val targetScale = if (isPressed) 1f - (1f - pressedScale) * scaleDepth else 1f
    val spec: AnimationSpec<Float> = when (speed) {
        AppearanceMotionSpeed.SUBTLE -> DS.Motion.gentle()
        AppearanceMotionSpeed.NORMAL -> DS.Motion.pop()
        AppearanceMotionSpeed.EXPRESSIVE -> DS.Motion.bouncy()
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spec,
        label = "designSystemPressScale",
    )

    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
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

private val orderedFontWeights = listOf(
    FontWeight.Thin,
    FontWeight.ExtraLight,
    FontWeight.Light,
    FontWeight.Normal,
    FontWeight.Medium,
    FontWeight.SemiBold,
    FontWeight.Bold,
    FontWeight.ExtraBold,
    FontWeight.Black,
)

private fun FontWeight.shift(steps: Int): FontWeight {
    val index = orderedFontWeights.indexOf(this).takeIf { it >= 0 } ?: 3
    return orderedFontWeights[(index + steps).coerceIn(0, orderedFontWeights.lastIndex)]
}

private fun TextStyle.applyAppearanceFont(family: FontFamily?, weightSteps: Int): TextStyle = copy(
    fontFamily = family ?: fontFamily,
    fontWeight = fontWeight?.shift(weightSteps) ?: fontWeight,
)

/**
 * Applies the user-selected font family and weight boost to every Material type style.
 * When both options are default, the original typography is returned unchanged.
 */
fun Typography.withAppearanceFont(
    family: AppearanceFontFamily,
    weight: AppearanceFontWeight,
): Typography {
    val resolvedFamily = when (family) {
        AppearanceFontFamily.DEFAULT -> null
        AppearanceFontFamily.SANS_SERIF -> FontFamily.SansSerif
        AppearanceFontFamily.SERIF -> FontFamily.Serif
        AppearanceFontFamily.MONOSPACE -> FontFamily.Monospace
    }
    val weightSteps = when (weight) {
        AppearanceFontWeight.DEFAULT -> 0
        AppearanceFontWeight.MEDIUM -> 1
        AppearanceFontWeight.BOLD -> 2
    }
    if (resolvedFamily == null && weightSteps == 0) return this
    return copy(
        displayLarge = displayLarge.applyAppearanceFont(resolvedFamily, weightSteps),
        displayMedium = displayMedium.applyAppearanceFont(resolvedFamily, weightSteps),
        displaySmall = displaySmall.applyAppearanceFont(resolvedFamily, weightSteps),
        headlineLarge = headlineLarge.applyAppearanceFont(resolvedFamily, weightSteps),
        headlineMedium = headlineMedium.applyAppearanceFont(resolvedFamily, weightSteps),
        headlineSmall = headlineSmall.applyAppearanceFont(resolvedFamily, weightSteps),
        titleLarge = titleLarge.applyAppearanceFont(resolvedFamily, weightSteps),
        titleMedium = titleMedium.applyAppearanceFont(resolvedFamily, weightSteps),
        titleSmall = titleSmall.applyAppearanceFont(resolvedFamily, weightSteps),
        bodyLarge = bodyLarge.applyAppearanceFont(resolvedFamily, weightSteps),
        bodyMedium = bodyMedium.applyAppearanceFont(resolvedFamily, weightSteps),
        bodySmall = bodySmall.applyAppearanceFont(resolvedFamily, weightSteps),
        labelLarge = labelLarge.applyAppearanceFont(resolvedFamily, weightSteps),
        labelMedium = labelMedium.applyAppearanceFont(resolvedFamily, weightSteps),
        labelSmall = labelSmall.applyAppearanceFont(resolvedFamily, weightSteps),
    )
}
