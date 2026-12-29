package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for Default theme
 *
 * Clean minimal palette: near-white surfaces in light mode, near-black surfaces in dark mode,
 * with a single calm slate-blue accent. Semantic badge colors (unread/downloaded) are retained.
 */
internal object TachiyomiColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFF9FB4D0),
        onPrimary = Color(0xFF0F1C2E),
        primaryContainer = Color(0xFF2E3F5A),
        onPrimaryContainer = Color(0xFFD6E0EC),
        inversePrimary = Color(0xFF3A506B),
        secondary = Color(0xFF9FB4D0), // Unread badge
        onSecondary = Color(0xFF0F1C2E), // Unread badge text
        secondaryContainer = Color(0xFF2E3F5A), // Navigation bar selector pill & pro
        onSecondaryContainer = Color(0xFFD6E0EC), // Navigation bar selector icon
        tertiary = Color(0xFF81C784), // Downloaded badge
        onTertiary = Color(0xFF0D3B12), // Downloaded badge text
        tertiaryContainer = Color(0xFF1B5E20),
        onTertiaryContainer = Color(0xFFC8E6C9),
        background = Color(0xFF0F1115),
        onBackground = Color(0xFFE8E8E6),
        surface = Color(0xFF0F1115),
        onSurface = Color(0xFFE8E8E6),
        surfaceVariant = Color(0xFF1A1C22), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFB0B0B0),
        surfaceTint = Color(0xFF9FB4D0),
        inverseSurface = Color(0xFFE8E8E6),
        inverseOnSurface = Color(0xFF1A1A1A),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF6A6A6A),
        outlineVariant = Color(0xFF3A3A3A),
        surfaceContainerLowest = Color(0xFF0A0B0E),
        surfaceContainerLow = Color(0xFF12141A),
        surfaceContainer = Color(0xFF1A1C22), // Navigation bar background
        surfaceContainerHigh = Color(0xFF22242C),
        surfaceContainerHighest = Color(0xFF2A2C34),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF3A506B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6E0EC),
        onPrimaryContainer = Color(0xFF0F1C2E),
        inversePrimary = Color(0xFF9FB4D0),
        secondary = Color(0xFF3A506B), // Unread badge
        onSecondary = Color(0xFFFFFFFF), // Unread badge text
        secondaryContainer = Color(0xFFD6E0EC), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFF0F1C2E), // Navigation bar selector icon
        tertiary = Color(0xFF2E7D32), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFC8E6C9),
        onTertiaryContainer = Color(0xFF0D3B12),
        background = Color(0xFFFAFAF8),
        onBackground = Color(0xFF1A1A1A),
        surface = Color(0xFFFAFAF8),
        onSurface = Color(0xFF1A1A1A),
        surfaceVariant = Color(0xFFF0F0EE), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF4A4A4A),
        surfaceTint = Color(0xFF3A506B),
        inverseSurface = Color(0xFF2A2A2A),
        inverseOnSurface = Color(0xFFF5F5F3),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF9A9A9A),
        outlineVariant = Color(0xFFDADADA),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F5F3),
        surfaceContainer = Color(0xFFF0F0EE), // Navigation bar background
        surfaceContainerHigh = Color(0xFFEAEAE8),
        surfaceContainerHighest = Color(0xFFE4E4E2),
    )
}