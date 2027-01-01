package eu.kanade.presentation.library.components

import android.util.LruCache
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import coil3.Image
import coil3.toBitmap
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.theme.CoverButtonColors
import eu.kanade.presentation.theme.extractCoverSeedRgb
import eu.kanade.presentation.theme.rememberCoverColorScheme
import eu.kanade.presentation.theme.toCoverButtonColors
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Seed cache shared by Library cards. Keys are the cover model's stable cache identity.
 * Extraction runs off the main thread; generated schemes use the shared cover color-scheme cache.
 */
internal object LibraryCoverPalette {
    private const val MAX_CACHE_ENTRIES = 256

    val colors = mutableStateMapOf<String, Color>()
    private val cache = LruCache<String, Int>(MAX_CACHE_ENTRIES)
    private val loading = ConcurrentHashMap.newKeySet<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun load(key: String, image: Image) {
        cache.get(key)?.let {
            colors[key] = Color(it)
            return
        }
        if (key in colors || !loading.add(key)) return
        scope.launch {
            try {
                val rgb = image.toBitmap().extractCoverSeedRgb() ?: return@launch
                cache.put(key, rgb)
                withContext(Dispatchers.Main.immediate) {
                    colors[key] = Color(rgb)
                    if (colors.size > MAX_CACHE_ENTRIES) colors.remove(colors.keys.first())
                }
            } finally {
                loading.remove(key)
            }
        }
    }
}

@Composable
internal fun rememberCoverButtonColors(coverKey: String): CoverButtonColors? {
    val seed = LibraryCoverPalette.colors[coverKey] ?: return null
    val isDark = isSystemInDarkTheme()
    val style = Injekt.get<UiPreferences>().themeCoverBasedStyle.get()
    val scheme = rememberCoverColorScheme(seed = seed, dark = isDark, style = style) ?: return null
    return remember(scheme) { scheme.toCoverButtonColors() }
}
