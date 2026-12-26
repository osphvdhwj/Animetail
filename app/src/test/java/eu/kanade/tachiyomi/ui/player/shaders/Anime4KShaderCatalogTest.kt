package eu.kanade.tachiyomi.ui.player.shaders

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Anime4KShaderCatalogTest {

    @Test
    fun `complete required asset set validates every preset chain`() {
        assertTrue(Anime4KShaderCatalog.isComplete(Anime4KShaderCatalog.requiredFiles.toSet()))
        assertEquals(
            Anime4KShaderCatalog.requiredFiles.size,
            Anime4KShaderCatalog.requiredFiles.distinct().size,
        )
    }

    @Test
    fun `missing asset rejects an otherwise complete catalog`() {
        val available = Anime4KShaderCatalog.requiredFiles.toMutableSet()
        available.remove("Anime4K_Upscale_CNN_x2_M.glsl")

        assertFalse(Anime4KShaderCatalog.isComplete(available))
    }

    @Test
    fun `duplicate required names and unknown preset references are rejected`() {
        assertFalse(
            Anime4KShaderCatalog.isValidCatalog(
                files = listOf("one.glsl", "one.glsl"),
                availableAssets = setOf("one.glsl"),
                presetChains = listOf(listOf("one.glsl")),
            ),
        )
        assertFalse(
            Anime4KShaderCatalog.isValidCatalog(
                files = listOf("one.glsl"),
                availableAssets = setOf("one.glsl"),
                presetChains = listOf(listOf("missing.glsl")),
            ),
        )
    }

    @Test
    fun `balanced A preset keeps restoration upscale downscale and final upscale order`() {
        assertEquals(
            listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Restore_CNN_M.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_Upscale_CNN_x2_M.glsl",
                "Anime4K_Darken_HQ.glsl",
                "Anime4K_Thin_HQ.glsl",
            ),
            Anime4KShaderCatalog.shadersFor(
                Anime4KShaderCatalog.Preset.A,
                Anime4KShaderCatalog.Quality.BALANCED,
            ),
        )
    }

    @Test
    fun `C plus fast preset keeps denoise downscale restore and upscale order`() {
        assertEquals(
            listOf(
                "Anime4K_Clamp_Highlights.glsl",
                "Anime4K_Upscale_Denoise_CNN_x2_S.glsl",
                "Anime4K_AutoDownscalePre_x2.glsl",
                "Anime4K_Restore_CNN_S.glsl",
                "Anime4K_Upscale_CNN_x2_S.glsl",
                "Anime4K_Darken_Fast.glsl",
                "Anime4K_Thin_Fast.glsl",
            ),
            Anime4KShaderCatalog.shadersFor(
                Anime4KShaderCatalog.Preset.C_PLUS,
                Anime4KShaderCatalog.Quality.FAST,
            ),
        )
    }

    @Test
    fun `all preset and quality chains are deterministic and reference required files`() {
        Anime4KShaderCatalog.Preset.entries.forEach { preset ->
            Anime4KShaderCatalog.Quality.entries.forEach { quality ->
                val first = Anime4KShaderCatalog.shadersFor(preset, quality)
                val second = Anime4KShaderCatalog.shadersFor(preset, quality)

                assertEquals(first, second)
                assertTrue(first.all { it in Anime4KShaderCatalog.requiredFiles })
            }
        }
    }

    @Test
    fun `applying a preset replaces only managed files and retains custom shaders`() {
        val directory = "/data/user/0/app/files/shaders/anime4k"
        val current = listOf(
            "$directory/Anime4K_Restore_CNN_M.glsl",
            "/sdcard/shaders/FilmGrain.glsl",
            "$directory/custom-user-shader.glsl",
        )
        val selected = listOf("$directory/Anime4K_Clamp_Highlights.glsl")

        assertEquals(
            selected + listOf(
                "/sdcard/shaders/FilmGrain.glsl",
                "$directory/custom-user-shader.glsl",
            ),
            Anime4KShaderCatalog.mergeManagedShaderPaths(current, selected, directory),
        )

        val windowsDirectory = "C:\\app\\files\\shaders\\anime4k"
        val windowsCurrent = listOf(
            "$windowsDirectory\\Anime4K_Thin_HQ.glsl",
            "$windowsDirectory\\custom-user-shader.glsl",
        )
        assertEquals(
            listOf("$windowsDirectory\\custom-user-shader.glsl"),
            Anime4KShaderCatalog.mergeManagedShaderPaths(windowsCurrent, emptyList(), windowsDirectory),
        )
    }

    @Test
    fun `off preset produces no shader chain`() {
        Anime4KShaderCatalog.Quality.entries.forEach { quality ->
            assertTrue(Anime4KShaderCatalog.shadersFor(Anime4KShaderCatalog.Preset.OFF, quality).isEmpty())
        }
    }
}
