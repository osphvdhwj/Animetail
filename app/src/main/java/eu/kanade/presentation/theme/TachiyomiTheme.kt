package eu.kanade.presentation.theme

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.rememberHazeState
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.IosMotionSpeed
import eu.kanade.tachiyomi.util.system.IosCapability
import eu.kanade.tachiyomi.util.system.IosModeUserChoice
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.design.IosModeConfig
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.LocalAppearanceStyle
import tachiyomi.presentation.core.design.LocalAppearanceBlurIntensity
import tachiyomi.presentation.core.design.LocalAppearanceBlurQuality
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlpha
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlphaNavigation
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlphaTopBar
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlphaCards
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlphaControls
import tachiyomi.presentation.core.design.LocalAppearanceGlassColorSource
import tachiyomi.presentation.core.design.AppearanceGlassColorSource
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyNavigation
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyTopBar
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyCards
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyControls
import tachiyomi.presentation.core.design.LocalHazeState
import eu.kanade.presentation.theme.colorscheme.BaseColorScheme
import eu.kanade.presentation.theme.colorscheme.CloudflareColorScheme
import eu.kanade.presentation.theme.colorscheme.CottoncandyColorScheme
import eu.kanade.presentation.theme.colorscheme.CustomColorScheme
import eu.kanade.presentation.theme.colorscheme.DoomColorScheme
import eu.kanade.presentation.theme.colorscheme.GreenAppleColorScheme
import eu.kanade.presentation.theme.colorscheme.LavenderColorScheme
import eu.kanade.presentation.theme.colorscheme.MatrixColorScheme
import eu.kanade.presentation.theme.colorscheme.MidnightDuskColorScheme
import eu.kanade.presentation.theme.colorscheme.MochaColorScheme
import eu.kanade.presentation.theme.colorscheme.MonetColorScheme
import eu.kanade.presentation.theme.colorscheme.MonochromeColorScheme
import eu.kanade.presentation.theme.colorscheme.NordColorScheme
import eu.kanade.presentation.theme.colorscheme.SapphireColorScheme
import eu.kanade.presentation.theme.colorscheme.StrawberryColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import eu.kanade.presentation.theme.colorscheme.TakoColorScheme
import eu.kanade.presentation.theme.colorscheme.TealTurqoiseColorScheme
import eu.kanade.presentation.theme.colorscheme.TidalWaveColorScheme
import eu.kanade.presentation.theme.colorscheme.TokyoNightColorScheme
import eu.kanade.presentation.theme.colorscheme.YinYangColorScheme
import eu.kanade.presentation.theme.colorscheme.YotsubaColorScheme
import mihon.app.di.appGraph
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun TachiyomiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val appearanceStyle by uiPreferences.appearanceStyle.collectAsState()
    val appearanceBlurIntensity by uiPreferences.appearanceBlurIntensity.collectAsState()
    val blurQuality by uiPreferences.blurQuality.collectAsState()
    val blurTintAlpha by uiPreferences.blurTintAlpha.collectAsState()
    val blurTintAlphaNavigation by uiPreferences.blurTintAlphaNavigation.collectAsState()
    val blurTintAlphaTopBar by uiPreferences.blurTintAlphaTopBar.collectAsState()
    val blurTintAlphaCards by uiPreferences.blurTintAlphaCards.collectAsState()
    val blurTintAlphaControls by uiPreferences.blurTintAlphaControls.collectAsState()
    val appearanceGlassColorSource by uiPreferences.appearanceGlassColorSource.collectAsState()
    val blurApplyNavigation by uiPreferences.blurApplyNavigation.collectAsState()
    val blurApplyTopBar by uiPreferences.blurApplyTopBar.collectAsState()
    val blurApplyCards by uiPreferences.blurApplyCards.collectAsState()
    val blurApplyControls by uiPreferences.blurApplyControls.collectAsState()

    val iosChoice by uiPreferences.iosModeChoice.collectAsState()
    val iosMotion by uiPreferences.iosMotion.collectAsState()
    val iosGlass by uiPreferences.iosGlass.collectAsState()
    val iosHaptics by uiPreferences.iosHaptics.collectAsState()
    val iosSharedElements by uiPreferences.iosSharedElements.collectAsState()
    val iosHeaderCollapse by uiPreferences.iosHeaderCollapse.collectAsState()
    val iosStagger by uiPreferences.iosStaggerEntrances.collectAsState()
    val iosParallax by uiPreferences.iosParallax.collectAsState()
    val iosSpeed by uiPreferences.iosMotionSpeed.collectAsState()
    val iosForceEnable by uiPreferences.iosForceEnable.collectAsState()

    val detectedTier = remember(context) { mutableStateOf(IosCapability.detectTier(context)) }
    val systemMotionAllowed = remember(context) {
        mutableStateOf(IosCapability.areSystemAnimationsAllowed(context))
    }
    DisposableEffect(context) {
        fun refresh() {
            detectedTier.value = IosCapability.detectTier(context)
            systemMotionAllowed.value = IosCapability.areSystemAnimationsAllowed(context)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) = refresh()
        }
        val powerFilter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching {
            ContextCompat.registerReceiver(context, receiver, powerFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            resolver.unregisterContentObserver(observer)
        }
    }
    val resolvedTier = if (iosForceEnable) IosCapabilityTier.TIER_2 else detectedTier.value
    val iosConfig = IosModeConfig(
        enabled = when (iosChoice) {
            IosModeUserChoice.ON -> true
            IosModeUserChoice.OFF -> false
            IosModeUserChoice.AUTO -> resolvedTier == IosCapabilityTier.TIER_2
        },
        motion = iosMotion,
        glass = iosGlass,
        haptics = iosHaptics,
        sharedElementMorphs = iosSharedElements,
        headerCollapse = iosHeaderCollapse,
        staggerEntrances = iosStagger,
        parallax = iosParallax,
        speed = iosSpeed.multiplier,
        tier = resolvedTier,
        systemMotionAllowed = systemMotionAllowed.value,
    )
    BaseTachiyomiTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
        iosConfig = iosConfig,
        appearanceStyle = appearanceStyle,
        appearanceBlurIntensity = appearanceBlurIntensity,
        blurQuality = blurQuality,
        blurTintAlpha = blurTintAlpha,
        blurTintAlphaNavigation = blurTintAlphaNavigation,
        blurTintAlphaTopBar = blurTintAlphaTopBar,
        blurTintAlphaCards = blurTintAlphaCards,
        blurTintAlphaControls = blurTintAlphaControls,
        appearanceGlassColorSource = appearanceGlassColorSource,
        blurApplyNavigation = blurApplyNavigation,
        blurApplyTopBar = blurApplyTopBar,
        blurApplyCards = blurApplyCards,
        blurApplyControls = blurApplyControls,
        content = content,
    )
}

