package eu.kanade.tachiyomi.ui.player.shaders

import android.content.Context
import android.content.res.AssetManager
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Anime4KShaderManagerTest {

    @Test
    fun `initialize replaces stale non empty files with bundled shader assets`() {
        val filesDir = Files.createTempDirectory("anime4k-shaders").toFile()
        try {
            val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY).apply { mkdirs() }
            Anime4KShaderCatalog.requiredFiles.forEach { name ->
                File(installDirectory, name).writeText("stale-$name")
            }

            val assets = mockk<AssetManager>()
            val context = mockk<Context>()
            every { context.filesDir } returns filesDir
            every { context.assets } returns assets
            every { assets.list(Anime4KShaderCatalog.ASSET_DIRECTORY) } returns
                Anime4KShaderCatalog.requiredFiles.toTypedArray()
            Anime4KShaderCatalog.requiredFiles.forEach { name ->
                every { assets.open("${Anime4KShaderCatalog.ASSET_DIRECTORY}/$name") } returns
                    ByteArrayInputStream("fresh-$name".toByteArray())
            }

            val manager = Anime4KShaderManager(context)

            assertTrue(manager.initialize())
            Anime4KShaderCatalog.requiredFiles.forEach { name ->
                assertEquals("fresh-$name", File(installDirectory, name).readText())
            }
        } finally {
            filesDir.deleteRecursively()
        }
    }
}
