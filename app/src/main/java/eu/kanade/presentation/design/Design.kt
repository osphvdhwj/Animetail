package eu.kanade.presentation.design

import tachiyomi.presentation.core.design.AppearanceSurfaceCategory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import tachiyomi.presentation.core.design.DS as CoreDS
import tachiyomi.presentation.core.design.appearanceSurface as coreAppearanceSurface
import tachiyomi.presentation.core.design.bouncyClickable as coreBouncyClickable
import tachiyomi.presentation.core.design.bouncyCombinedClickable as coreBouncyCombinedClickable
import tachiyomi.presentation.core.design.bouncyPress as coreBouncyPress
import tachiyomi.presentation.core.design.glassBento as coreGlassBento
import tachiyomi.presentation.core.design.glassIsland as coreGlassIsland
import tachiyomi.presentation.core.design.glassPill as coreGlassPill
import tachiyomi.presentation.core.design.glassSurface as coreGlassSurface
import tachiyomi.presentation.core.design.playerFrostedGlass as corePlayerFrostedGlass

/**
 * Shared Entry Details corner token. A future Appearance → Corner slider can
 * provide this fraction (0 = square, 1 = fully rounded) without screen-specific
 * shape values. Defaults to the compact card radius.
 */
val LocalEntryDetailsCornerFraction = compositionLocalOf { 0.28f }

@Composable
fun entryDetailsCornerShape(): Shape =
    RoundedCornerShape(percent = (LocalEntryDetailsCornerFraction.current.coerceIn(0f, 1f) * 50f).roundToInt())

/**
 * Neutral, appearance-aware surface for Entry Details sections and list rows.
 * All of these surfaces resolve their corner from LocalEntryDetailsCornerFraction.
 */
@Composable
fun Modifier.entryDetailsSection(): Modifier = appearanceSurface(
    shape = entryDetailsCornerShape(),
    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    borderWidth = DS.strokeHairline,
)

/**
 * App-level design system facade forwarding to `tachiyomi.presentation.core.design.DS`
 * so `DS.Motion.*`, `DS.Surface.*`, and legacy `DS.Glass.*` resolve across `:app`.
 */
