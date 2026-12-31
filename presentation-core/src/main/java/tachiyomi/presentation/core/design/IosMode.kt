package tachiyomi.presentation.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Device capability tier used by iOS Mode.
 *
 * - [TIER_2]: full experience. API 31+ (RenderEffect blur), not low-RAM, battery saver off.
 * - [TIER_1]: motion on, glass blur off.
 * - [TIER_0]: minimal fades only (very old devices or system motion disabled).
 */
enum class IosCapabilityTier { TIER_0, TIER_1, TIER_2 }

/**
 * Single resolved configuration for the app-wide iOS Mode.
 *
 * Everything that opts in to the fluid motion and liquid glass system reads this through
 * [LocalIosMode]. When [enabled] is false, all platform defaults from the base design system
 * remain unchanged.
 */
@Immutable
data class IosModeConfig(
    val enabled: Boolean = false,
    val motion: Boolean = true,
    val glass: Boolean = false,
    val haptics: Boolean = true,
    val sharedElementMorphs: Boolean = true,
    val headerCollapse: Boolean = true,
    val staggerEntrances: Boolean = true,
    val parallax: Boolean = true,
    val speed: Float = 1f,
    val tier: IosCapabilityTier = IosCapabilityTier.TIER_0,
    val systemMotionAllowed: Boolean = true,
) {
    /** True when iOS motion animations may run. Reduced motion and tier 0 always turn this off. */
    val motionActive: Boolean
        get() = enabled && motion && systemMotionAllowed && tier != IosCapabilityTier.TIER_0

    /** True when the iOS glass treatment may use one backdrop blur pass. */
    val glassActive: Boolean
        get() = enabled && glass && systemMotionAllowed && tier == IosCapabilityTier.TIER_2

    val hapticsActive: Boolean get() = enabled && haptics

    /** Press feedback is available on Tier 1 and Tier 2 (any device with iOS motion). */
    val pressActive: Boolean get() = enabled && motion && systemMotionAllowed && tier != IosCapabilityTier.TIER_0

    val sharedElementActive: Boolean get() = motionActive && sharedElementMorphs
    val headerCollapseActive: Boolean get() = motionActive && headerCollapse
    val staggerActive: Boolean get() = motionActive && staggerEntrances
    val parallaxActive: Boolean get() = motionActive && parallax

    /** Motion speed multiplier for animation specs, clamped to the supported 0.5x..1.5x range. */
    val motionSpeed: Float get() = speed.coerceIn(0.5f, 1.5f)
}

val LocalIosMode = staticCompositionLocalOf { IosModeConfig() }

/** Motion spring scaled by iOS Mode speed, or an instant snap when motion is off or reduced. */
@Composable
fun <T> iosMotionSpring(
    dampingRatio: Float,
    stiffness: Float,
): AnimationSpec<T> {
    val config = LocalIosMode.current
    if (!config.motionActive) return tween(durationMillis = 0)
    val speed = config.motionSpeed
    return spring(
        dampingRatio = dampingRatio.coerceIn(0.5f, 1f),
        stiffness = (stiffness * speed * speed).coerceAtLeast(1f),
    )
}

/** Tween scaled by iOS Mode speed, or an instant step when motion is off or reduced. */
@Composable
fun <T> iosMotionTween(
    durationMillis: Int,
    easing: androidx.compose.animation.core.Easing = DS.Motion.easingIos,
): AnimationSpec<T> {
    val config = LocalIosMode.current
    if (!config.motionActive) return tween(durationMillis = 0)
    val scaled = (durationMillis / config.motionSpeed).roundToInt().coerceAtLeast(1)
    return tween(durationMillis = scaled, easing = easing)
}

/** Named iOS Mode spec tokens. Screens should use these instead of local spring constants. */
@Composable
fun <T> iosTapSpec(): AnimationSpec<T> =
    iosMotionSpring(dampingRatio = DS.Motion.pressDamping, stiffness = DS.Motion.pressStiffness)

@Composable
fun <T> iosStandardSpec(): AnimationSpec<T> =
    iosMotionSpring(dampingRatio = DS.Motion.standardDamping, stiffness = DS.Motion.standardStiffness)

@Composable
fun <T> iosSharedElementSpec(): AnimationSpec<T> =
    iosMotionSpring(dampingRatio = DS.Motion.sharedDamping, stiffness = DS.Motion.sharedStiffness)

@Composable
fun <T> iosThumbSpec(): AnimationSpec<T> =
    iosMotionSpring(dampingRatio = DS.Motion.thumbDamping, stiffness = DS.Motion.thumbStiffness)

/** Critically damped spring for pill switchers and tab pills. No bounce or overshoot. */
@Composable
fun <T> iosPillSpec(): AnimationSpec<T> =
    iosMotionSpring(dampingRatio = DS.Motion.pillDamping, stiffness = DS.Motion.pillStiffness)

/** Neutral dark translucent capsule track for Telegram-style floating pills. */
@Composable
fun iosCapsuleContainerColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) Color(0xFF141416).copy(alpha = 0.90f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
}

