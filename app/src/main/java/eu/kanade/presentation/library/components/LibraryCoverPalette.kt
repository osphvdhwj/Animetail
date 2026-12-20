package eu.kanade.presentation.library.components

import android.util.LruCache
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import coil3.Image
import coil3.toBitmap
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Palette cache shared by Library cards. Keys are the cover model's stable cache identity.
 * Extraction runs off the main thread and publishes into snapshot state for visible buttons.
 */
internal object LibraryCoverPalette {
    val colors = mutableStateMapOf<String, Color>()
    private val cache = LruCache<String, Int>(256)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun load(key: String, image: Image) {
        cache.get(key)?.let {
            colors[key] = Color(it)
            return
        }
        if (key in colors) return
        scope.launch {
            val rgb = runCatching {
                val palette = Palette.from(image.toBitmap()).generate()
                palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
            }.getOrNull() ?: return@launch
            cache.put(key, rgb)
            withContext(Dispatchers.Main.immediate) {
                colors[key] = Color(rgb)
                if (colors.size > 256) colors.remove(colors.keys.first())
            }
        }
    }
}
