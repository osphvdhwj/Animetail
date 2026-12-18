package eu.kanade.tachiyomi.ui.more
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoHiddenPathCacheMemoizationTest { @Test fun checksEachDirectoryMarkerOnlyOnce() { var checks = 0; val cache = LocalVideoHiddenPathCache(File("/storage/emulated/0")) { checks++; false }; cache.isHidden("/storage/emulated/0/Movies/a.mp4", null); val first = checks; cache.isHidden("/storage/emulated/0/Movies/b.mp4", null); assertEquals(first, checks) } }