object DS {
    object Spacing {
        val none get() = CoreDS.Spacing.none
        val xxs get() = CoreDS.Spacing.xxs
        val xs get() = CoreDS.Spacing.xs
        val sm get() = CoreDS.Spacing.sm
        val md get() = CoreDS.Spacing.md
        val lg get() = CoreDS.Spacing.lg
        val xl get() = CoreDS.Spacing.xl
        val xxl get() = CoreDS.Spacing.xxl
        val xxxl get() = CoreDS.Spacing.xxxl
        val section get() = CoreDS.Spacing.section
        val screenHorizontal get() = CoreDS.Spacing.screenHorizontal
        val screenVertical get() = CoreDS.Spacing.screenVertical
        val topBarStartInset get() = CoreDS.Spacing.topBarStartInset
        val topBarEndInset get() = CoreDS.Spacing.topBarEndInset
        val categoryPillRowInset get() = CoreDS.Spacing.categoryPillRowInset
        val categoryPillRowTopGap get() = CoreDS.Spacing.categoryPillRowTopGap
        val listItemVertical get() = CoreDS.Spacing.listItemVertical
        val compactItemVertical get() = CoreDS.Spacing.compactItemVertical
        val tight get() = CoreDS.Spacing.tight
        val compact get() = CoreDS.Spacing.compact
        val inline get() = CoreDS.Spacing.inline
        val pillHorizontal get() = CoreDS.Spacing.pillHorizontal
        val pillVertical get() = CoreDS.Spacing.pillVertical
        val settingsItemHorizontal get() = CoreDS.Spacing.settingsItemHorizontal
        val settingsItemVertical get() = CoreDS.Spacing.settingsItemVertical
        val preferenceHorizontal get() = CoreDS.Spacing.preferenceHorizontal
        val preferenceVertical get() = CoreDS.Spacing.preferenceVertical
        val preferenceIconGap get() = CoreDS.Spacing.preferenceIconGap
        val preferenceGroupTop get() = CoreDS.Spacing.preferenceGroupTop
        val preferenceGroupBottom get() = CoreDS.Spacing.preferenceGroupBottom
        val logoHeaderPadding get() = CoreDS.Spacing.logoHeaderPadding
        val logoHeaderPaddingLarge get() = CoreDS.Spacing.logoHeaderPaddingLarge
        val segmentedInset get() = CoreDS.Spacing.segmentedInset
        val segmentedHorizontal get() = CoreDS.Spacing.segmentedHorizontal
        val segmentedVertical get() = CoreDS.Spacing.segmentedVertical
        val switcherTabsGap get() = CoreDS.Spacing.switcherTabsGap
        val navigationBarHorizontal get() = CoreDS.Spacing.navigationBarHorizontal
        val navigationBarVertical get() = CoreDS.Spacing.navigationBarVertical
        val navigationContentHorizontal get() = CoreDS.Spacing.navigationContentHorizontal
        val navigationContentVertical get() = CoreDS.Spacing.navigationContentVertical
        val navigationItemCompactHorizontal get() = CoreDS.Spacing.navigationItemCompactHorizontal
        val navigationItemCompactExpandedHorizontal get() = CoreDS.Spacing.navigationItemCompactExpandedHorizontal
        val navigationItemIconOnlyHorizontal get() = CoreDS.Spacing.navigationItemIconOnlyHorizontal
        val navigationItemStandardHorizontal get() = CoreDS.Spacing.navigationItemStandardHorizontal
        val navigationItemStandardExpandedHorizontal get() = CoreDS.Spacing.navigationItemStandardExpandedHorizontal
        val navigationLabelGap get() = CoreDS.Spacing.navigationLabelGap
        val fabActionGap get() = CoreDS.Spacing.fabActionGap
        val fabLabelGap get() = CoreDS.Spacing.fabLabelGap
        val categoryHeaderContentInset get() = CoreDS.Spacing.categoryHeaderContentInset
        val browsePortalGap get() = CoreDS.Spacing.browsePortalGap
        val browseHeroHorizontal get() = CoreDS.Spacing.browseHeroHorizontal
        val browseEmptyContentGap get() = CoreDS.Spacing.browseEmptyContentGap
        val browseEmptyCardInset get() = CoreDS.Spacing.browseEmptyCardInset
        val browseEmptyContentInset get() = CoreDS.Spacing.browseEmptyContentInset
        val fabActionInset get() = CoreDS.Spacing.fabActionInset
        val fabLabelHorizontal get() = CoreDS.Spacing.fabLabelHorizontal
        val fabLabelVertical get() = CoreDS.Spacing.fabLabelVertical
        val tabScrollableEdge get() = CoreDS.Spacing.tabScrollableEdge
        val dialogHorizontal get() = CoreDS.Spacing.dialogHorizontal
        val dialogVertical get() = CoreDS.Spacing.dialogVertical
        val dialogIconBottom get() = CoreDS.Spacing.dialogIconBottom
        val dialogTitleBottom get() = CoreDS.Spacing.dialogTitleBottom
        val dialogTextBottom get() = CoreDS.Spacing.dialogTextBottom
        val badgeHorizontal get() = CoreDS.Spacing.badgeHorizontal
        val badgeVertical get() = CoreDS.Spacing.badgeVertical
        val sheetHandleTop get() = CoreDS.Spacing.sheetHandleTop
        val sheetHandleBottom get() = CoreDS.Spacing.sheetHandleBottom
        val actionButtonHorizontal get() = CoreDS.Spacing.actionButtonHorizontal
        val actionButtonVertical get() = CoreDS.Spacing.actionButtonVertical
        val playerControlGap get() = CoreDS.Spacing.playerControlGap
        val playerHudHorizontal get() = CoreDS.Spacing.playerHudHorizontal
        val playerHudVertical get() = CoreDS.Spacing.playerHudVertical
        val libraryGridInset get() = CoreDS.Spacing.libraryGridInset
        val libraryListInset get() = CoreDS.Spacing.libraryListInset
        val libraryListHorizontal get() = CoreDS.Spacing.libraryListHorizontal
        val libraryListVertical get() = CoreDS.Spacing.libraryListVertical
        val libraryBadgeInset get() = CoreDS.Spacing.libraryBadgeInset
        val libraryContinueGridInset get() = CoreDS.Spacing.libraryContinueGridInset
        val libraryContinueListGap get() = CoreDS.Spacing.libraryContinueListGap
        val updatesBottomClearance get() = CoreDS.Spacing.updatesBottomClearance
        val updatesRowHorizontal get() = CoreDS.Spacing.updatesRowHorizontal
        val updatesCoverVertical get() = CoreDS.Spacing.updatesCoverVertical
        val updatesIndicatorGap get() = CoreDS.Spacing.updatesIndicatorGap
        val updatesMetadataGap get() = CoreDS.Spacing.updatesMetadataGap
        val updatesSummaryHorizontal get() = CoreDS.Spacing.updatesSummaryHorizontal
        val updatesSummaryTop get() = CoreDS.Spacing.updatesSummaryTop
        val updatesSummaryBottom get() = CoreDS.Spacing.updatesSummaryBottom
        val skipPillHorizontal get() = CoreDS.Spacing.skipPillHorizontal
        val skipPillVertical get() = CoreDS.Spacing.skipPillVertical
        val skipPillIconGap get() = CoreDS.Spacing.skipPillIconGap
        val skipPillTrailingGap get() = CoreDS.Spacing.skipPillTrailingGap
        val categoryChipVertical get() = CoreDS.Spacing.categoryChipVertical
        val historyCompactVerticalInset get() = CoreDS.Spacing.historyCompactVerticalInset
        val historyMetadataCompactGap get() = CoreDS.Spacing.historyMetadataCompactGap
        val historyMetadataGap get() = CoreDS.Spacing.historyMetadataGap
        val paceCardSectionGap get() = CoreDS.Spacing.paceCardSectionGap
        val paceCardHeaderGap get() = CoreDS.Spacing.paceCardHeaderGap
        val statsCardHeaderGap get() = CoreDS.Spacing.statsCardHeaderGap
        val statsCardSectionGap get() = CoreDS.Spacing.statsCardSectionGap
        val statsHeroVerticalInset get() = CoreDS.Spacing.statsHeroVerticalInset
        val episodeDownloadInset get() = CoreDS.Spacing.episodeDownloadInset
    }

