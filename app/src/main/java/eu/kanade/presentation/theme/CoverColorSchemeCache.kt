package eu.kanade.presentation.theme

import android.util.LruCache
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import eu.kanade.presentation.theme.colorscheme.CustomCompatColorScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared cache of cover-generated color schemes for Library cards and detail screens.
 * Generation runs off the main thread and publishes into snapshot state for composables.
 */
internal object CoverColorSchemeCache {
    private const val MAX_CACHE_ENTRIES = 256

    private data class Key(
        val seed: Color,
        val dark: Boolean,
        val style: PaletteStyle,
    )

    private val schemes = mutableStateMapOf<Key, ColorScheme>()
    private val cache = LruCache<Key, ColorScheme>(MAX_CACHE_ENTRIES)
    private val pending = mutableSetOf<Key>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun cached(seed: Color, dark: Boolean, style: PaletteStyle): ColorScheme? {
        val key = Key(seed = seed, dark = dark, style = style)
        return cache.get(key) ?: schemes[key]
    }

    fun load(seed: Color, dark: Boolean, style: PaletteStyle) {
        val key = Key(seed = seed, dark = dark, style = style)
        if (cache.get(key) != null || key in schemes || !pending.add(key)) return
        scope.launch {
            val scheme = try {
                CustomCompatColorScheme.generateColorSchemeFromSeed(
                    seed = key.seed,
                    dark = key.dark,
                    style = key.style,
                )
            } catch (_: Exception) {
                null
            }
            withContext(Dispatchers.Main.immediate) {
                pending.remove(key)
                if (scheme != null) {
                    cache.put(key, scheme)
                    schemes[key] = scheme
                    if (schemes.size > MAX_CACHE_ENTRIES) schemes.remove(schemes.keys.first())
                }
            }
        }
    }
}

@Composable
internal fun rememberCoverColorScheme(
    seed: Color?,
    dark: Boolean,
    style: PaletteStyle,
): ColorScheme? {
    seed ?: return null
    val cached = CoverColorSchemeCache.cached(seed = seed, dark = dark, style = style)
    if (cached == null) {
        LaunchedEffect(seed, dark, style) {
            CoverColorSchemeCache.load(seed = seed, dark = dark, style = style)
        }
    }
    return cached
}
