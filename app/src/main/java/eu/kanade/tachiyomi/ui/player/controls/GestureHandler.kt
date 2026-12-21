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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.player.components.LeftSideOvalShape
import eu.kanade.presentation.player.components.RightSideOvalShape
import eu.kanade.presentation.theme.playerRippleConfiguration
import eu.kanade.tachiyomi.rust.RustCoreEngine
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.PlayerUpdates
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.DoubleTapSeekTriangles
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.math.abs


@Composable
fun GestureHandler(
    viewModel: PlayerViewModel,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val playerPreferences = remember { appGraph.playerPreferences }
    val gesturePreferences = remember { appGraph.gesturePreferences }
    val audioPreferences = remember { appGraph.audioPreferences }

    val panelShown by viewModel.panelShown.collectAsState()
    val allowGesturesInPanels by playerPreferences.allowGestures().collectAsState()
    val duration by viewModel.duration.collectAsState()
    val position by viewModel.pos.collectAsState()
    val controlsShown by viewModel.controlsShown.collectAsState()
    val areControlsLocked by viewModel.areControlsLocked.collectAsState()
    val seekAmount by viewModel.doubleTapSeekAmount.collectAsState()
    val isSeekingForwards by viewModel.isSeekingForwards.collectAsState()
    var isDoubleTapSeeking by remember { mutableStateOf(false) }

    val gestureVolumeBrightness by gesturePreferences.gestureVolumeBrightness().collectAsState()
    val swapVolumeBrightness by gesturePreferences.swapVolumeBrightness().collectAsState()
    val seekGesture by gesturePreferences.gestureHorizontalSeek().collectAsState()
    val preciseSeeking by gesturePreferences.playerSmoothSeek().collectAsState()
    val showSeekbar by gesturePreferences.showSeekBar().collectAsState()
    val enableHoldToSpeed by gesturePreferences.enableHoldToSpeed().collectAsState()
    val enablePinchToZoom by gesturePreferences.enablePinchToZoom().collectAsState()
    val defaultHoldSpeed by gesturePreferences.defaultHoldSpeed().collectAsState()
    val holdSpeedSteps by gesturePreferences.holdSpeedSteps().collectAsState()
    val holdSpeedOptions = remember(holdSpeedSteps) {
        holdSpeedSteps.split(",").mapNotNull { it.trim().toFloatOrNull() }
            .filter { it in 0.25f..5f }.distinct().sorted()
            .ifEmpty { listOf(0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 3.5f, 4f, 5f) }
    }
    val holdSpeedLocked by viewModel.isHoldSpeedLocked.collectAsState()
    val volumeBoostingCap by audioPreferences.volumeBoostCap().collectAsState()

    val currentVolume by viewModel.currentVolume.collectAsState()
    val currentMPVVolume by viewModel.currentMPVVolume.collectAsState()
    val currentBrightness by viewModel.currentBrightness.collectAsState()
    val haptics = LocalHapticFeedback.current

    var isMultiTouchActive by remember { mutableStateOf(false) }
    var wasPlayerPausedBeforeDrag by remember { mutableStateOf<Boolean?>(null) }

    val latestControlsShown by rememberUpdatedState(controlsShown)
    val latestPosition by rememberUpdatedState(position)
    val latestDuration by rememberUpdatedState(duration)
    val latestVolume by rememberUpdatedState(currentVolume)
    val latestMpvVolume by rememberUpdatedState(currentMPVVolume)
    val latestBrightness by rememberUpdatedState(currentBrightness)
    val latestIsSeekingForwards by rememberUpdatedState(isSeekingForwards)
    val latestSeekAmount by rememberUpdatedState(seekAmount)

    LaunchedEffect(seekAmount) {
        if (seekAmount == 0) return@LaunchedEffect
        delay(800)
        isDoubleTapSeeking = false
        viewModel.updateSeekAmount(0)
        viewModel.updateSeekText(null)
        delay(100)
        viewModel.hideSeekBar()
    }

    fun cleanupTransientGestures() {
        viewModel.stopHoldSpeed(force = true)
        viewModel.unlockHoldSpeed()
        viewModel.gestureSeekAmount.update { null }
        viewModel.updateIsSeeking(false)
        viewModel.hideSeekBar()
        if (wasPlayerPausedBeforeDrag == false) {
            viewModel.unpause()
        }
        wasPlayerPausedBeforeDrag = null
        isDoubleTapSeeking = false
        isMultiTouchActive = false
    }

    LaunchedEffect(areControlsLocked) {
        if (areControlsLocked) {
            cleanupTransientGestures()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cleanupTransientGestures()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeGestures)
            // 1. Unified Orientation-Locked Drag + Multi-Touch Pinch Gesture Arbitration
            .pointerInput(
                areControlsLocked,
                enablePinchToZoom,
                seekGesture,
                enableHoldToSpeed,
                preciseSeeking,
                showSeekbar,
                holdSpeedSteps,
                holdSpeedLocked,
                gestureVolumeBrightness,
                swapVolumeBrightness,
                volumeBoostingCap,
            ) {
                if (areControlsLocked) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val downY = down.position.y
                    var prevSingleY = downY
                    var axisLock = 0 // 0=undecided, 1=horizontal, 2=vertical, 3=multi-touch pinch
                    var pinchEngaged = false
                    var prevDist = 0f

                    var seekStartingPos = 0
                    var seekStartingX = downX
                    var pendingSeekTarget: Int? = null
                    var lastMpvSeekMs = 0L
                    var holdSpeedStartIdx = 0
                    var shouldToggleHoldSpeedLock = false

                    var vertStartY = 0f
                    var mpvVolStartY = 0f
                    var origVol = 0
                    var origMpvVol = 100
                    var origBrightness = 0f

                    fun finishDrag() {
                        if (axisLock == 4 && shouldToggleHoldSpeedLock) {
                            if (holdSpeedLocked) {
                                viewModel.unlockHoldSpeed()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.playerUpdate.update { PlayerUpdates.ShowText("Speed unlocked") }
                            } else {
                                viewModel.lockHoldSpeed()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.playerUpdate.update { PlayerUpdates.ShowText("Speed locked") }
                            }
                        }
                        if (axisLock == 1) {
                            if (viewModel.isHoldingSpeed.value) {
                                viewModel.stopHoldSpeed()
                            } else if (pendingSeekTarget != null) {
                                viewModel.seekTo(pendingSeekTarget!!, preciseSeeking)
                                viewModel.updatePlayBackPos(pendingSeekTarget!!.toFloat())
                                viewModel.gestureSeekAmount.update { null }
                                viewModel.updateIsSeeking(false)
                                viewModel.hideSeekBar()
                                if (wasPlayerPausedBeforeDrag == false) viewModel.unpause()
                                wasPlayerPausedBeforeDrag = null
                            } else {
                                viewModel.gestureSeekAmount.update { null }
                                viewModel.updateIsSeeking(false)
                                viewModel.hideSeekBar()
                                if (wasPlayerPausedBeforeDrag == false) viewModel.unpause()
                                wasPlayerPausedBeforeDrag = null
                            }
                        }
                        isMultiTouchActive = false
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                isMultiTouchActive = true
                                if (axisLock == 1) {
                                    viewModel.gestureSeekAmount.update { null }
                                    viewModel.updateIsSeeking(false)
                                    viewModel.hideSeekBar()
                                    if (wasPlayerPausedBeforeDrag == false) viewModel.unpause()
                                    wasPlayerPausedBeforeDrag = null
                                }
                                axisLock = 3

                                if (enablePinchToZoom) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val p0 = pressed[0].position
                                    val p1 = pressed[1].position
                                    val dist = kotlin.math.hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat()

                                    if (!pinchEngaged && prevDist > 0f && abs(dist - prevDist) > touchSlop * 0.5f) {
                                        pinchEngaged = true
                                    }
                                    if (pinchEngaged) {
                                        viewModel.updateVideoPinchTransform(
                                            zoomFactor = zoom,
                                            panDeltaX = pan.x,
                                            panDeltaY = pan.y,
                                            viewportWidthPx = size.width.toFloat(),
                                            viewportHeightPx = size.height.toFloat(),
                                        )
                                        val pct = (viewModel.videoZoomScale.value * 100f).toInt()
                                        viewModel.playerUpdate.update { PlayerUpdates.ShowText("$pct%") }
                                        event.changes.forEach { it.consume() }
                                    }
                                    prevDist = dist
                                }
                                continue
                            }

                            val change = pressed.first()
                            if (axisLock == 3) {
                                prevDist = 0f
                                continue
                            }

                            val curX = change.position.x
                            val curY = change.position.y
                            val totalDx = curX - downX
                            val totalDy = curY - downY

                            if (axisLock == 0) {
                                if (viewModel.isHoldingSpeed.value && enableHoldToSpeed && abs(totalDx) > touchSlop * 0.5f) {
                                    axisLock = 1
                                    seekStartingX = curX
                                    val curSpeed = viewModel.mpv.getPropertyDouble("speed")?.toFloat() ?: defaultHoldSpeed
                                    holdSpeedStartIdx = holdSpeedOptions.indices.minByOrNull { idx ->
                                        abs(holdSpeedOptions[idx] - curSpeed)
                                    } ?: 0
                                } else if (seekGesture && abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.15f) {
                                    axisLock = 1
                                    seekStartingX = curX
                                    seekStartingPos = latestPosition.toInt().coerceAtLeast(0)
                                    wasPlayerPausedBeforeDrag = viewModel.paused.value
                                    viewModel.pause()
                                    viewModel.updateIsSeeking(true)
                                } else if ((viewModel.isHoldingSpeed.value || holdSpeedLocked) && abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                    axisLock = 4
                                    shouldToggleHoldSpeedLock = true
                                } else if (gestureVolumeBrightness && abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                    axisLock = 2
                                    prevSingleY = curY
                                    vertStartY = 0f
                                    mpvVolStartY = 0f
                                    origVol = latestVolume
                                    origMpvVol = latestMpvVolume
                                    origBrightness = latestBrightness
                                }
                            }

                            when (axisLock) {
                                1 -> {
                                    change.consume()
                                    if (viewModel.isHoldingSpeed.value && enableHoldToSpeed) {
                                        val newIndex = RustCoreEngine.evaluateHoldSpeedDrag(
                                            startSpeedIdx = holdSpeedStartIdx,
                                            startX = seekStartingX,
                                            curX = curX,
                                            speedsLen = holdSpeedOptions.size,
                                        )
                                        val nextSpeed = holdSpeedOptions[newIndex.coerceIn(holdSpeedOptions.indices)]
                                        val prevSpeed = (viewModel.playerUpdate.value as? PlayerUpdates.DoubleSpeed)?.speed?.toFloat()
                                        if (prevSpeed == null || abs(prevSpeed - nextSpeed) > 0.01f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        viewModel.updateHoldSpeed(nextSpeed)
                                    } else if (seekGesture) {
                                        val effectiveDuration = if (latestDuration > 1f) latestDuration else (seekStartingPos + 3600f)
                                        val dragDelta = curX - change.previousPosition.x
                                        val seekRes = RustCoreEngine.evaluateHorizontalSeekDrag(
                                            startPosSec = seekStartingPos,
                                            currentPosSec = latestPosition,
                                            durationSec = effectiveDuration,
                                            startX = seekStartingX,
                                            curX = curX,
                                            dragAmount = dragDelta,
                                            sensPercent = gesturePreferences.horizontalDragSensitivity().get(),
                                        )
                                        if (seekRes.shouldApply) {
                                            viewModel.gestureSeekAmount.update {
                                                Pair(seekStartingPos, seekRes.deltaFromStartSec)
                                            }
                                            pendingSeekTarget = seekRes.targetSec
                                            viewModel.updateSeekPos(seekRes.targetSec.toFloat())
                                            if (showSeekbar) viewModel.showSeekBar()

                                            val now = android.os.SystemClock.uptimeMillis()
                                            if (now - lastMpvSeekMs >= 140L) {
                                                lastMpvSeekMs = now
                                                viewModel.seekTo(seekRes.targetSec, precise = false)
                                            }
                                        }
                                    }
                                }
                                4 -> {
                                    change.consume()
                                }
                                2 -> {
                                    change.consume()
                                    val deltaY = curY - prevSingleY
                                    prevSingleY = curY
                                    val isBrightness = if (swapVolumeBrightness) {
                                        curX > size.width / 2f
                                    } else {
                                        curX < size.width / 2f
                                    }
                                    val dragRes = RustCoreEngine.evaluateVerticalDrag(
                                        isBrightness = isBrightness,
                                        origBrightness = origBrightness,
                                        origVol = origVol,
                                        origMpvVol = origMpvVol,
                                        curVol = latestVolume,
                                        curMpvVol = latestMpvVolume,
                                        maxVol = viewModel.maxVolume,
                                        boostCap = volumeBoostingCap,
                                        startY = vertStartY,
                                        mpvStartY = mpvVolStartY,
                                        curY = curY,
                                        deltaY = deltaY,
                                        sensPercent = gesturePreferences.verticalDragSensitivity().get(),
                                    )
                                    when (dragRes.mode) {
                                        0 -> {
                                            if (dragRes.initStartY) vertStartY = curY
                                            viewModel.changeBrightnessTo(dragRes.value)
                                            viewModel.displayBrightnessSlider()
                                        }
                                        1 -> {
                                            if (dragRes.initStartY) {
                                                mpvVolStartY = 0f
                                                origMpvVol = latestMpvVolume
                                                vertStartY = curY
                                            }
                                            viewModel.changeVolumeTo(dragRes.value.toInt())
                                            viewModel.displayVolumeSlider()
                                        }
                                        2 -> {
                                            if (dragRes.initMpvStartY) {
                                                vertStartY = 0f
                                                origVol = latestVolume
                                                mpvVolStartY = curY
                                            }
                                            viewModel.changeMPVVolumeTo(dragRes.value.toInt())
                                            viewModel.displayVolumeSlider()
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        finishDrag()
                    }
                }
            }
            // 2. Tap, Double-Tap, Multi-Tap Seek & Long-Press Speed Boost
            .pointerInput(areControlsLocked, enableHoldToSpeed, defaultHoldSpeed, allowGesturesInPanels, panelShown) {
                detectTapGestures(
                    onTap = {
                        if (isMultiTouchActive) return@detectTapGestures
                        if (latestControlsShown) viewModel.hideControls() else viewModel.showControls()
                    },
                    onDoubleTap = {
                        if (areControlsLocked || isDoubleTapSeeking || isMultiTouchActive) return@detectTapGestures
                        when {
                            it.x > size.width * 3 / 5f -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!latestIsSeekingForwards) viewModel.updateSeekAmount(0)
                                viewModel.handleRightDoubleTap()
                                isDoubleTapSeeking = true
                            }
                            it.x < size.width * 2 / 5f -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (latestIsSeekingForwards) viewModel.updateSeekAmount(0)
                                viewModel.handleLeftDoubleTap()
                                isDoubleTapSeeking = true
                            }
                            else -> {
                                viewModel.handleCenterDoubleTap()
                            }
                        }
                    },
                    onPress = {
                        if (panelShown != Panels.None && !allowGesturesInPanels) {
                            viewModel.panelShown.update { Panels.None }
                        }
                        val press = PressInteraction.Press(
                            it.copy(x = if (it.x > size.width * 3 / 5f) it.x - size.width * 0.6f else it.x),
                        )
                        if (!areControlsLocked && !isMultiTouchActive && isDoubleTapSeeking && latestSeekAmount != 0) {
                            when {
                                it.x > size.width * 3 / 5f -> {
                                    if (!latestIsSeekingForwards) viewModel.updateSeekAmount(0)
                                    viewModel.handleRightDoubleTap()
                                }
                                it.x < size.width * 2 / 5f -> {
                                    if (latestIsSeekingForwards) viewModel.updateSeekAmount(0)
                                    viewModel.handleLeftDoubleTap()
                                }
                                else -> {
                                    isDoubleTapSeeking = false
                                    viewModel.handleCenterDoubleTap()
                                }
                            }
                        } else {
                            isDoubleTapSeeking = false
                        }
                        interactionSource.emit(press)
                        try {
                            tryAwaitRelease()
                        } finally {
                            viewModel.stopHoldSpeed()
                            interactionSource.emit(PressInteraction.Release(press))
                        }
                    },
                    onLongPress = {
                        if (areControlsLocked || isMultiTouchActive) return@detectTapGestures
                        if (!viewModel.isHoldingSpeed.value) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!viewModel.paused.value && enableHoldToSpeed) {
                                viewModel.startHoldSpeed(defaultHoldSpeed)
                            } else if (viewModel.paused.value) {
                                viewModel.sheetShown.update { Sheets.Screenshot }
                            }
                        }
                    },
                )
            },
    )
}