    object Size {
        val iconSmall get() = CoreDS.Size.iconSmall
        val iconMedium get() = CoreDS.Size.iconMedium
        val iconLarge get() = CoreDS.Size.iconLarge
        val controlCompact get() = CoreDS.Size.controlCompact
        val controlStandard get() = CoreDS.Size.controlStandard
        val controlLarge get() = CoreDS.Size.controlLarge
        val touchTarget get() = CoreDS.Size.touchTarget
        val listRowMinimum get() = CoreDS.Size.listRowMinimum
        val toolbar get() = CoreDS.Size.toolbar
        val toolbarCompact get() = CoreDS.Size.toolbarCompact
        val pillTabMinWidth get() = CoreDS.Size.pillTabMinWidth
        val segmentedOptionMinWidth get() = CoreDS.Size.segmentedOptionMinWidth
        val segmentedVisualHeight get() = CoreDS.Size.segmentedVisualHeight
        val pillTabVisualHeight get() = CoreDS.Size.pillTabVisualHeight
        val pickerTouchHeight get() = CoreDS.Size.pickerTouchHeight
        val countBadgeMinSize get() = CoreDS.Size.countBadgeMinSize
        val logoHeaderIcon get() = CoreDS.Size.logoHeaderIcon
        val navigationItem get() = CoreDS.Size.navigationItem
        val navigationBarHeight get() = CoreDS.Size.navigationBarHeight
        val navigationRailMinWidth get() = CoreDS.Size.navigationRailMinWidth
        val navigationBarCompactHeight get() = CoreDS.Size.navigationBarCompactHeight
        val navigationBarIconOnlyHeight get() = CoreDS.Size.navigationBarIconOnlyHeight
        val navigationBarStandardHeight get() = CoreDS.Size.navigationBarStandardHeight
        val navigationItemCompactHeight get() = CoreDS.Size.navigationItemCompactHeight
        val navigationItemIconOnlyHeight get() = CoreDS.Size.navigationItemIconOnlyHeight
        val navigationItemStandardHeight get() = CoreDS.Size.navigationItemStandardHeight
        val fab get() = CoreDS.Size.fab
        val fabSmall get() = CoreDS.Size.fabSmall
        val fabIcon get() = CoreDS.Size.fabIcon
        val fabIconLarge get() = CoreDS.Size.fabIconLarge
        val fabSmallIcon get() = CoreDS.Size.fabSmallIcon
        val sheetMaxWidth get() = CoreDS.Size.sheetMaxWidth
        val sheetHandleWidth get() = CoreDS.Size.sheetHandleWidth
        val sheetHandleHeight get() = CoreDS.Size.sheetHandleHeight
        val scrollerThumbThickness get() = CoreDS.Size.scrollerThumbThickness
        val wheelPicker get() = CoreDS.Size.wheelPicker
        val wheelPickerColumnWidth get() = CoreDS.Size.wheelPickerColumnWidth
        val settingsOptionMinWidth get() = CoreDS.Size.settingsOptionMinWidth
        val settingsThemePreviewWidth get() = CoreDS.Size.settingsThemePreviewWidth
        val settingsOptionGridCell get() = CoreDS.Size.settingsOptionGridCell
        val browseSearchCardWidth get() = CoreDS.Size.browseSearchCardWidth
        val browsePortalIconContainer get() = CoreDS.Size.browsePortalIconContainer
        val browseEmptyIconContainer get() = CoreDS.Size.browseEmptyIconContainer
        val browseEmptyIcon get() = CoreDS.Size.browseEmptyIcon
        val entryGridPadding get() = CoreDS.Size.entryGridPadding
        val castArtworkWidth get() = CoreDS.Size.castArtworkWidth
        val castArtworkHeight get() = CoreDS.Size.castArtworkHeight
        val castAvatarSize get() = CoreDS.Size.castAvatarSize
        val entryHeaderMaxWidth get() = CoreDS.Size.entryHeaderMaxWidth
        val historyRailCardWidth get() = CoreDS.Size.historyRailCardWidth
        val historyCardHeight get() = CoreDS.Size.historyCardHeight
        val historyCoverSize get() = CoreDS.Size.historyCoverSize
        val historyDividerStart get() = CoreDS.Size.historyDividerStart
        val historyProgressHeight get() = CoreDS.Size.historyProgressHeight
        val historyActionIconSize get() = CoreDS.Size.historyActionIconSize
        val historyActionButtonSize get() = CoreDS.Size.historyActionButtonSize
        val youtubeResumeButtonSize get() = CoreDS.Size.youtubeResumeButtonSize
        val downloadIndicatorArrow get() = CoreDS.Size.downloadIndicatorArrow
        val paceProgressTrackHeight get() = CoreDS.Size.paceProgressTrackHeight
        val paceMetricDividerHeight get() = CoreDS.Size.paceMetricDividerHeight
        val timeWidgetIconContainer get() = CoreDS.Size.timeWidgetIconContainer
        val statsBarHeight get() = CoreDS.Size.statsBarHeight
        val statsLegendMarkerSize get() = CoreDS.Size.statsLegendMarkerSize
        val scoreDistributionChartHeight get() = CoreDS.Size.scoreDistributionChartHeight
        val statsMetricIconContainer get() = CoreDS.Size.statsMetricIconContainer
        val statsMetricMarkerSize get() = CoreDS.Size.statsMetricMarkerSize
        val statsMetricProgressHeight get() = CoreDS.Size.statsMetricProgressHeight
        val storageMetricDividerHeight get() = CoreDS.Size.storageMetricDividerHeight
        val statsHeroArtworkSize get() = CoreDS.Size.statsHeroArtworkSize
        val statsHeroIconSize get() = CoreDS.Size.statsHeroIconSize
        val statsDonutStrokeWidth get() = CoreDS.Size.statsDonutStrokeWidth
        val categoryIndicatorHeight get() = CoreDS.Size.categoryIndicatorHeight
        val compactIconContainer get() = CoreDS.Size.compactIconContainer
        val iconSmallPlus get() = CoreDS.Size.iconSmallPlus
        val categoryHeaderLeadingIcon get() = CoreDS.Size.categoryHeaderLeadingIcon
        val categoryHeaderSmallIcon get() = CoreDS.Size.categoryHeaderSmallIcon
        val categoryHeaderArtwork get() = CoreDS.Size.categoryHeaderArtwork
        val homeCarouselControlSize get() = CoreDS.Size.homeCarouselControlSize
        val dialogMinWidth get() = CoreDS.Size.dialogMinWidth
        val dialogMaxWidth get() = CoreDS.Size.dialogMaxWidth
        val iconButtonStateLayer get() = CoreDS.Size.iconButtonStateLayer
        val iconToggleButtonHeight get() = CoreDS.Size.iconToggleButtonHeight
        val playerControlButton get() = CoreDS.Size.playerControlButton
        val playerControlIcon get() = CoreDS.Size.playerControlIcon
        val playerControlIconSmall get() = CoreDS.Size.playerControlIconSmall
        val playerSliderHeight get() = CoreDS.Size.playerSliderHeight
        val playerSliderWidth get() = CoreDS.Size.playerSliderWidth
        val playerSpeedMinWidth get() = CoreDS.Size.playerSpeedMinWidth
        val playerSpeedMaxWidth get() = CoreDS.Size.playerSpeedMaxWidth
        val playerCompactIndicatorHeight get() = CoreDS.Size.playerCompactIndicatorHeight
        val playerSwitchTrackWidth get() = CoreDS.Size.playerSwitchTrackWidth
        val playerSwitchTrackHeight get() = CoreDS.Size.playerSwitchTrackHeight
        val playerChapterMaxWidth get() = CoreDS.Size.playerChapterMaxWidth
        val playerMoreDialogWidth get() = CoreDS.Size.playerMoreDialogWidth
        val playerQualityFallbackIcon get() = CoreDS.Size.playerQualityFallbackIcon
        val playerCastDialogWidth get() = CoreDS.Size.playerCastDialogWidth
        val playerCastArtworkSize get() = CoreDS.Size.playerCastArtworkSize
        val playerPanelMaxWidth get() = CoreDS.Size.playerPanelMaxWidth
        val playerLandscapePanelMaxWidth get() = CoreDS.Size.playerLandscapePanelMaxWidth
        val playerSubtitlePreviewHeight get() = CoreDS.Size.playerSubtitlePreviewHeight
        val playerCastPreviewHeight get() = CoreDS.Size.playerCastPreviewHeight
        val playerCastControlRowHeight get() = CoreDS.Size.playerCastControlRowHeight
        val playerCastMiniControllerHeight get() = CoreDS.Size.playerCastMiniControllerHeight
        val sliderTrackLength get() = CoreDS.Size.sliderTrackLength
        val sliderControlThickness get() = CoreDS.Size.sliderControlThickness
        val libraryAdaptiveGridCell get() = CoreDS.Size.libraryAdaptiveGridCell
        val libraryDefaultListRow get() = CoreDS.Size.libraryDefaultListRow
        val libraryContinueButtonSmall get() = CoreDS.Size.libraryContinueButtonSmall
        val libraryContinueButtonLarge get() = CoreDS.Size.libraryContinueButtonLarge
        val libraryContinueIconSmall get() = CoreDS.Size.libraryContinueIconSmall
        val libraryContinueIconLarge get() = CoreDS.Size.libraryContinueIconLarge
        val updatesRowHeight get() = CoreDS.Size.updatesRowHeight
        val updatesUnreadIndicator get() = CoreDS.Size.updatesUnreadIndicator
        val extensionIcon get() = CoreDS.Size.extensionIcon
        val browseFeedRowHeight get() = CoreDS.Size.browseFeedRowHeight
        val browseLoadingIndicatorStroke get() = CoreDS.Size.browseLoadingIndicatorStroke
        val browseDividerHeight get() = CoreDS.Size.browseDividerHeight
        val entryListRowHeight get() = CoreDS.Size.entryListRowHeight
        val entrySwipeActionThreshold get() = CoreDS.Size.entrySwipeActionThreshold
        val entryCoverTemplateBig get() = CoreDS.Size.entryCoverTemplateBig
        val entryCoverTemplateMedium get() = CoreDS.Size.entryCoverTemplateMedium
        val entryCoverTemplateNormal get() = CoreDS.Size.entryCoverTemplateNormal
        val entryCoverProgressSize get() = CoreDS.Size.entryCoverProgressSize
        val entryHeaderScrimHeight get() = CoreDS.Size.entryHeaderScrimHeight
        val entryListVerticalInset get() = CoreDS.Size.entryListVerticalInset
        val entryCoverNormalStroke get() = CoreDS.Size.entryCoverNormalStroke
        val entryEpisodeMetadataGap get() = CoreDS.Size.entryEpisodeMetadataGap
        val skipPillLeadingIcon get() = CoreDS.Size.skipPillLeadingIcon
        val skipPillLeadingIconGlyph get() = CoreDS.Size.skipPillLeadingIconGlyph
        val skipPillTrailingIcon get() = CoreDS.Size.skipPillTrailingIcon
    }