@Composable
fun TachiyomiPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseTachiyomiTheme(
    appTheme = appTheme,
    isAmoled = isAmoled,
    appearanceStyle = AppearanceStyle.STANDARD,
    content = content,
)

@Composable
private fun BaseTachiyomiTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    iosConfig: IosModeConfig = IosModeConfig(),
    appearanceStyle: AppearanceStyle,
    appearanceBlurIntensity: Int = 24,
    blurQuality: AppearanceBlurQuality = AppearanceBlurQuality.AUTO,
    blurTintAlpha: Float = 0.62f,
    blurTintAlphaNavigation: Float = 0.62f,
    blurTintAlphaTopBar: Float = 0.62f,
    blurTintAlphaCards: Float = 0.62f,
    blurTintAlphaControls: Float = 0.62f,
    appearanceGlassColorSource: AppearanceGlassColorSource = AppearanceGlassColorSource.AUTO,
    blurApplyNavigation: Boolean = true,
    blurApplyTopBar: Boolean = true,
    blurApplyCards: Boolean = true,
    blurApplyControls: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val hazeState = rememberHazeState()
    val memoryClass = remember(context) {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.memoryClass ?: 256
    }
    val powerSaveMode = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode ?: false
    val animationsEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ValueAnimator.areAnimatorsEnabled()
    val reduceTransparency = remember { mutableStateOf(readSystemReduceTransparency(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduceTransparency.value = readSystemReduceTransparency(context)
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(Settings.Global.getUriFor(SETTING_DISABLE_WINDOW_BLURS), false, observer)
        resolver.registerContentObserver(
            Settings.Global.getUriFor(SETTING_SAMSUNG_REDUCE_TRANSPARENCY),
            false,
            observer,
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    val effectiveBlurIntensity = when {
        // Haze needs RenderEffect (API 31+). The system "Remove animations" setting and the
        // reduced-transparency/blur signals below fall back to the existing translucent surfaces.
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !animationsEnabled || reduceTransparency.value -> 0
        // iOS Mode: one backdrop pass only when the glass toggle and the Tier 2 capability allow it.
        iosConfig.enabled -> if (iosConfig.glassActive) appearanceBlurIntensity else 0
        blurQuality == AppearanceBlurQuality.AUTO && (memoryClass < 192 || powerSaveMode) ->
            appearanceBlurIntensity.coerceAtMost(if (powerSaveMode) 8 else 16)
        else -> appearanceBlurIntensity
    }
    // iOS Mode overrides the surface style: glass on -> frosted glass, glass off -> flat standard.
    val effectiveAppearanceStyle = if (iosConfig.enabled) {
        if (iosConfig.glassActive && effectiveBlurIntensity > 0) {
            AppearanceStyle.FROSTED_GLASS
        } else {
            AppearanceStyle.STANDARD
        }
    } else {
        appearanceStyle
    }
    val isDark = isSystemInDarkTheme()
    MaterialExpressiveTheme(
        colorScheme = remember(appTheme, isDark, isAmoled) {
            getThemeColorScheme(
                context = context,
                appTheme = appTheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        },
        content = {
            CompositionLocalProvider(
                LocalIosMode provides iosConfig,
                LocalAppearanceStyle provides effectiveAppearanceStyle,
                LocalAppearanceBlurIntensity provides effectiveBlurIntensity,
                LocalAppearanceBlurQuality provides blurQuality,
                LocalAppearanceBlurTintAlpha provides blurTintAlpha.coerceIn(0f, 1f),
                LocalAppearanceBlurTintAlphaNavigation provides blurTintAlphaNavigation.coerceIn(0f, 1f),
                LocalAppearanceBlurTintAlphaTopBar provides blurTintAlphaTopBar.coerceIn(0f, 1f),
                LocalAppearanceBlurTintAlphaCards provides blurTintAlphaCards.coerceIn(0f, 1f),
                LocalAppearanceBlurTintAlphaControls provides blurTintAlphaControls.coerceIn(0f, 1f),
                LocalAppearanceGlassColorSource provides appearanceGlassColorSource,
                LocalAppearanceBlurApplyNavigation provides blurApplyNavigation,
                LocalAppearanceBlurApplyTopBar provides blurApplyTopBar,
                LocalAppearanceBlurApplyCards provides blurApplyCards,
                LocalAppearanceBlurApplyControls provides blurApplyControls,
                LocalHazeState provides hazeState,
            ) {
                content()
            }
        },
    )
}

private const val SETTING_DISABLE_WINDOW_BLURS = "disable_window_blurs"
private const val SETTING_SAMSUNG_REDUCE_TRANSPARENCY = "accessibility_reduce_transparency"

/**
 * Reads the system reduced-transparency signals. Android 16 QPR2+/17 exposes "Reduce blur effects"
 * through [SETTING_DISABLE_WINDOW_BLURS]; Samsung exposes a reduce-transparency toggle through
 * [SETTING_SAMSUNG_REDUCE_TRANSPARENCY]. Both are read by key so older platforms compile and
 * simply report false.
 */
private fun readSystemReduceTransparency(context: Context): Boolean {
    val resolver = context.contentResolver
    val blursDisabled = runCatching {
        Settings.Global.getInt(resolver, SETTING_DISABLE_WINDOW_BLURS, 0) != 0
    }.getOrDefault(false)
    val samsungReduceTransparency = runCatching {
        Settings.Global.getInt(resolver, SETTING_SAMSUNG_REDUCE_TRANSPARENCY, 0) != 0
    }.getOrDefault(false)
    return blursDisabled || samsungReduceTransparency
}

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val uiPreferences = context.appGraph.uiPreferences
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else if (appTheme == AppTheme.CUSTOM) {
        CustomColorScheme(uiPreferences)
    } else {
        colorSchemes.getOrDefault(appTheme, TachiyomiColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
        overrideDarkSurfaceContainers = appTheme != AppTheme.MONET,
    )
}

@Suppress("DEPRECATION")
val playerRippleConfiguration
    @Composable get() = RippleConfiguration(
        color = if (isSystemInDarkTheme()) Color.White else Color.Black,
        rippleAlpha = RippleAlpha(
            draggedAlpha = DS.Opacity.ripple,
            focusedAlpha = DS.Opacity.ripple,
            hoveredAlpha = DS.Opacity.ripple,
            pressedAlpha = DS.Opacity.ripple,
        ),
    )

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.DEFAULT to TachiyomiColorScheme,
    AppTheme.CLOUDFLARE to CloudflareColorScheme,
    AppTheme.COTTONCANDY to CottoncandyColorScheme,
    AppTheme.DOOM to DoomColorScheme,
    AppTheme.TOKYONIGHT to TokyoNightColorScheme,
    AppTheme.GREEN_APPLE to GreenAppleColorScheme,
    AppTheme.LAVENDER to LavenderColorScheme,
    AppTheme.MATRIX to MatrixColorScheme,
    AppTheme.MIDNIGHT_DUSK to MidnightDuskColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.MOCHA to MochaColorScheme,
    AppTheme.SAPPHIRE to SapphireColorScheme,
    AppTheme.NORD to NordColorScheme,
    AppTheme.STRAWBERRY_DAIQUIRI to StrawberryColorScheme,
    AppTheme.TAKO to TakoColorScheme,
    AppTheme.TEALTURQUOISE to TealTurqoiseColorScheme,
    AppTheme.TIDAL_WAVE to TidalWaveColorScheme,
    AppTheme.YINYANG to YinYangColorScheme,
    AppTheme.YOTSUBA to YotsubaColorScheme,
)
