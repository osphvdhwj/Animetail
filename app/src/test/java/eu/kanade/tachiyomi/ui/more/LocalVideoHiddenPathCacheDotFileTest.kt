package eu.kanade.tachiyomi.ui.more
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoHiddenPathCacheDotFileTest { @Test fun hidesDotDirectorySegments() { val cache = LocalVideoHiddenPathCache(File("/storage/emulated/0")) { false }; assertTrue(cache.isHidden("/storage/emulated/0/Movies/.private/a.mp4", null)) } }