    object Opacity {
        const val disabled = CoreDS.Opacity.disabled
        const val secondary = CoreDS.Opacity.secondary
        const val subtle = CoreDS.Opacity.subtle
        const val medium = 0.74f
        const val strong = 0.88f
        const val overlay = CoreDS.Opacity.overlay
        const val selectionLight = CoreDS.Opacity.selectionLight
        const val selectionDark = CoreDS.Opacity.selectionDark
        const val scrim = CoreDS.Opacity.scrim
        const val badgeLight = CoreDS.Opacity.badgeLight
        const val badgeDark = CoreDS.Opacity.badgeDark
        const val ripple = CoreDS.Opacity.ripple
        const val playerSurface = CoreDS.Opacity.playerSurface
        const val playerSliderTrack = CoreDS.Opacity.playerSliderTrack
        const val playerHint = CoreDS.Opacity.playerHint
    }

    object TypeScale {
        val micro get() = CoreDS.TypeScale.micro
        val categoryMetadata get() = CoreDS.TypeScale.categoryMetadata
        val tiny get() = CoreDS.TypeScale.tiny
        val dense get() = CoreDS.TypeScale.dense
        val compact get() = CoreDS.TypeScale.compact
        val supporting get() = CoreDS.TypeScale.supporting
        val body get() = CoreDS.TypeScale.body
        val bodyMedium get() = CoreDS.TypeScale.bodyMedium
        val bodyLarge get() = CoreDS.TypeScale.bodyLarge
        val titleSmall get() = CoreDS.TypeScale.titleSmall
        val titleMedium get() = CoreDS.TypeScale.titleMedium
        val titleLarge get() = CoreDS.TypeScale.titleLarge
        val headlineSmall get() = CoreDS.TypeScale.headlineSmall
        val headlineMedium get() = CoreDS.TypeScale.headlineMedium
        val headlineLarge get() = CoreDS.TypeScale.headlineLarge
        val displaySmall get() = CoreDS.TypeScale.displaySmall
        val displayMedium get() = CoreDS.TypeScale.displayMedium
        val displayLarge get() = CoreDS.TypeScale.displayLarge
        val badge get() = CoreDS.TypeScale.badge
        val badgeLineHeight get() = CoreDS.TypeScale.badgeLineHeight
        val compactLabel get() = CoreDS.TypeScale.compactLabel
        val headerWeight get() = CoreDS.TypeScale.headerWeight
        val toolbarSearch get() = CoreDS.TypeScale.toolbarSearch
        val playerHint get() = CoreDS.TypeScale.playerHint
        val libraryGridTitle get() = CoreDS.TypeScale.libraryGridTitle
        val settingsTitle get() = CoreDS.TypeScale.settingsTitle
        val libraryGridTitleLineHeight get() = CoreDS.TypeScale.libraryGridTitleLineHeight
    }

