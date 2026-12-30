package eu.kanade.presentation.theme

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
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
import androidx.compose.material3.Typography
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
import dev.chrisbanes.haze.rememberHazeState
import eu.kanade.domain.ui.model.AppTheme
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.AppearanceFontFamily
import tachiyomi.presentation.core.design.AppearanceFontWeight
import tachiyomi.presentation.core.design.AppearanceMotionSpeed
import tachiyomi.presentation.core.design.LocalAppearanceFontFamily
import tachiyomi.presentation.core.design.LocalAppearanceFontWeight
import tachiyomi.presentation.core.design.LocalAppearanceGlassBorder
import tachiyomi.presentation.core.design.LocalAppearanceGlassGloss
import tachiyomi.presentation.core.design.LocalAppearanceGlassShadow
import tachiyomi.presentation.core.design.LocalAppearanceHighContrast
import tachiyomi.presentation.core.design.LocalAppearanceMotionSpeed
import tachiyomi.presentation.core.design.LocalAppearancePressBounce
import tachiyomi.presentation.core.design.withAppearanceFont
import tachiyomi.presentation.core.design.LocalAppearanceStyle
import tachiyomi.presentation.core.design.LocalAppearanceBlurIntensity
import tachiyomi.presentation.core.design.LocalAppearanceBlurQuality
import tachiyomi.presentation.core.design.LocalAppearanceBlurTintAlpha
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyNavigation
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyTopBar
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyCards
import tachiyomi.presentation.core.design.LocalAppearanceBlurApplyControls
import tachiyomi.presentation.core.design.LocalAppearanceCompactChips
import tachiyomi.presentation.core.design.LocalAppearanceMotionEnabled
import tachiyomi.presentation.core.design.LocalAppearanceRoundedTabs
import tachiyomi.presentation.core.design.LocalAppearanceSearchAnimation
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
    val blurApplyNavigation by uiPreferences.blurApplyNavigation.collectAsState()
    val blurApplyTopBar by uiPreferences.blurApplyTopBar.collectAsState()
    val blurApplyCards by uiPreferences.blurApplyCards.collectAsState()
    val blurApplyControls by uiPreferences.blurApplyControls.collectAsState()
    val roundedTabs by uiPreferences.appearanceRoundedTabs.collectAsState()
    val compactChips by uiPreferences.appearanceCompactChips.collectAsState()
    val motionEffects by uiPreferences.appearanceMotionEffects.collectAsState()
    val searchAnimation by uiPreferences.appearanceSearchAnimation.collectAsState()
    val blurEnabled by uiPreferences.blurEnabled.collectAsState()
    val glassGloss by uiPreferences.appearanceGlassGloss.collectAsState()
    val glassBorder by uiPreferences.appearanceGlassBorder.collectAsState()
    val glassShadow by uiPreferences.appearanceGlassShadow.collectAsState()
    val highContrast by uiPreferences.appearanceHighContrast.collectAsState()
    val pressBounce by uiPreferences.appearancePressBounce.collectAsState()
    val motionSpeed by uiPreferences.appearanceMotionSpeed.collectAsState()
    val fontFamily by uiPreferences.appearanceFontFamily.collectAsState()
    val fontWeight by uiPreferences.appearanceFontWeight.collectAsState()
    BaseTachiyomiTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
        appearanceStyle = appearanceStyle,
        appearanceBlurIntensity = appearanceBlurIntensity,
        blurQuality = blurQuality,
        blurTintAlpha = blurTintAlpha,
        blurApplyNavigation = blurApplyNavigation,
        blurApplyTopBar = blurApplyTopBar,
        blurApplyCards = blurApplyCards,
        blurApplyControls = blurApplyControls,
        roundedTabs = roundedTabs,
        compactChips = compactChips,
        motionEffects = motionEffects,
        searchAnimation = searchAnimation,
        blurEnabled = blurEnabled,
        glassGloss = glassGloss,
        glassBorder = glassBorder,
        glassShadow = glassShadow,
        highContrast = highContrast,
        pressBounce = pressBounce,
        motionSpeed = motionSpeed,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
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
    appearanceStyle: AppearanceStyle,
    appearanceBlurIntensity: Int = 24,
    blurQuality: AppearanceBlurQuality = AppearanceBlurQuality.AUTO,
    blurTintAlpha: Float = 0.76f,
    blurApplyNavigation: Boolean = true,
    blurApplyTopBar: Boolean = true,
    blurApplyCards: Boolean = true,
    blurApplyControls: Boolean = true,
    roundedTabs: Boolean = true,
    compactChips: Boolean = true,
    motionEffects: Boolean = true,
    searchAnimation: Boolean = true,
    blurEnabled: Boolean = true,
    glassGloss: Boolean = true,
    glassBorder: Boolean = true,
    glassShadow: Boolean = true,
    highContrast: Boolean = false,
    pressBounce: Boolean = true,
    motionSpeed: AppearanceMotionSpeed = AppearanceMotionSpeed.NORMAL,
    fontFamily: AppearanceFontFamily = AppearanceFontFamily.DEFAULT,
    fontWeight: AppearanceFontWeight = AppearanceFontWeight.DEFAULT,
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
        !blurEnabled -> 0
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !animationsEnabled || reduceTransparency.value -> 0
        blurQuality == AppearanceBlurQuality.AUTO && (memoryClass < 192 || powerSaveMode) ->
            appearanceBlurIntensity.coerceAtMost(if (powerSaveMode) 8 else 16)
        else -> appearanceBlurIntensity
    }
    val isDark = isSystemInDarkTheme()
    val typography = remember(fontFamily, fontWeight) {
        Typography().withAppearanceFont(fontFamily, fontWeight)
    }
    MaterialExpressiveTheme(
        colorScheme = remember(appTheme, isDark, isAmoled) {
            getThemeColorScheme(
                context = context,
                appTheme = appTheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        },
        typography = typography,
        content = {
            CompositionLocalProvider(
                LocalAppearanceStyle provides appearanceStyle,
                LocalAppearanceBlurIntensity provides effectiveBlurIntensity,
                LocalAppearanceBlurQuality provides blurQuality,
                LocalAppearanceBlurTintAlpha provides blurTintAlpha.coerceIn(0f, 1f),
                LocalAppearanceBlurApplyNavigation provides blurApplyNavigation,
                LocalAppearanceBlurApplyTopBar provides blurApplyTopBar,
                LocalAppearanceBlurApplyCards provides blurApplyCards,
                LocalAppearanceBlurApplyControls provides blurApplyControls,
                LocalAppearanceRoundedTabs provides roundedTabs,
                LocalAppearanceCompactChips provides compactChips,
                LocalAppearanceMotionEnabled provides motionEffects,
                LocalAppearanceSearchAnimation provides searchAnimation,
                LocalAppearanceGlassGloss provides glassGloss,
                LocalAppearanceGlassBorder provides glassBorder,
                LocalAppearanceGlassShadow provides glassShadow,
                LocalAppearanceHighContrast provides highContrast,
                LocalAppearancePressBounce provides pressBounce,
                LocalAppearanceMotionSpeed provides motionSpeed,
                LocalAppearanceFontFamily provides fontFamily,
                LocalAppearanceFontWeight provides fontWeight,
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
