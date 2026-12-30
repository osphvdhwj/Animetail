package eu.kanade.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import eu.kanade.domain.ui.UiPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun CoverBasedTheme(
    anime: Anime,
    content: @Composable () -> Unit,
) {
    CoverBasedThemeImpl(coverData = anime, thumbnailUrl = anime.thumbnailUrl, content = content)
}

@Composable
fun CoverBasedTheme(
    manga: Manga,
    content: @Composable () -> Unit,
) {
    CoverBasedThemeImpl(coverData = manga, thumbnailUrl = manga.thumbnailUrl, content = content)
}

@Composable
private fun CoverBasedThemeImpl(
    coverData: Any,
    thumbnailUrl: String?,
    content: @Composable () -> Unit,
) {
    val uiPreferences = Injekt.get<UiPreferences>()
    val enabled = uiPreferences.themeCoverBased.get()

    if (!enabled) {
        content()
        return
    }

    val context = LocalContext.current
    val baseColorScheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val isAmoled = uiPreferences.themeDarkAmoled.get()
    val style = uiPreferences.themeCoverBasedStyle.get()

    var coverSeed by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(coverData, thumbnailUrl) {
        thumbnailUrl ?: return@LaunchedEffect
        coverSeed = null
        try {
            val request = ImageRequest.Builder(context)
                .data(coverData)
                .build()
            val result = context.imageLoader.execute(request)
            if (result is SuccessResult) {
                coverSeed = withContext(Dispatchers.Default) {
                    result.image.toBitmap().extractCoverSeedRgb()?.let { Color(it) }
                }
            }
        } catch (_: Exception) {
            // Fallback: use current theme
        }
    }

    val generatedScheme = rememberCoverColorScheme(
        seed = coverSeed,
        dark = isDark,
        style = style,
    )
    val colorScheme = remember(generatedScheme, baseColorScheme, isDark, isAmoled) {
        generatedScheme?.copy(
            // Cover palettes may provide an accent, but must never recolor the
            // page surface or its static text. Keep the app's neutral theme
            // surfaces for reliable contrast in both dark and light modes.
            background = baseColorScheme.background,
            onBackground = baseColorScheme.onBackground,
            surface = if (isAmoled && isDark) Color.Black else baseColorScheme.surface,
            onSurface = baseColorScheme.onSurface,
            surfaceVariant = baseColorScheme.surfaceVariant,
            onSurfaceVariant = baseColorScheme.onSurfaceVariant,
            surfaceTint = baseColorScheme.surfaceTint,
            inverseSurface = baseColorScheme.inverseSurface,
            inverseOnSurface = baseColorScheme.inverseOnSurface,
        )
    }
    if (colorScheme != null) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = MaterialTheme.typography,
            content = content,
        )
    } else {
        content()
    }
}