    object SemanticColor {
        val activeLight get() = CoreDS.SemanticColor.activeLight
        val activeDark get() = CoreDS.SemanticColor.activeDark
        val coverPlaceholder get() = CoreDS.SemanticColor.coverPlaceholder
    }

    val radiusSmall get() = CoreDS.radiusSmall
    val radiusMedium get() = CoreDS.radiusMedium
    val radiusCard get() = CoreDS.radiusCard
    val radiusHero get() = CoreDS.radiusHero
    val radiusBento get() = CoreDS.radiusBento
    val radiusSheetTop get() = CoreDS.radiusSheetTop
    val radiusHeader get() = CoreDS.radiusHeader
    val radiusHeaderFlat get() = CoreDS.radiusHeaderFlat
    val radiusPill get() = CoreDS.radiusPill
    val radiusIconButton get() = CoreDS.radiusIconButton
    val navIslandBottomClearance get() = CoreDS.navIslandBottomClearance

    val strokeNone get() = CoreDS.strokeNone
    val strokeHairline get() = CoreDS.strokeHairline
    val strokeThin get() = CoreDS.strokeThin
    val strokeMedium get() = CoreDS.strokeMedium
    val strokeThick get() = CoreDS.strokeThick

    val elevationNone get() = CoreDS.elevationNone
    val elevationLow get() = CoreDS.elevationLow
    val elevationMedium get() = CoreDS.elevationMedium
    val elevationPlayerCast get() = CoreDS.elevationPlayerCast
    val elevationHigh get() = CoreDS.elevationHigh
    val elevationIsland get() = CoreDS.elevationIsland
    val elevationSubtle get() = CoreDS.elevationSubtle
    val elevationNavigation get() = CoreDS.elevationNavigation

