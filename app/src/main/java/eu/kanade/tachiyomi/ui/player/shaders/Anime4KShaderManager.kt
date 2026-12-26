package eu.kanade.tachiyomi.ui.player.shaders

import android.content.Context
import androidx.annotation.WorkerThread
import java.io.File
import `is`.xyz.mpv.MPV

/**
 * Installs bundled Anime4K shader files and applies their chain to Animetail's
 * existing MPV instance. User-configured shaders are retained when toggling presets.
 */
internal class Anime4KShaderManager(private val context: Context) {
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
                // Re-copy on each initialization if an asset changed or was truncated.
                if (!destination.isFile || destination.length() == 0L) {
                    context.assets.open("${Anime4KShaderCatalog.ASSET_DIRECTORY}/$name").use { input ->
                        destination.outputStream().use(input::copyTo)
                    }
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
    fun apply(
        mpv: MPV,
        preset: Anime4KShaderCatalog.Preset,
        quality: Anime4KShaderCatalog.Quality = Anime4KShaderCatalog.Quality.BALANCED,
    ): Boolean {
        if (preset != Anime4KShaderCatalog.Preset.OFF && !initialize()) return false

        val current = mpv.getPropertyString("glsl-shaders")
            ?.split(':')
            ?.map(String::trim)
            ?.filter(String::isNotEmpty)
            .orEmpty()

        val retained = current.filterNot(::isManagedShader)
        val selected = Anime4KShaderCatalog.shadersFor(preset, quality)
            .map { File(installDirectory, it).absolutePath }

        return runCatching {
            mpv.setPropertyString("glsl-shaders", (selected + retained).joinToString(":"))
            true
        }.getOrDefault(false)
    }

    private fun isManagedShader(path: String): Boolean {
        val normalized = path.replace('\\', '/')
        return normalized.startsWith(installDirectory.absolutePath.replace('\\', '/') + "/") &&
            File(normalized).name in Anime4KShaderCatalog.requiredFiles
    }
}
