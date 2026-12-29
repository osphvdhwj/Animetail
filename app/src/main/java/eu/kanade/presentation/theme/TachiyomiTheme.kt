package eu.kanade.presentation.theme

import android.content.Context
import android.app.ActivityManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.rememberHazeState
import eu.kanade.domain.ui.model.AppTheme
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
    BaseTachiyomiTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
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
    val effectiveBlurIntensity = if (blurQuality == AppearanceBlurQuality.AUTO && memoryClass < 192) {
        appearanceBlurIntensity.coerceAtMost(10)
    } else appearanceBlurIntensity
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
                LocalAppearanceStyle provides appearanceStyle,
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