@Composable
fun DoubleTapToSeekOvals(
    amount: Int,
    text: String?,
    showOvals: Boolean,
    showSeekIcon: Boolean,
    showSeekTime: Boolean,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val visible = amount != 0 || text != null
    var lastSign by remember { mutableIntStateOf(1) }
    var lastText by remember { mutableStateOf<String?>(null) }
    var lastAmount by remember { mutableIntStateOf(0) }
    if (amount != 0) {
        lastSign = if (amount > 0) 1 else -1
        lastAmount = amount
    }
    if (text != null) {
        lastText = text
    } else if (!visible) {
        lastText = null
    }

    val isForward = lastSign > 0
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.22f else 0f,
        animationSpec = DS.Motion.fast(),
        label = "double_tap_animation_alpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeGestures),
        contentAlignment = if (isForward) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides playerRippleConfiguration,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(DS.Motion.fast()),
                exit = fadeOut(DS.Motion.emphasized()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.4f), // 2 fifths matching tap zones
                    contentAlignment = Alignment.Center,
                ) {
                    if (showOvals) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(if (isForward) RightSideOvalShape else LeftSideOvalShape)
                                .background(Color.White.copy(alpha = alpha))
                                .indication(interactionSource, ripple()),
                        )
                    }
                    if (showSeekIcon || showSeekTime) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (showSeekIcon) {
                                DoubleTapSeekTriangles(isForward = isForward)
                            }
                            if (showSeekTime) {
                                Text(
                                    text = lastText ?: pluralStringResource(
                                        AYMR.plurals.seconds,
                                        lastAmount,
                                        lastAmount,
                                    ),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

