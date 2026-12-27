package eu.kanade.tachiyomi.ui.player.shaders

import android.content.Context
import android.content.res.AssetManager
import io.mockk.every
import io.mockk.match
import io.mockk.mockk
import io.mockk.verify
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import `is`.xyz.mpv.MPV
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Anime4KShaderManagerTest {

    @Test
    fun `initialize installs every bundled shader on first use`() = withFilesDir { filesDir ->
        val manager = Anime4KShaderManager(context(filesDir, assets()))
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)

        assertTrue(manager.initialize())
        Anime4KShaderCatalog.requiredFiles.forEach { name ->
            assertEquals("fresh-$name", File(installDirectory, name).readText())
        }
    }

    @Test
    fun `initialize replaces stale non empty files with bundled shader assets`() = withFilesDir { filesDir ->
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY).apply { mkdirs() }
        Anime4KShaderCatalog.requiredFiles.forEach { name ->
            File(installDirectory, name).writeText("stale-$name")
        }

        val manager = Anime4KShaderManager(context(filesDir, assets()))

        assertTrue(manager.initialize())
        Anime4KShaderCatalog.requiredFiles.forEach { name ->
            assertEquals("fresh-$name", File(installDirectory, name).readText())
        }
    }

    @Test
    fun `initialize rejects a bundle with a missing required shader`() = withFilesDir { filesDir ->
        val available = Anime4KShaderCatalog.requiredFiles.dropLast(1)
        val bundled = assets(available = available)
        val manager = Anime4KShaderManager(context(filesDir, bundled))

        assertFalse(manager.initialize())
        assertFalse(File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY).exists())
    }

    @Test
    fun `initialize can retry after a partial asset copy failure`() = withFilesDir { filesDir ->
        val failingName = Anime4KShaderCatalog.requiredFiles[1]
        var failFirstAttempt = true
        val bundled = assets(
            openAsset = { name ->
                if (failFirstAttempt && name == failingName) {
                    failFirstAttempt = false
                    throw IOException("simulated partial-copy failure")
                }
                ByteArrayInputStream("fresh-$name".toByteArray())
            },
        )
        val manager = Anime4KShaderManager(context(filesDir, bundled))
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)

        assertFalse(manager.initialize())
        assertTrue(File(installDirectory, Anime4KShaderCatalog.requiredFiles.first()).exists())

        assertTrue(manager.initialize())
        Anime4KShaderCatalog.requiredFiles.forEach { name ->
            assertEquals("fresh-$name", File(installDirectory, name).readText())
        }
    }

    @Test
    fun `apply returns false when MPV shader property cannot be read`() = withFilesDir { filesDir ->
        val mpv = mockk<MPV>()
        every { mpv.getPropertyString("glsl-shaders") } throws IllegalStateException("MPV is closed")
        val manager = Anime4KShaderManager(context(filesDir, mockk()))

        assertFalse(manager.apply(mpv, Anime4KShaderCatalog.Preset.OFF))
    }

    @Test
    fun `apply returns false when MPV shader property cannot be written`() = withFilesDir { filesDir ->
        val mpv = mockk<MPV>()
        val managed = File(
            File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY),
            Anime4KShaderCatalog.requiredFiles.first(),
        ).absolutePath
        every { mpv.getPropertyString("glsl-shaders") } returns "$managed:custom.glsl"
        every { mpv.setPropertyString("glsl-shaders", any()) } throws IllegalStateException("MPV is closed")
        val manager = Anime4KShaderManager(context(filesDir, mockk()))

        assertFalse(manager.apply(mpv, Anime4KShaderCatalog.Preset.OFF))
    }

    @Test
    fun `applying an unchanged preset does not rewrite the MPV shader chain`() = withFilesDir { filesDir ->
        val mpv = mockk<MPV>(relaxed = true)
        val manager = Anime4KShaderManager(context(filesDir, assets()))
        assertTrue(manager.initialize())
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)
        val selected = Anime4KShaderCatalog.shadersFor(
            Anime4KShaderCatalog.Preset.A,
            Anime4KShaderCatalog.Quality.FAST,
        ).map { File(installDirectory, it).absolutePath }
        every { mpv.getPropertyString("glsl-shaders") } returns selected.joinToString(":")

        assertTrue(manager.apply(mpv, Anime4KShaderCatalog.Preset.A, Anime4KShaderCatalog.Quality.FAST))

        verify(exactly = 0) { mpv.setPropertyString("glsl-shaders", any()) }
    }

    @Test
    fun `OFF removes managed shaders without installing assets or removing custom shaders`() = withFilesDir { filesDir ->
        val assets = mockk<AssetManager>()
        val mpv = mockk<MPV>(relaxed = true)
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)
        val managed = File(installDirectory, Anime4KShaderCatalog.requiredFiles.first()).absolutePath
        val custom = "/custom/user-shader.glsl"
        every { mpv.getPropertyString("glsl-shaders") } returns "$managed:$custom"
        val manager = Anime4KShaderManager(context(filesDir, assets))

        assertTrue(manager.apply(mpv, Anime4KShaderCatalog.Preset.OFF))

        verify { mpv.setPropertyString("glsl-shaders", custom) }
        verify(exactly = 0) { assets.list(Anime4KShaderCatalog.ASSET_DIRECTORY) }
    }

    @Test
    fun `applying a preset replaces managed paths and preserves custom shaders`() = withFilesDir { filesDir ->
        val bundled = assets()
        val mpv = mockk<MPV>(relaxed = true)
        val installDirectory = File(filesDir, Anime4KShaderCatalog.INSTALL_DIRECTORY)
        val previousManaged = File(installDirectory, Anime4KShaderCatalog.requiredFiles.last()).absolutePath
        val custom = "/custom/user-shader.glsl"
        every { mpv.getPropertyString("glsl-shaders") } returns "$previousManaged:$custom"
        val manager = Anime4KShaderManager(context(filesDir, bundled))
        val expectedFirst = File(
            installDirectory,
            Anime4KShaderCatalog.shadersFor(
                Anime4KShaderCatalog.Preset.A,
                Anime4KShaderCatalog.Quality.FAST,
            ).first(),
        ).absolutePath

        assertTrue(manager.apply(mpv, Anime4KShaderCatalog.Preset.A, Anime4KShaderCatalog.Quality.FAST))

        verify {
            mpv.setPropertyString(
                "glsl-shaders",
                match { value ->
                    value.endsWith(custom) &&
                        value.startsWith(expectedFirst) &&
                        value.split(':').count { it == expectedFirst } == 1
                },
            )
        }
    }

    private fun context(filesDir: File, assets: AssetManager): Context = mockk<Context>().also { context ->
        every { context.filesDir } returns filesDir
        every { context.assets } returns assets
    }

    private fun assets(
        available: List<String> = Anime4KShaderCatalog.requiredFiles,
        openAsset: (String) -> InputStream = { name -> ByteArrayInputStream("fresh-$name".toByteArray()) },
    ): AssetManager = mockk<AssetManager>().also { assets ->
        every { assets.list(Anime4KShaderCatalog.ASSET_DIRECTORY) } returns available.toTypedArray()
        every { assets.open(any()) } answers {
            openAsset(firstArg<String>().substringAfterLast('/'))
        }
    }

    private fun withFilesDir(block: (File) -> Unit) {
        val filesDir = Files.createTempDirectory("anime4k-shaders").toFile()
        try {
            block(filesDir)
        } finally {
            filesDir.deleteRecursively()
        }
    }
}
