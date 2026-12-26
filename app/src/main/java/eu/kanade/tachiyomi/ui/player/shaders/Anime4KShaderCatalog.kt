package eu.kanade.tachiyomi.ui.player.shaders

/**
 * Bundled Anime4K assets imported for the Animetail MPV renderer.
 *
 * Keep this catalog independent of the player UI so the native MPV session can
 * load the files without adopting mpvRx's application-specific playback stack.
 */
internal object Anime4KShaderCatalog {
    const val ASSET_DIRECTORY = "shaders/anime4k"
    const val INSTALL_DIRECTORY = "shaders/anime4k"

    enum class Quality(val suffix: String) {
        FAST("S"),
        BALANCED("M"),
        HIGH("L"),
    }

    enum class Preset {
        OFF,
        A,
        B,
        C,
        A_PLUS,
        B_PLUS,
        C_PLUS,
    }

    val requiredFiles = listOf(
        "Anime4K_Clamp_Highlights.glsl",
        "Anime4K_AutoDownscalePre_x2.glsl",
        "Anime4K_Restore_CNN_S.glsl",
        "Anime4K_Restore_CNN_M.glsl",
        "Anime4K_Restore_CNN_L.glsl",
        "Anime4K_Restore_CNN_Soft_S.glsl",
        "Anime4K_Restore_CNN_Soft_M.glsl",
        "Anime4K_Restore_CNN_Soft_L.glsl",
        "Anime4K_Upscale_CNN_x2_S.glsl",
        "Anime4K_Upscale_CNN_x2_M.glsl",
        "Anime4K_Upscale_CNN_x2_L.glsl",
        "Anime4K_Upscale_Denoise_CNN_x2_S.glsl",
        "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
        "Anime4K_Upscale_Denoise_CNN_x2_L.glsl",
        "Anime4K_Darken_Fast.glsl",
        "Anime4K_Darken_HQ.glsl",
        "Anime4K_Darken_VeryFast.glsl",
        "Anime4K_Thin_Fast.glsl",
        "Anime4K_Thin_HQ.glsl",
        "Anime4K_Thin_VeryFast.glsl",
        "Anime4K_Deblur_DoG.glsl",
        "Anime4K_Deblur_Original.glsl",
    )

    internal fun isValidCatalog(
        files: List<String>,
        availableAssets: Set<String>,
        presetChains: List<List<String>>,
    ): Boolean {
        if (files.isEmpty() || files.size != files.distinct().size) return false
        if (!availableAssets.containsAll(files)) return false
        return presetChains.all { chain -> chain.all(files::contains) }
    }

    internal fun isComplete(availableAssets: Set<String>): Boolean {
        val chains = Preset.entries.flatMap { preset ->
            Quality.entries.map { quality -> shadersFor(preset, quality) }
        }
        return isValidCatalog(requiredFiles, availableAssets, chains)
    }

    internal fun mergeManagedShaderPaths(
        current: List<String>,
        selected: List<String>,
        installDirectory: String,
    ): List<String> {
        val managedRoot = installDirectory.replace('\\', '/').trimEnd('/') + "/"
        val retained = current.filterNot { path ->
            val normalized = path.replace('\\', '/')
            normalized.startsWith(managedRoot) && normalized.substringAfterLast('/') in requiredFiles
        }
        return selected + retained
    }

    fun shadersFor(preset: Preset, quality: Quality): List<String> {
        if (preset == Preset.OFF) return emptyList()
        val q = quality.suffix
        val chain = mutableListOf("Anime4K_Clamp_Highlights.glsl")

        when (preset) {
            Preset.A -> {
                chain += "Anime4K_Restore_CNN_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.B -> {
                chain += "Anime4K_Restore_CNN_Soft_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.C -> {
                chain += "Anime4K_Upscale_Denoise_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.A_PLUS -> {
                chain += "Anime4K_Restore_CNN_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Restore_CNN_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.B_PLUS -> {
                chain += "Anime4K_Restore_CNN_Soft_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Restore_CNN_Soft_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.C_PLUS -> {
                chain += "Anime4K_Upscale_Denoise_CNN_x2_$q.glsl"
                chain += "Anime4K_AutoDownscalePre_x2.glsl"
                chain += "Anime4K_Restore_CNN_$q.glsl"
                chain += "Anime4K_Upscale_CNN_x2_$q.glsl"
            }
            Preset.OFF -> Unit
        }

        // Optional edge/detail passes use mpvRx's mobile-friendly ordering.
        chain += if (quality == Quality.FAST) "Anime4K_Darken_Fast.glsl" else "Anime4K_Darken_HQ.glsl"
        chain += if (quality == Quality.FAST) "Anime4K_Thin_Fast.glsl" else "Anime4K_Thin_HQ.glsl"
        return chain
    }
}
