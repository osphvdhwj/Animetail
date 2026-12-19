package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

internal abstract class BaseColorScheme {

    abstract val darkScheme: ColorScheme
    abstract val lightScheme: ColorScheme

    // Neutral dark hierarchy shared by settings, navigation, and content surfaces.
    private val surfaceContainerLowest = Color(0xFF121212)
    private val surfaceContainerLow = Color(0xFF181818)
    private val surfaceContainer = Color(0xFF202020)
    private val surfaceContainerHigh = Color(0xFF282828)
    private val surfaceContainerHighest = Color(0xFF303030)

    fun getColorScheme(
        isDark: Boolean,
        isAmoled: Boolean,
        overrideDarkSurfaceContainers: Boolean,
    ): ColorScheme {
        if (!isDark) return lightScheme

        val neutralDarkScheme = if (overrideDarkSurfaceContainers) {
            darkScheme.copy(
                background = Color(0xFF171717),
                surface = Color(0xFF171717),
                surfaceVariant = surfaceContainer,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest,
            )
        } else {
            darkScheme
        }

        if (!isAmoled) return neutralDarkScheme

        return neutralDarkScheme.copy(
            background = Color.Black,
            onBackground = Color.White,
            surface = Color.Black,
            onSurface = Color.White,
        )
    }
}