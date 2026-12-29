package eu.kanade.presentation.theme

import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette

/**
 * Extracts the same cover seed color used by [CoverBasedTheme].
 *
 * Palette needs pixel access, so hardware or otherwise unreadable bitmaps are copied
 * into a software ARGB_8888 bitmap first. Returns null when extraction fails.
 */
internal fun Bitmap.extractCoverSeedRgb(): Int? {
    return try {
        val softwareBitmap = copy(Bitmap.Config.ARGB_8888, false) ?: return null
        val palette = try {
            Palette.from(softwareBitmap).generate()
        } finally {
            softwareBitmap.recycle()
        }
        palette.getDominantColor(
            palette.getVibrantColor(
                palette.getMutedColor(DEFAULT_COVER_SEED),
            ),
        )
    } catch (_: Exception) {
        null
    }
}

internal data class CoverButtonColors(
    val container: Color,
    val content: Color,
)

/**
 * Derives the button colors that the cover-based detail screen uses for its FAB
 * from an already generated cover color scheme.
 */
internal fun ColorScheme.toCoverButtonColors(): CoverButtonColors {
    return CoverButtonColors(
        container = primaryContainer,
        content = onPrimaryContainer,
    )
}

private val DEFAULT_COVER_SEED = 0xFF6200EE.toInt()