    val Motion = CoreDS.Motion
    val Surface = CoreDS.Surface
    val Glass = CoreDS.Glass
}

@Composable
fun Modifier.appearanceSurface(
    shape: Shape = DS.radiusCard,
    containerColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer,
    accentTint: Color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    borderColor: Color = DS.Surface.outline(),
    borderWidth: Dp = DS.strokeHairline,
    shadowElevation: Dp = DS.elevationNone,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
): Modifier = coreAppearanceSurface(
    shape = shape,
    containerColor = containerColor,
    accentTint = accentTint,
    borderColor = borderColor,
    borderWidth = borderWidth,
    shadowElevation = shadowElevation,
    category = category,
)

@Composable
fun Modifier.glassSurface(
    shape: Shape = DS.radiusCard,
    containerColor: Color = DS.Glass.containerColorHigh(),
    borderColor: Color = DS.Glass.borderColor(),
    borderWidth: Dp = DS.strokeThin,
    shadowElevation: Dp = 0.dp,
): Modifier = coreGlassSurface(
    shape = shape,
    containerColor = containerColor,
    borderColor = borderColor,
    borderWidth = borderWidth,
    shadowElevation = shadowElevation,
)

@Composable
fun Modifier.glassIsland(
    shape: Shape = DS.radiusPill,
    containerColor: Color = DS.Glass.containerColor(0.88f),
    borderColor: Color = DS.Glass.borderColor(0.42f),
    elevation: Dp = DS.elevationIsland,
): Modifier = coreGlassIsland(
    shape = shape,
    containerColor = containerColor,
    borderColor = borderColor,
    elevation = elevation,
)

