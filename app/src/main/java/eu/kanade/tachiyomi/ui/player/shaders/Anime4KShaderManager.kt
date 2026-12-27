package eu.kanade.tachiyomi.ui.player.shaders

import android.content.Context
import androidx.annotation.WorkerThread
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import `is`.xyz.mpv.MPV

/**
 * Installs bundled Anime4K shader files and applies their chain to Animetail's
 * existing MPV instance. User-configured shaders are retained when toggling presets.
 */
@Inject
@SingleIn(AppScope::class)
class Anime4KShaderManager(private val context: Context) {
    private val installDirectory = File(context.filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)

    @Volatile
    private var initialized = false

    @WorkerThread
    @Synchronized
    fun initialize(): Boolean {
        if (initialized && Anime4KShaderCatalog.requiredFiles.all { File(installDirectory, it).length() > 0 }) {
            return true
        }

        return runCatching {
            val bundledAssets = context.assets.list(Anime4KShaderCatalog.ASSET_DIRECTORY).orEmpty().toSet()
            check(Anime4KShaderCatalog.isComplete(bundledAssets)) {
                "Anime4K shader catalog references missing or duplicate assets"
            }
            if (!installDirectory.exists() && !installDirectory.mkdirs()) {
                error("Unable to create Anime4K shader directory")
            }
            Anime4KShaderCatalog.requiredFiles.forEach { name ->
                val destination = File(installDirectory, name)
                // Refresh every bundled file on first initialization so app updates cannot leave
                // stale non-empty shader files in filesDir.
                context.assets.open("${Anime4KShaderCatalog.ASSET_DIRECTORY}/$name").use { input ->
                    destination.outputStream().use(input::copyTo)
                }
            }
            check(Anime4KShaderCatalog.requiredFiles.all { File(installDirectory, it).length() > 0 }) {
                "Anime4K asset installation incomplete"
            }
            initialized = true
            true
        }.getOrElse {
            initialized = false
            false
        }
    }

    /**
     * Applies a preset while keeping third-party and user-installed GLSL entries.
     * The existing player MPV handle is used; no native engine is constructed here.
     */
    @WorkerThread
    @Synchronized
    fun apply(
        mpv: MPV,
        preset: Anime4KShaderCatalog.Preset,
        quality: Anime4KShaderCatalog.Quality = Anime4KShaderCatalog.Quality.BALANCED,
    ): Boolean {
        if (preset != Anime4KShaderCatalog.Preset.OFF && !initialize()) return false

        val currentProperty = runCatching { mpv.getPropertyString("glsl-shaders") }.getOrElse {
            return false
        }
        val current = currentProperty
            ?.split(':')
            ?.map(String::trim)
            ?.filter(String::isNotEmpty)
            .orEmpty()

        val selected = Anime4KShaderCatalog.shadersFor(preset, quality)
            .map { File(installDirectory, it).absolutePath }
        val merged = Anime4KShaderCatalog.mergeManagedShaderPaths(
            current = current,
            selected = selected,
            installDirectory = installDirectory.absolutePath,
        )
        if (merged == current) return true

        return runCatching {
            mpv.setPropertyString("glsl-shaders", merged.joinToString(":"))
            true
        }.getOrDefault(false)
    }
}
