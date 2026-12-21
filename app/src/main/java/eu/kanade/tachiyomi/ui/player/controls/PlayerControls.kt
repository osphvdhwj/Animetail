/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls

import dev.chrisbanes.haze.hazeSource

import tachiyomi.presentation.core.design.LocalHazeState

import eu.kanade.presentation.components.AdaptiveSheet

import android.content.res.Configuration
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.screen.player.custombutton.getButtons
import eu.kanade.presentation.theme.playerRippleConfiguration
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.Dialogs
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.PlayerUpdates
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.VideoAspect
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.openDlnaControls
import eu.kanade.tachiyomi.ui.player.controls.components.BrightnessOverlay
import eu.kanade.tachiyomi.ui.player.controls.components.BrightnessSlider
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface
import eu.kanade.tachiyomi.ui.player.controls.components.LocalHidePlayerButtonsBackground
import eu.kanade.tachiyomi.ui.player.controls.components.NextEpisodeAutoplayCard
import eu.kanade.tachiyomi.ui.player.controls.components.SeekPlayerUpdate
import eu.kanade.tachiyomi.ui.player.controls.components.SeekbarWithTimers
import eu.kanade.tachiyomi.ui.player.controls.components.SlideToUnlock
import eu.kanade.tachiyomi.ui.player.controls.components.SpeedPlayerUpdate
import eu.kanade.tachiyomi.ui.player.controls.components.TextPlayerUpdate
import eu.kanade.tachiyomi.ui.player.controls.components.ThumbnailPreview
import eu.kanade.tachiyomi.ui.player.controls.components.VolumeSlider
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.toFixed
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.utils.PlayerWindowLayout
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.entries.anime.LocalAnimeSource

@Suppress("CompositionLocalAllowlist")
val LocalPlayerButtonsClickEvent = staticCompositionLocalOf { {} }