@Composable
fun Modifier.playerFrostedGlass(
    shape: Shape = DS.radiusPill,
    alpha: Float = 0.56f,
): Modifier = corePlayerFrostedGlass(
    shape = shape,
    alpha = alpha,
)

fun Modifier.bouncyPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = coreBouncyPress(
    enabled = enabled,
    pressedScale = pressedScale,
    interactionSource = interactionSource,
)

fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    shape: Shape = DS.radiusCard,
    onClick: () -> Unit,
): Modifier = coreBouncyClickable(
    enabled = enabled,
    pressedScale = pressedScale,
    shape = shape,
    onClick = onClick,
)

fun Modifier.bouncyCombinedClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    shape: Shape = DS.radiusCard,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = coreBouncyCombinedClickable(
    enabled = enabled,
    pressedScale = pressedScale,
    shape = shape,
    onLongClick = onLongClick,
    onClick = onClick,
)

@Composable
fun Modifier.glassBento(
    shape: Shape = DS.radiusBento,
    containerColor: Color = DS.Glass.containerColorHigh(),
    borderColor: Color = DS.Glass.borderColor(),
    elevation: Dp = DS.elevationLow,
): Modifier = coreGlassBento(
    shape = shape,
    containerColor = containerColor,
    borderColor = borderColor,
    elevation = elevation,
)