/** 1dp hairline border for the neutral capsule track. */
@Composable
fun iosCapsuleBorderColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
}

/** Finite (enter/exit) variant of the standard iOS spring, for slide/fade transitions. */
@Composable
fun <T> iosStandardFiniteSpec(): FiniteAnimationSpec<T> {
    val config = LocalIosMode.current
    if (!config.motionActive) return tween(durationMillis = 0)
    return spring(
        dampingRatio = DS.Motion.standardDamping,
        stiffness = (DS.Motion.standardStiffness * config.motionSpeed * config.motionSpeed).coerceAtLeast(1f),
    )
}

/** True when iOS motion animations are active on this composition. */
@Composable
fun iosMotionActive(): Boolean = LocalIosMode.current.motionActive

/**
 * Haptic helper paired with key iOS Mode interactions. Respects the iOS Mode Haptics toggle and
 * the system haptic feedback setting (the platform ignores haptics when the user turns them off).
 */
@Stable
class IosHaptics internal constructor(
    private val feedback: HapticFeedback,
    private val enabled: Boolean,
) {
    /** Light tap for selections, pill switches, and button presses. */
    fun tap() {
        if (enabled) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    /** Stronger tick for toggles and long-press actions. */
    fun toggle() {
        if (enabled) feedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

@Composable
fun rememberIosHaptics(): IosHaptics {
    val feedback = LocalHapticFeedback.current
    val enabled = LocalIosMode.current.hapticsActive
    return remember(feedback, enabled) { IosHaptics(feedback, enabled) }
}

/**
 * iOS press response: a small scale down on press (default 0.97 for cards) and a critically
 * damped spring release. No-op when iOS Mode is off, motion is off, or the system reduces motion.
 */
@Composable
fun Modifier.iosPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = DS.Motion.pressScale,
    enabled: Boolean = true,
): Modifier {
    val config = LocalIosMode.current
    if (!enabled || !config.pressActive) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = iosTapSpec(),
        label = "iosPressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Staggered entrance used by first-load lists and filter/sort changes. Later items start a bit
 * later. Pass a [key] that changes on filter or sort changes to replay the entrance.
 */
@Composable
fun Modifier.iosStaggerEntrance(
    index: Int,
    key: Any? = null,
    maxStaggeredIndex: Int = 10,
): Modifier {
    val config = LocalIosMode.current
    if (!config.staggerActive) return this
    var started by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { started = true }
    val delay = index.coerceIn(0, maxStaggeredIndex) * DS.Motion.durationStagger
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = ((DS.Motion.durationStandard + delay) / config.motionSpeed).roundToInt(),
            delayMillis = (delay / config.motionSpeed).roundToInt(),
            easing = DS.Motion.easingIos,
        ),
        label = "iosStaggerEntrance",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 20.dp.toPx()
    }
}

/**
 * Small bump used on count badges and value changes. It also plays on the first appearance.
 */
@Composable
fun Modifier.iosBadgeBump(trigger: Any?): Modifier {
    val config = LocalIosMode.current
    if (!config.motionActive) return this
    val scale = remember { Animatable(1f) }
    val bumpSpec = iosThumbSpec<Float>()
    LaunchedEffect(trigger, bumpSpec) {
        scale.snapTo(0.78f)
        scale.animateTo(1f, bumpSpec)
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Lightweight shared-element entrance for the destination of a card -> detail or card -> player
 * transition. It scales and fades the target in with the shared-element spring. It runs only when
 * iOS Mode shared-element morphs are active on this device (Tier 1+, not reduced motion).
 */
@Composable
fun Modifier.iosSharedMorphEntrance(enabled: Boolean = true): Modifier {
    val config = LocalIosMode.current
    if (!enabled || !config.sharedElementActive) return this
    val progress = remember { Animatable(0f) }
    val spec = iosSharedElementSpec<Float>()
    LaunchedEffect(spec) {
        progress.animateTo(1f, spec)
    }
    return this.graphicsLayer {
        alpha = progress.value
        val scale = 0.92f + 0.08f * progress.value
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clean switch colors for iOS Mode: neutral off track and a clear white thumb on the accent track.
 * Returns the platform defaults unchanged when iOS Mode is off.
 */
@Composable
fun iosSwitchColors(): SwitchColors {
    if (!LocalIosMode.current.enabled) return SwitchDefaults.colors()
    val colors = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.primary,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
        uncheckedTrackColor = colors.surfaceContainerHighest,
        uncheckedBorderColor = colors.outlineVariant.copy(alpha = 0.45f),
    )
}

/** Animates a progress value with the standard iOS spring. Returns the raw value when motion is off. */
@Composable
fun iosAnimatedProgress(target: Float): Float {
    val config = LocalIosMode.current
    if (!config.motionActive) return target
    val value by animateFloatAsState(
        targetValue = target,
        animationSpec = iosStandardSpec(),
        label = "iosAnimatedProgress",
    )
    return value
}