@Composable
fun PlayerControls(
    viewModel: PlayerViewModel,
    castManager: CastManager,
    windowLayout: StateFlow<PlayerWindowLayout>,
    onBackPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout by windowLayout.collectAsState()
    var showCastSheet by remember { mutableStateOf(false) }
    val playerActivity = LocalContext.current as PlayerActivity
    var localQueueItems by remember { mutableStateOf(playerActivity.getLocalPlaybackQueue()) }
    val localQueueVersion by playerActivity.localPlaybackQueueVersion.collectAsState()
    LaunchedEffect(localQueueVersion) { localQueueItems = playerActivity.getLocalPlaybackQueue() }
    val currentLocalQueuePosition by playerActivity.localPlaybackQueuePosition.collectAsState()
    val latestLocalQueueItems by rememberUpdatedState(localQueueItems)
    var draggedLocalQueueUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var localQueueDragDistance by remember { mutableStateOf(0f) }
    val localQueueDragThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    var showLocalQueueSheet by remember { mutableStateOf(false) }
    var selectedLocalQueueUris by remember { mutableStateOf<Set<android.net.Uri>>(emptySet()) }
    val castState by castManager.castState.collectAsState()
    val dlnaConnected = rememberConnectedCast() == ConnectedCast.DLNA

    val hazeState = LocalHazeState.current
    val spacing = MaterialTheme.padding
    val playerPreferences = remember { appGraph.playerPreferences }
    val gesturePreferences = remember { appGraph.gesturePreferences }
    val audioPreferences = remember { appGraph.audioPreferences }
    val subtitlePreferences = remember { appGraph.subtitlePreferences }
    val interactionSource = remember { MutableInteractionSource() }
    var gestureViewportSize by remember { mutableStateOf(IntSize.Zero) }
    val viewportWidthPx = gestureViewportSize.width.toFloat()
    val viewportHeightPx = gestureViewportSize.height.toFloat()
    val panStep = viewportWidthPx * 0.1f
    val hasGestureViewport = viewportWidthPx > 1f && viewportHeightPx > 1f
    val controlsShown by viewModel.controlsShown.collectAsState()
    val sheetShown by viewModel.sheetShown.collectAsState()
    val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
    val aspectRatio by playerPreferences.aspectState().collectAsState()
    val areControlsLocked by viewModel.areControlsLocked.collectAsState()
    val seekBarShown by viewModel.seekBarShown.collectAsState()
    val isSendingToCast by castManager.isLoading.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingEpisode by viewModel.isLoadingEpisode.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val position by viewModel.pos.collectAsState()
    val seekPosition by viewModel.seekPosition.collectAsState()
    val isSeeking by viewModel.isSeeking.collectAsState()
    val paused by viewModel.paused.collectAsState()
    val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
    val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
    val showDoubleTapOvals by playerPreferences.showDoubleTapOvals().collectAsState()
    val showSeekIcon by playerPreferences.showSeekIcon().collectAsState()
    val showSeekTime by playerPreferences.showSeekTimeWhileSeeking().collectAsState()
    val seekText by viewModel.seekText.collectAsState()
    val currentChapter by viewModel.currentChapter.collectAsState()
    val indexedChapters by viewModel.chapters.collectAsState()
    val currentBrightness by viewModel.currentBrightness.collectAsState()
    val nightModeEnabled by viewModel.nightModeEnabled.collectAsState()
    val videoZoomScale by viewModel.videoZoomScale.collectAsState()
    val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()
    val abLoopState by viewModel.abLoopState.collectAsState()
    val loopFileEnabled by viewModel.loopFileEnabled.collectAsState()
    val mirrorHorizontal by viewModel.mirrorHorizontal.collectAsState()
    val flipVertical by viewModel.flipVertical.collectAsState()

    val playerTimeToDisappear by playerPreferences.playerTimeToDisappear().collectAsState()
    var resetControls by remember { mutableStateOf(true) }

    val customButtons by viewModel.customButtons.collectAsState()
    val customButton by viewModel.primaryButton.collectAsState()

    val chapters = remember(indexedChapters) {
        indexedChapters.map { it.toSegment() }.toImmutableList()
    }

    LaunchedEffect(currentPlayerUpdate, aspectRatio) {
        if (currentPlayerUpdate is PlayerUpdates.DoubleSpeed || currentPlayerUpdate is PlayerUpdates.None) {
            return@LaunchedEffect
        }
        delay(2000)
        viewModel.playerUpdate.update { PlayerUpdates.None }
    }
    val moreSheetMessage = (currentPlayerUpdate as? PlayerUpdates.ShowText)?.value
        .takeIf { sheetShown == Sheets.More }

    LaunchedEffect(
        controlsShown,
        paused,
        isSeeking,
        resetControls,
        areControlsLocked,
    ) {
        if (controlsShown && (areControlsLocked || (!paused && !isSeeking))) {
            delay(playerTimeToDisappear.toLong())
            viewModel.hideControls()
        }
    }

    val reduceMotion by playerPreferences.reduceMotion().collectAsState()
    val hideButtonsBackground by playerPreferences.hidePlayerButtonsBackground().collectAsState()
    val seekbarStyle by playerPreferences.seekbarStyle().collectAsState()
    val decoder by viewModel.currentDecoder.collectAsState()
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val buttonSize = if (isPortrait) DS.Size.touchTarget else DS.Size.playerControlButton

    val baseScheme = MaterialTheme.colorScheme
    val isSystemDark = isSystemInDarkTheme()
    val mpvExPlayerScheme = remember(baseScheme, isSystemDark) {
        if (isSystemDark) {
            baseScheme.copy(
                surfaceContainer = Color(0xFF1E1B24),
                surfaceContainerHigh = Color(0xFF28232E),
                surfaceContainerHighest = Color(0xFF332D3B),
                onSurface = Color.White,
                outlineVariant = Color(0xFF938F99),
            )
        } else {
            baseScheme.copy(
                surface = Color(0xFF141218),
                surfaceContainer = Color(0xFF1E1B24),
                surfaceContainerHigh = Color(0xFF28232E),
                surfaceContainerHighest = Color(0xFF332D3B),
                onSurface = Color.White,
                onSurfaceVariant = Color(0xFFCAC4D0),
                outlineVariant = Color(0xFF938F99),
            )
        }
    }

    val transparentOverlay by animateFloatAsState(
        targetValue = if (controlsShown && !areControlsLocked) .8f else 0f,
        animationSpec = if (reduceMotion) DS.Motion.fast() else playerControlsExitAnimationSpec(),
        label = "controls_transparent_overlay",
    )

    // Render dimming + night comfort tint underneath HUD/sheets/dialogs so only the video dims.
    BrightnessOverlay(
        brightness = currentBrightness,
        nightMode = nightModeEnabled,
    )

    // Match GestureHandler's safe-gesture-inset viewport so button pans use the same pixel basis.
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeGestures)
            .onSizeChanged { gestureViewportSize = it },
    )
    GestureHandler(
        viewModel = viewModel,
        interactionSource = interactionSource,
    )
    DoubleTapToSeekOvals(
        doubleTapSeekAmount,
        seekText,
        showDoubleTapOvals,
        showSeekIcon,
        showSeekTime,
        interactionSource,
    )
    MaterialTheme(colorScheme = mpvExPlayerScheme) {
    CompositionLocalProvider(
        LocalRippleConfiguration provides playerRippleConfiguration,
        LocalPlayerButtonsClickEvent provides { resetControls = !resetControls },
        LocalContentColor provides Color.White,
        LocalHidePlayerButtonsBackground provides hideButtonsBackground,
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Ltr,
        ) {
            // In tabletop the controls take the pane below the hinge; the video stays above it.
            val controlsTop = with(LocalDensity.current) { layout.tabletop?.controlsTopPx?.toDp() } ?: 0.dp
            ConstraintLayout(
                modifier = modifier
                    .fillMaxSize()
                    .then(hazeState?.let { Modifier.hazeSource(state = it) } ?: Modifier)
                    .background(
                        Brush.verticalGradient(
                            Pair(0f, Color.Black),
                            Pair(.2f, Color.Transparent),
                            Pair(.7f, Color.Transparent),
                            Pair(1f, Color.Black),
                        ),
                        alpha = transparentOverlay,
                    )
                    .windowInsetsPadding(
                        WindowInsets.displayCutout
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
                    )
                    .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.extraSmall),
            ) {
                val (
                    topLeftControls, topRightControls, castButton,
                    volumeSlider, brightnessSlider, speedSlider,
                    unlockControlsButton,
                    bottomRightControls, bottomLeftControls,
                    centerControls, thumbnail, seekbar, playerUpdates,
                    nextEpisodeAutoplay, statusBadges,
                ) = createRefs()

                val hasPreviousEpisode by viewModel.hasPreviousEpisode.collectAsState()
                val hasNextEpisode by viewModel.hasNextEpisode.collectAsState()
                val playlist by viewModel.currentPlaylist.collectAsState()
                val currentEpisode by viewModel.currentEpisode.collectAsState()
                var isAutoplayDismissed by remember(currentEpisode?.id) { mutableStateOf(false) }
                val remainingSeconds = (duration - position).toInt()
                val isNearEnd = duration > 45f && remainingSeconds in 1..20
                val showAutoplayCard = hasNextEpisode && isNearEnd && !isAutoplayDismissed && !areControlsLocked

                val nextEpisodeName = remember(playlist, currentEpisode) {
                    val currentIndex = playlist.indexOfFirst { it.id == currentEpisode?.id }
                    if (currentIndex != -1 && currentIndex + 1 < playlist.size) {
                        playlist[currentIndex + 1].name
                    } else "Next Episode"
                }

                val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
                val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
                val isSpeedSliderShown by viewModel.isSpeedSliderShown.collectAsState()
                val swipeSpeed by viewModel.playbackSpeed.collectAsState()
                val brightness by viewModel.currentBrightness.collectAsState()
                val volume by viewModel.currentVolume.collectAsState()
                val mpvVolume by viewModel.currentMPVVolume.collectAsState()
                val swapVolumeAndBrightness by gesturePreferences.swapVolumeBrightness().collectAsState()

                LaunchedEffect(volume, mpvVolume, isVolumeSliderShown) {
                    delay(2000)
                    if (isVolumeSliderShown) viewModel.isVolumeSliderShown.update { false }
                }
                LaunchedEffect(brightness, isBrightnessSliderShown) {
                    delay(2000)
                    if (isBrightnessSliderShown) viewModel.isBrightnessSliderShown.update { false }
                }
                LaunchedEffect(swipeSpeed, isSpeedSliderShown) {
                    delay(2000)
                    if (isSpeedSliderShown) viewModel.isSpeedSliderShown.update { false }
                }
                AnimatedVisibility(
                    isBrightnessSliderShown,
                    enter =
                    if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) {
                            if (swapVolumeAndBrightness) -it else it
                        } +
                            fadeIn(
                                playerControlsEnterAnimationSpec(),
                            )
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit =
                    if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) {
                            if (swapVolumeAndBrightness) -it else it
                        } +
                            fadeOut(
                                playerControlsExitAnimationSpec(),
                            )
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(brightnessSlider) {
                        if (swapVolumeAndBrightness) {
                            start.linkTo(parent.start, spacing.medium)
                        } else {
                            end.linkTo(parent.end, spacing.medium)
                        }
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    BrightnessSlider(
                        brightness = brightness,
                        positiveRange = 0f..1f,
                        negativeRange = 0f..0.75f,
                        onValueChange = { viewModel.changeBrightnessTo(it) },
                    )
                }

                AnimatedVisibility(
                    isVolumeSliderShown,
                    enter =
                    if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) {
                            if (swapVolumeAndBrightness) it else -it
                        } +
                            fadeIn(
                                playerControlsEnterAnimationSpec(),
                            )
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit =
                    if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) {
                            if (swapVolumeAndBrightness) it else -it
                        } +
                            fadeOut(
                                playerControlsExitAnimationSpec(),
                            )
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(volumeSlider) {
                        if (swapVolumeAndBrightness) {
                            end.linkTo(parent.end, spacing.medium)
                        } else {
                            start.linkTo(parent.start, spacing.medium)
                        }
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    val boostCap by audioPreferences.volumeBoostCap().collectAsState()
                    val displayVolumeAsPercentage by playerPreferences.displayVolPer().collectAsState()
                    VolumeSlider(
                        volume = volume,
                        mpvVolume = mpvVolume,
                        range = 0..viewModel.maxVolume,
                        boostRange = if (boostCap > 0) 0..audioPreferences.volumeBoostCap().get() else null,
                        displayAsPercentage = displayVolumeAsPercentage,
                        onValueChange = { target ->
                            if (target <= 100f) {
                                viewModel.changeVolumeTo((target.coerceIn(0f, 100f) / 100f * viewModel.maxVolume).roundToInt())
                                viewModel.changeMPVVolumeTo(100)
                            } else {
                                viewModel.changeVolumeTo(viewModel.maxVolume)
                                viewModel.changeMPVVolumeTo(target.roundToInt())
                            }
                        },
                    )
                }

                val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
                val isHoldingSpeed by viewModel.isHoldingSpeed.collectAsState()
                val isHoldSpeedLocked by viewModel.isHoldSpeedLocked.collectAsState()
                val aspectRatio by playerPreferences.aspectState().collectAsState()
                val hasZoomBadge = kotlin.math.abs(videoZoomScale - 1f) > 0.03f
                val hasSleepBadge = sleepTimerTimeRemaining > 0
                val hasLocalQueue = localQueueItems.size > 1
                val hasStatusBadges = hasZoomBadge || hasSleepBadge || hasLocalQueue
                val areTopControlsVisible = controlsShown && !areControlsLocked
                LaunchedEffect(currentPlayerUpdate, aspectRatio, isHoldingSpeed) {
                    if (currentPlayerUpdate is PlayerUpdates.None) return@LaunchedEffect
                    if (currentPlayerUpdate is PlayerUpdates.DoubleSpeed && isHoldingSpeed) {
                        return@LaunchedEffect
                    }
                    delay(1800)
                    if (!isHoldingSpeed || currentPlayerUpdate !is PlayerUpdates.DoubleSpeed) {
                        viewModel.playerUpdate.update { PlayerUpdates.None }
                    }
                }
                AnimatedVisibility(
                    visible = currentPlayerUpdate !is PlayerUpdates.None || gestureSeekAmount != null,
                    enter = fadeIn(DS.Motion.fast()) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = DS.Motion.emphasized(),
                    ),
                    exit = fadeOut(DS.Motion.fast()) + scaleOut(targetScale = 0.94f),
                    modifier = Modifier.constrainAs(playerUpdates) {
                        linkTo(parent.start, parent.end)
                        when {
                            areTopControlsVisible && hasStatusBadges -> top.linkTo(statusBadges.bottom, spacing.small)
                            areTopControlsVisible -> top.linkTo(topRightControls.bottom, spacing.small)
                            else -> top.linkTo(parent.top, if (isPortrait) DS.Spacing.xxxl else 64.dp)
                        }
                    },
                ) {
                    val seekDelta = gestureSeekAmount
                    if (seekDelta != null) {
                        SeekPlayerUpdate(
                            currentTime = seekDelta.first.toFloat(),
                            delta = seekDelta.second.toFloat(),
                            duration = duration,
                        )
                    } else {
                        when (val update = currentPlayerUpdate) {
                            is PlayerUpdates.DoubleSpeed -> SpeedPlayerUpdate(
                                speed = update.speed,
                                isLocked = isHoldSpeedLocked,
                                onToggleLock = {
                                    if (isHoldSpeedLocked) {
                                        viewModel.unlockHoldSpeed()
                                    } else {
                                        viewModel.lockHoldSpeed()
                                    }
                                },
                            )
                            is PlayerUpdates.AspectRatio -> TextPlayerUpdate(stringResource(aspectRatio.titleRes))
                            is PlayerUpdates.ShowText -> TextPlayerUpdate(update.value)
                            is PlayerUpdates.ShowTextResource -> TextPlayerUpdate(stringResource(update.textResource))
                            else -> {}
                        }
                    }
                }

                AnimatedVisibility(
                    visible = controlsShown && areControlsLocked,
                    enter = fadeIn(playerControlsEnterAnimationSpec()),
                    exit = fadeOut(playerControlsExitAnimationSpec()),
                    modifier = Modifier.constrainAs(unlockControlsButton) {
                        bottom.linkTo(parent.bottom, spacing.extraLarge)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                    },
                ) {
                    SlideToUnlock(
                        onUnlock = { viewModel.unlockControls() },
                    )
                }
                AnimatedVisibility(
                    visible =
                    ((controlsShown && !areControlsLocked) || gestureSeekAmount != null) ||
                        isLoading ||
                        isLoadingEpisode,
                    enter = fadeIn(playerControlsEnterAnimationSpec()),
                    exit = fadeOut(playerControlsExitAnimationSpec()),
                    modifier = Modifier.constrainAs(centerControls) {
                        end.linkTo(parent.absoluteRight)
                        start.linkTo(parent.absoluteLeft)
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    },
                ) {
                    val showLoadingCircle by playerPreferences.showLoadingCircle().collectAsState()
                    MiddlePlayerControls(
                        hasPrevious = hasPreviousEpisode,
                        onSkipPrevious = { viewModel.changeEpisode(true) },
                        hasNext = hasNextEpisode,
                        onSkipNext = { viewModel.changeEpisode(false) },
                        isLoading = isLoading,
                        isLoadingEpisode = isLoadingEpisode,
                        controlsShown = controlsShown,
                        areControlsLocked = areControlsLocked,
                        showLoadingCircle = showLoadingCircle,
                        paused = paused,
                        gestureSeekAmount = gestureSeekAmount,
                        onPlayPauseClick = viewModel::pauseUnpause,
                        enter = fadeIn(playerControlsEnterAnimationSpec()),
                        exit = fadeOut(playerControlsExitAnimationSpec()),
                    )
                }

                AnimatedVisibility(
                    visible = (controlsShown || seekBarShown) && !areControlsLocked,
                    enter = if (!reduceMotion) {
                        slideInVertically(playerControlsEnterAnimationSpec()) { it } +
                            fadeIn(playerControlsEnterAnimationSpec())
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit = if (!reduceMotion) {
                        slideOutVertically(playerControlsExitAnimationSpec()) { it } +
                            fadeOut(playerControlsExitAnimationSpec())
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(seekbar) {
                        bottom.linkTo(parent.bottom, spacing.medium)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    },
                ) {
                    val invertDuration by playerPreferences.invertDuration().collectAsState()
                    val readAhead by viewModel.readAhead.collectAsState()
                    val preciseSeeking by gesturePreferences.playerSmoothSeek().collectAsState()
                    SeekbarWithTimers(
                        playerPosition = position,
                        seekPosition = seekPosition,
                        isGestureSeeking = gestureSeekAmount != null,
                        isSeeking = isSeeking,
                        duration = duration,
                        readAheadValue = readAhead,
                        onValueChange = {
                            // Set seeking first so asynchronous frame extraction can publish previews.
                            viewModel.updateIsSeeking(true)
                            viewModel.updateSeekPos(it)
                        },
                        onValueChangeFinished = {
                            viewModel.seekTo(it.toInt(), preciseSeeking)
                            viewModel.updatePlayBackPos(it)
                            viewModel.updateIsSeeking(false)
                        },
                        timersInverted = Pair(false, invertDuration),
                        durationTimerOnCLick = { playerPreferences.invertDuration().set(!invertDuration) },
                        positionTimerOnClick = {},
                        chapters = chapters,
                        isPlaying = !paused,
                        controlsVisible = controlsShown,
                        seekbarStyle = seekbarStyle,
                        abLoopA = abLoopState.pointA?.toFloat(),
                        abLoopB = abLoopState.pointB?.toFloat(),
                    )
                }

                val mediaTitle by viewModel.mediaTitle.collectAsState()
                val animeTitle by viewModel.animeTitle.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                            fadeIn(playerControlsEnterAnimationSpec())
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit = if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                            fadeOut(playerControlsExitAnimationSpec())
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(topLeftControls) {
                        top.linkTo(parent.top, spacing.medium)
                        start.linkTo(parent.start)
                        width = Dimension.fillToConstraints
                        end.linkTo(topRightControls.start, spacing.small)
                    },
                ) {
                    TopLeftPlayerControls(
                        animeTitle = animeTitle,
                        mediaTitle = mediaTitle,
                        onTitleClick = { viewModel.showEpisodeListDialog() },
                        onBackClick = onBackPress,
                        buttonSize = buttonSize,
                    )
                }
                // Top right controls
                val autoPlayEnabled by playerPreferences.autoplayEnabled().collectAsState()
                val enableCast by playerPreferences.enableCast().collectAsState()
                val compactPortraitControls by playerPreferences.compactPortraitControls().collectAsState()
                val showDecoderButton by playerPreferences.showDecoderButton().collectAsState()
                val showAutoPlayButton by playerPreferences.showAutoPlayButton().collectAsState()
                val isEpisodeOnline by viewModel.isEpisodeOnline.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                            fadeIn(playerControlsEnterAnimationSpec())
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit = if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                            fadeOut(playerControlsExitAnimationSpec())
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(topRightControls) {
                        top.linkTo(parent.top, spacing.medium)
                        end.linkTo(parent.end)
                    },
                ) {
                    TopRightPlayerControls(
                        autoPlayEnabled = autoPlayEnabled,
                        onToggleAutoPlay = { viewModel.setAutoPlay(it) },
                        onSubtitlesClick = { viewModel.showSheet(Sheets.SubtitleTracks) },
                        onSubtitlesLongClick = { viewModel.showPanel(Panels.SubtitleSettings) },
                        onAudioClick = { viewModel.showSheet(Sheets.AudioTracks) },
                        onAudioLongClick = { viewModel.showPanel(Panels.AudioDelay) },
                        onQualityClick = { viewModel.showSheet(Sheets.QualityTracks) },
                        isEpisodeOnline = isEpisodeOnline,
                        onMoreClick = { viewModel.showSheet(Sheets.More) },
                        onMoreLongClick = { viewModel.showPanel(Panels.VideoFilters) },
                        castState = castState,
                        onCastClick = { showCastSheet = true },
                        isCastEnabled = { enableCast },
                        buttonSize = buttonSize,
                        isPortrait = isPortrait,
                        compactPortraitControls = compactPortraitControls,
                        showDecoderButton = showDecoderButton,
                        showAutoPlayButton = showAutoPlayButton,
                        decoderTitle = decoder.title,
                        onDecoderClick = {
                            val entries = Decoder.entries
                            val next = entries[(entries.indexOf(decoder) + 1) % entries.size]
                            viewModel.updateDecoder(next)
                            viewModel.playerUpdate.update {
                                PlayerUpdates.ShowText("Decoder: ${next.title}")
                            }
                        },
                    )
                }

                // Active feature badges (Zoom reset / Sleep Timer) — only rendered when active
                AnimatedVisibility(
                    visible = controlsShown && !areControlsLocked && (hasZoomBadge || hasSleepBadge || hasLocalQueue),
                    enter = fadeIn(playerControlsEnterAnimationSpec()),
                    exit = fadeOut(playerControlsExitAnimationSpec()),
                    modifier = Modifier.constrainAs(statusBadges) {
                        top.linkTo(topRightControls.bottom, spacing.small)
                        end.linkTo(parent.end)
                    },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasZoomBadge) {
                            ControlsSurface(
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { viewModel.resetVideoTransform() },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                                    modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.compact),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ZoomOutMap,
                                        contentDescription = "Reset zoom",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(DS.Spacing.playerHudHorizontal),
                                    )
                                    Text(
                                        text = "${(videoZoomScale * 100f).toInt()}% • Reset",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        if (hasLocalQueue) {
                            ControlsSurface(
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable {
                                    localQueueItems = playerActivity.getLocalPlaybackQueue()
                                    showLocalQueueSheet = true
                                },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                                    modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.compact),
                                ) {
                                    Text(
                                        text = "Queue • ${localQueueItems.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        if (hasSleepBadge) {
                            ControlsSurface(
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { viewModel.showSheet(Sheets.More) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                                    modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.compact),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = "Sleep timer",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(DS.Spacing.playerHudHorizontal),
                                    )
                                    Text(
                                        text = DateUtils.formatElapsedTime(sleepTimerTimeRemaining.toLong()),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                // Bottom right controls
                val skipIntroButton by viewModel.skipIntroText.collectAsState()
                val customButtonTitle by viewModel.primaryButtonTitle.collectAsState()
                AnimatedVisibility(
                    (controlsShown || skipIntroButton != null) && !areControlsLocked,
                    enter = if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                            fadeIn(playerControlsEnterAnimationSpec())
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit = if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                            fadeOut(playerControlsExitAnimationSpec())
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(bottomRightControls) {
                        bottom.linkTo(seekbar.top, DS.Spacing.compact)
                        end.linkTo(seekbar.end)
                        if (isPortrait) {
                            start.linkTo(seekbar.start)
                            width = Dimension.preferredWrapContent
                        }
                    },
                ) {
                    val activity = LocalContext.current as PlayerActivity
                    BottomRightPlayerControls(
                        mpv = viewModel.mpv,
                        customButton = customButton,
                        customButtonTitle = customButtonTitle,
                        skipIntroButton = skipIntroButton,
                        onPressSkipIntroButton = viewModel::onSkipIntro,
                        isPipAvailable = activity.isPipSupportedAndEnabled,
                        onPipClick = {
                            if (!viewModel.isLoadingEpisode.value) {
                                activity.enterPictureInPictureMode(activity.createPipParams())
                            }
                        },
                        onAspectClick = {
                            viewModel.changeVideoAspect(
                                when (aspectRatio) {
                                    VideoAspect.Fit -> VideoAspect.Stretch
                                    VideoAspect.Stretch -> VideoAspect.Crop
                                    VideoAspect.Crop -> VideoAspect.Fit
                                },
                            )
                        },
                        controlsShown = controlsShown,
                        buttonSize = buttonSize,
                        onFrameStep = viewModel::frameStep,
                        onSnapshotClick = { viewModel.showSheet(Sheets.Screenshot) },
                        onAspectLongClick = {
                            viewModel.resetVideoTransform()
                            viewModel.playerUpdate.update { PlayerUpdates.ShowText("Reset zoom & pan") }
                        },
                        onZoomIn = if (hasGestureViewport) {
                            {
                                viewModel.updateVideoPinchTransform(
                                    zoomFactor = 1.25f,
                                    panDeltaX = 0f,
                                    panDeltaY = 0f,
                                    viewportWidthPx = viewportWidthPx,
                                    viewportHeightPx = viewportHeightPx,
                                )
                            }
                        } else null,
                        onZoomOut = if (hasGestureViewport) {
                            {
                                viewModel.updateVideoPinchTransform(
                                    zoomFactor = 0.8f,
                                    panDeltaX = 0f,
                                    panDeltaY = 0f,
                                    viewportWidthPx = viewportWidthPx,
                                    viewportHeightPx = viewportHeightPx,
                                )
                            }
                        } else null,
                        onPanLeft = if (hasGestureViewport) {
                            {
                                viewModel.updateVideoPinchTransform(
                                    zoomFactor = 1f,
                                    panDeltaX = -panStep,
                                    panDeltaY = 0f,
                                    viewportWidthPx = viewportWidthPx,
                                    viewportHeightPx = viewportHeightPx,
                                )
                            }
                        } else null,
                        onPanRight = if (hasGestureViewport) {
                            {
                                viewModel.updateVideoPinchTransform(
                                    zoomFactor = 1f,
                                    panDeltaX = panStep,
                                    panDeltaY = 0f,
                                    viewportWidthPx = viewportWidthPx,
                                    viewportHeightPx = viewportHeightPx,
                                )
                            }
                        } else null,
                    )
                }

                // Next Episode Autoplay Countdown Card (Jellyfin / Netflix style)
                NextEpisodeAutoplayCard(
                    isVisible = showAutoplayCard,
                    nextEpisodeTitle = nextEpisodeName,
                    countdownSeconds = remainingSeconds,
                    totalSeconds = 20,
                    onPlayNext = {
                        viewModel.changeEpisode(previous = false)
                    },
                    onDismiss = {
                        isAutoplayDismissed = true
                    },
                    modifier = Modifier.constrainAs(nextEpisodeAutoplay) {
                        bottom.linkTo(
                            anchor = if (controlsShown || skipIntroButton != null) {
                                bottomRightControls.top
                            } else {
                                seekbar.top
                            },
                            margin = DS.Spacing.skipPillVertical,
                        )
                        end.linkTo(parent.end)
                    },
                )

                // Bottom left controls
                val playbackSpeed by viewModel.playbackSpeed.collectAsState()
                AnimatedVisibility(
                    controlsShown && !areControlsLocked,
                    enter = if (!reduceMotion) {
                        slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                            fadeIn(playerControlsEnterAnimationSpec())
                    } else {
                        fadeIn(playerControlsEnterAnimationSpec())
                    },
                    exit = if (!reduceMotion) {
                        slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                            fadeOut(playerControlsExitAnimationSpec())
                    } else {
                        fadeOut(playerControlsExitAnimationSpec())
                    },
                    modifier = Modifier.constrainAs(bottomLeftControls) {
                        if (isPortrait) {
                            bottom.linkTo(bottomRightControls.top, DS.Spacing.compact)
                            start.linkTo(seekbar.start)
                            end.linkTo(seekbar.end)
                        } else {
                            bottom.linkTo(seekbar.top, DS.Spacing.compact)
                            start.linkTo(seekbar.start)
                            end.linkTo(bottomRightControls.start, spacing.small)
                        }
                        width = Dimension.fillToConstraints
                    },
                ) {
                    BottomLeftPlayerControls(
                        playbackSpeed,
                        currentChapter = currentChapter?.toSegment(),
                        onLockControls = viewModel::lockControls,
                        onCycleRotation = viewModel::cycleScreenRotations,
                        onPlaybackSpeedChange = {
                            viewModel.mpv.setPropertyDouble("speed", it.toDouble())
                        },
                        onOpenSheet = viewModel::showSheet,
                        buttonSize = buttonSize,
                        loopFileEnabled = loopFileEnabled,
                        onToggleLoopFile = viewModel::toggleLoopFile,
                        abLoopState = abLoopState,
                        onToggleABLoop = viewModel::toggleABLoop,
                        onClearABLoop = viewModel::clearABLoop,
                        holdFor2xButton = {
                            HoldFor2xButton(
                                reduceMotion = reduceMotion,
                                onHoldStart = {
                                    if (viewModel.playbackSpeed.value < 2f && !viewModel.isHoldingSpeed.value) {
                                        viewModel.startHoldSpeed(2f)
                                        true
                                    } else {
                                        false
                                    }
                                },
                                onHoldEnd = { viewModel.stopHoldSpeed() },
                            )
                        },
                    )
                }

                val thumbnailImage by viewModel.thumbnailImage.collectAsState()
                ThumbnailPreview(
                    visible = isSeeking,
                    image = thumbnailImage,
                    positionS = seekPosition.toLong(),
                    durationS = duration.toLong(),
                    chapters = chapters,
                    modifier = Modifier.fillMaxWidth().constrainAs(thumbnail) {
                        bottom.linkTo(seekbar.top, spacing.medium)
                    },
                )
            }
        }

        val dismissSheet by viewModel.dismissSheet.collectAsState()
        val subtitles by viewModel.subtitleTracks.collectAsState()
        val selectedSubtitles by viewModel.selectedSubtitles.collectAsState()
        val audioTracks by viewModel.audioTracks.collectAsState()
        val selectedAudio by viewModel.selectedAudio.collectAsState()
        val isLoadingHosters by viewModel.isLoadingHosters.collectAsState()
        val hosterState by viewModel.hosterState.collectAsState()
        val videoDownload by viewModel.videoDownload.collectAsState()
        val disabledHostersPref by playerPreferences.disabledHosters().collectAsState()
        val disabledHosters = remember(disabledHostersPref) { HosterPriority.parseNames(disabledHostersPref).toSet() }
        val videoOptionOrderPref by playerPreferences.videoOptionPriority().collectAsState()
        val disabledVideoOptionsPref by playerPreferences.disabledVideoOptions().collectAsState()
        val expandedState by viewModel.hosterExpandedList.collectAsState()
        val selectedHosterVideoIndex by viewModel.selectedHosterVideoIndex.collectAsState()
        val speed by viewModel.playbackSpeed.collectAsState()
        val sleepTimerTimeRemainingSheet by viewModel.remainingTime.collectAsState()
        val abLoopStateSheet by viewModel.abLoopState.collectAsState()
        val showSubtitles by subtitlePreferences.screenshotSubtitles().collectAsState()
        val currentSource by viewModel.currentSource.collectAsState()
        val showFailedHosters by playerPreferences.showFailedHosters().collectAsState()
        val emptyHosters by playerPreferences.showEmptyHosters().collectAsState()
        val playerActivity = LocalContext.current as PlayerActivity

        PlayerSheets(
            mpv = viewModel.mpv,
            sheetShown = sheetShown,
            subtitles = subtitles.toImmutableList(),
            selectedSubtitles = selectedSubtitles.toList().toImmutableList(),
            onAddSubtitle = viewModel::addSubtitle,
            onSelectSubtitle = viewModel::selectSub,
            audioTracks = audioTracks.toImmutableList(),
            selectedAudio = selectedAudio,
            onAddAudio = viewModel::addAudio,
            onSelectAudio = viewModel::selectAudio,

            isLoadingHosters = isLoadingHosters,

            hosterState = hosterState,
            expandedState = expandedState,
            selectedVideoIndex = selectedHosterVideoIndex,
            onClickHoster = viewModel::onHosterClicked,
            onClickVideo = viewModel::onVideoClicked,
            onDownloadVideo = viewModel::onVideoDownloadClicked,
            videoDownload = videoDownload,
            onCancelDownload = viewModel::cancelEpisodeDownload,
            onReloadHosters = viewModel::reloadHostersWithoutCache,
            onEditHosterPriority = { viewModel.showSheet(Sheets.HosterPriority) },
            disabledHosters = disabledHosters,
            videoOptionOrder = remember(videoOptionOrderPref) { HosterPriority.parseNames(videoOptionOrderPref) },
            disabledVideoOptions = remember(disabledVideoOptionsPref) {
                HosterPriority.parseNames(disabledVideoOptionsPref).toSet()
            },
            onSaveHosterPriority = { choice ->
                viewModel.updateHosterPriority(choice)
                viewModel.showSheet(Sheets.QualityTracks)
            },
            displayHosters = Pair(showFailedHosters, emptyHosters),

            chapter = currentChapter?.toSegment(),
            chapters = chapters,
            onSeekToChapter = {
                viewModel.selectChapter(it)
                viewModel.dismissSheet()
                viewModel.unpause()
            },
            decoder = decoder,
            onUpdateDecoder = { viewModel.updateDecoder(it) },
            speed = speed,
            onSpeedChange = { viewModel.mpv.setPropertyDouble("speed", it.toFixed(2).toDouble()) },
            sleepTimerTimeRemaining = sleepTimerTimeRemainingSheet,
            onStartSleepTimer = viewModel::startTimer,
            abLoopState = abLoopStateSheet,
            onToggleABLoop = viewModel::toggleABLoop,
            onClearABLoop = viewModel::clearABLoop,
            loopFileEnabled = loopFileEnabled,
            onToggleLoopFile = viewModel::toggleLoopFile,
            mirrorHorizontal = mirrorHorizontal,
            onToggleMirrorHorizontal = { viewModel.toggleMirrorHorizontal(playerActivity.player) },
            flipVertical = flipVertical,
            onToggleFlipVertical = { viewModel.toggleFlipVertical(playerActivity.player) },
            nightModeEnabled = nightModeEnabled,
            onToggleNightMode = viewModel::toggleNightMode,
            onFrameStep = viewModel::frameStep,
            getMediaInfo = viewModel::getMediaInfoSnapshot,
            buttons = customButtons.getButtons().toImmutableList(),

            isLocalSource = currentSource?.id == LocalAnimeSource.ID,
            showSubtitles = showSubtitles,
            onToggleShowSubtitles = { subtitlePreferences.screenshotSubtitles().set(it) },
            cachePath = viewModel.cachePath,
            onSetAsArt = viewModel::setAsArt,
            onShare = { viewModel.shareImage(it, viewModel.pos.value.toInt()) },
            onSave = { viewModel.saveImage(it, viewModel.pos.value.toInt()) },
            takeScreenshot = viewModel::takeScreenshot,
            onDismissScreenshot = {
                viewModel.showSheet(Sheets.None)
                viewModel.unpause()
            },
            onOpenPanel = viewModel::showPanel,
            onDismissRequest = { viewModel.showSheet(Sheets.None) },
            dismissSheet = dismissSheet,
        )
        moreSheetMessage?.let { message ->
            Box(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(spacing.medium),
                contentAlignment = Alignment.TopCenter,
            ) {
                Snackbar(
                    modifier = Modifier.widthIn(max = 420.dp).semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(message)
                }
            }
        }
        val panel by viewModel.panelShown.collectAsState()
        PlayerPanels(
            mpv = viewModel.mpv,
            panelShown = panel,
            onDismissRequest = { viewModel.showPanel(Panels.None) },
        )

        val dialog by viewModel.dialogShown.collectAsState()
        val anime by viewModel.currentAnime.collectAsState()
        val playlist by viewModel.currentPlaylist.collectAsState()

        PlayerDialogs(
            dialogShown = dialog,
            episodeDisplayMode = anime?.displayMode,
            episodeList = playlist,
            currentEpisodeIndex = viewModel.getCurrentEpisodeIndex(),
            dateRelativeTime = viewModel.relativeTime,
            dateFormat = viewModel.dateFormat,
            onBookmarkClicked = viewModel::bookmarkEpisode,
            onFillermarkClicked = viewModel::fillermarkEpisode,
            onEpisodeClicked = {
                viewModel.showDialog(Dialogs.None)
                playerActivity.changeEpisode(it)
            },
            onDismissRequest = { viewModel.showDialog(Dialogs.None) },
        )
    }

    if (showLocalQueueSheet) {
        AdaptiveSheet(onDismissRequest = {
            showLocalQueueSheet = false
            selectedLocalQueueUris = emptySet()
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .padding(bottom = MaterialTheme.padding.large),
            ) {
                Text(
                    text = "Playback queue",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                )
                Text(
                    text = "${localQueueItems.size} videos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                )
                Text(
                    text = "Hold and drag a video to change its position.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            selectedLocalQueueUris = if (selectedLocalQueueUris.size == localQueueItems.size) {
                                emptySet()
                            } else {
                                localQueueItems.toSet()
                            }
                        },
                    ) {
                        Text(if (selectedLocalQueueUris.size == localQueueItems.size) "Deselect all" else "Select all")
                    }
                    TextButton(
                        enabled = selectedLocalQueueUris.isNotEmpty(),
                        onClick = {
                            localQueueItems.indices
                                .filter { localQueueItems[it] in selectedLocalQueueUris }
                                .sortedDescending()
                                .forEach { playerActivity.removeLocalPlaybackQueueItem(it) }
                            localQueueItems = playerActivity.getLocalPlaybackQueue()
                            selectedLocalQueueUris = emptySet()
                            if (localQueueItems.isEmpty()) showLocalQueueSheet = false
                        },
                    ) {
                        Text("Remove selected (" + selectedLocalQueueUris.size + ")")
                    }
                    TextButton(
                        enabled = localQueueItems.size > 1,
                        onClick = {
                            val currentIndex = currentLocalQueuePosition
                                .takeIf { it in localQueueItems.indices } ?: 0
                            for (index in localQueueItems.lastIndex downTo currentIndex + 1) {
                                playerActivity.removeLocalPlaybackQueueItem(index)
                            }
                            localQueueItems = playerActivity.getLocalPlaybackQueue()
                            selectedLocalQueueUris = selectedLocalQueueUris.intersect(localQueueItems.toSet())
                        },
                    ) {
                        Text("Clear upcoming")
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 440.dp)) {
                    itemsIndexed(localQueueItems, key = { _, uri -> uri.toString() }) { index, uri ->
                        val isCurrent = index == currentLocalQueuePosition
                        val isDragging = draggedLocalQueueUri == uri
                        val queueMetadata = remember(uri, localQueueVersion) {
                            playerActivity.getLocalPlaybackQueueMetadata(uri)
                        }
                        val moveUpLabel = stringResource(MR.strings.action_move_up)
                        val moveDownLabel = stringResource(MR.strings.action_move_down)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLocalQueueUris = if (uri in selectedLocalQueueUris) {
                                        selectedLocalQueueUris - uri
                                    } else {
                                        selectedLocalQueueUris + uri
                                    }
                                }
                                .semantics {
                                    role = Role.Checkbox
                                    toggleableState = ToggleableState(uri in selectedLocalQueueUris)
                                    customActions = listOf(
                                        CustomAccessibilityAction(
                                            label = moveUpLabel,
                                            action = {
                                                val currentIndex = localQueueItems.indexOf(uri)
                                                if (currentIndex <= 0) {
                                                    false
                                                } else {
                                                    localQueueItems = playerActivity.moveLocalPlaybackQueueItem(currentIndex, currentIndex - 1)
                                                    true
                                                }
                                            },
                                        ),
                                        CustomAccessibilityAction(
                                            label = moveDownLabel,
                                            action = {
                                                val currentIndex = localQueueItems.indexOf(uri)
                                                if (currentIndex < 0 || currentIndex >= localQueueItems.lastIndex) {
                                                    false
                                                } else {
                                                    localQueueItems = playerActivity.moveLocalPlaybackQueueItem(currentIndex, currentIndex + 1)
                                                    true
                                                }
                                            },
                                        ),
                                    )
                                }
                                .background(
                                    color = if (isDragging) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .pointerInput(uri) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedLocalQueueUri = uri
                                            localQueueDragDistance = 0f
                                        },
                                        onDragEnd = {
                                            draggedLocalQueueUri = null
                                            localQueueDragDistance = 0f
                                        },
                                        onDragCancel = {
                                            draggedLocalQueueUri = null
                                            localQueueDragDistance = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggedLocalQueueUri != uri) return@detectDragGesturesAfterLongPress
                                            localQueueDragDistance += dragAmount.y
                                            var workingQueue = latestLocalQueueItems
                                            while (localQueueDragDistance >= localQueueDragThreshold) {
                                                val currentIndex = workingQueue.indexOf(uri)
                                                if (currentIndex < 0 || currentIndex >= workingQueue.lastIndex) {
                                                    localQueueDragDistance = 0f
                                                    break
                                                }
                                                workingQueue = playerActivity.moveLocalPlaybackQueueItem(currentIndex, currentIndex + 1)
                                                localQueueItems = workingQueue
                                                localQueueDragDistance -= localQueueDragThreshold
                                            }
                                            while (localQueueDragDistance <= -localQueueDragThreshold) {
                                                val currentIndex = workingQueue.indexOf(uri)
                                                if (currentIndex <= 0) {
                                                    localQueueDragDistance = 0f
                                                    break
                                                }
                                                workingQueue = playerActivity.moveLocalPlaybackQueueItem(currentIndex, currentIndex - 1)
                                                localQueueItems = workingQueue
                                                localQueueDragDistance += localQueueDragThreshold
                                            }
                                        },
                                    )
                                }
                                .padding(vertical = MaterialTheme.padding.extraSmall, horizontal = MaterialTheme.padding.extraSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = uri in selectedLocalQueueUris,
                                onCheckedChange = { checked ->
                                    selectedLocalQueueUris = if (checked) {
                                        selectedLocalQueueUris + uri
                                    } else {
                                        selectedLocalQueueUris - uri
                                    }
                                },
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = buildString {
                                        append(if (isCurrent) "▶ " else "")
                                        append(index + 1)
                                        append(". ")
                                        append(uri.lastPathSegment?.substringAfterLast('/') ?: uri)
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = buildString {
                                        append(if (isCurrent) "Playing" else "Local video")
                                        if (queueMetadata.isNotBlank()) append(" • ").append(queueMetadata)
                                        if (isCurrent && duration > 0f) {
                                            append(" • ")
                                            append(DateUtils.formatElapsedTime(position.toLong().coerceAtLeast(0)))
                                            append(" / ")
                                            append(DateUtils.formatElapsedTime(duration.toLong().coerceAtLeast(0)))
                                        }
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (isCurrent && duration > 0f) {
                                    val queueProgress = (position / duration).coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 3.dp)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant,
                                                RoundedCornerShape(50),
                                            ),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(queueProgress)
                                                .heightIn(min = 3.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(50),
                                                ),
                                        )
                                    }
                                }
                            }
                            TextButton(
                                enabled = index > 0,
                                onClick = {
                                    localQueueItems = playerActivity.moveLocalPlaybackQueueItem(index, index - 1)
                                },
                            ) { Text("↑") }
                            TextButton(
                                enabled = index < localQueueItems.lastIndex,
                                onClick = {
                                    localQueueItems = playerActivity.moveLocalPlaybackQueueItem(index, index + 1)
                                },
                            ) { Text("↓") }
                            TextButton(
                                onClick = {
                                    localQueueItems = playerActivity.removeLocalPlaybackQueueItem(index)
                                    if (localQueueItems.isEmpty()) showLocalQueueSheet = false
                                },
                            ) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }

    if (showCastSheet) {
        CastSheet(
            castManager = castManager,
            viewModel = viewModel,
            onDismissRequest = { showCastSheet = false },
        )
    }
    }
}

fun <T> playerControlsExitAnimationSpec(): FiniteAnimationSpec<T> = DS.Motion.emphasized()

fun <T> playerControlsEnterAnimationSpec(): FiniteAnimationSpec<T> = DS.Motion.fast()