@Composable
fun Modifier.glassPill(
    containerColor: Color = DS.Glass.containerColorHigh(0.80f),
    borderColor: Color = DS.Glass.borderColor(0.30f),
): Modifier = coreGlassPill(
    containerColor = containerColor,
    borderColor = borderColor,
)

/**
 * Shared scroll-driven fold state for top app bars across all tabs.
 */
@Stable
class TopBarFoldState(
    val nestedScrollConnection: NestedScrollConnection,
    private val visibilityState: androidx.compose.runtime.MutableState<Boolean>,
) {
    val isVisible: Boolean get() = visibilityState.value
    fun reset() {
        visibilityState.value = true
    }
}

/**
 * Remembers a [TopBarFoldState] that folds the top bar after scrolling down [foldThreshold]
 * and unfolds after scrolling up [unfoldThreshold], ignoring horizontal pager swipes.
 */
@Composable
fun rememberTopBarFoldState(
    foldThreshold: Dp = 80.dp,
    unfoldThreshold: Dp = 48.dp,
    enabled: Boolean = true,
): TopBarFoldState {
    val density = LocalDensity.current
    val foldPx = remember(density, foldThreshold) { with(density) { foldThreshold.toPx() } }
    val unfoldPx = remember(density, unfoldThreshold) { with(density) { unfoldThreshold.toPx() } }
    val visibleState = rememberSaveable { mutableStateOf(true) }
    var scrollAcc by remember { mutableFloatStateOf(0f) }

    val connection = remember(foldPx, unfoldPx, enabled) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!enabled) return Offset.Zero
                val dy = when {
                    consumed.y != 0f -> consumed.y
                    source == NestedScrollSource.UserInput && available.y > 0f && !visibleState.value -> available.y
                    else -> 0f
                }
                if (dy == 0f || abs(dy) <= abs(consumed.x)) return Offset.Zero
                if (dy < 0f) {
                    if (scrollAcc > 0f) scrollAcc = 0f
                    scrollAcc = (scrollAcc + dy).coerceAtLeast(-foldPx * 1.5f)
                    if (scrollAcc <= -foldPx) {
                        visibleState.value = false
                    }
                } else {
                    if (scrollAcc < 0f) scrollAcc = 0f
                    scrollAcc = (scrollAcc + dy).coerceAtMost(unfoldPx * 1.5f)
                    if (scrollAcc >= unfoldPx) {
                        visibleState.value = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    return remember(connection, visibleState) {
        if (!enabled && !visibleState.value) {
            visibleState.value = true
        }
        TopBarFoldState(
            nestedScrollConnection = connection,
            visibilityState = visibleState,
        )
    }
}

/**
 * Wraps a top bar in a smooth vertical fold/unfold [AnimatedVisibility] with subtle drawer glide.
 */
@Composable
fun FoldingTopBar(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = DS.Motion.fold(),
        ) + slideInVertically(
            animationSpec = DS.Motion.fold(),
            initialOffsetY = { -it / 5 },
        ) + fadeIn(animationSpec = DS.Motion.fast()),
        exit = shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = DS.Motion.fold(),
        ) + slideOutVertically(
            animationSpec = DS.Motion.fold(),
            targetOffsetY = { -it / 5 },
        ) + fadeOut(animationSpec = DS.Motion.fast()),
    ) {
        content()
    }
}
