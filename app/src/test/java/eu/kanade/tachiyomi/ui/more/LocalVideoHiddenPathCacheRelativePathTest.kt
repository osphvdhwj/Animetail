package eu.kanade.tachiyomi.ui.more
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoHiddenPathCacheRelativePathTest { @Test fun resolvesRelativePathAgainstStorageRoot() { val cache = LocalVideoHiddenPathCache(File("/storage/emulated/0")) { it.path.endsWith("/Movies/.nomedia") }; assertTrue(cache.isHidden(null, "Movies/")) } }