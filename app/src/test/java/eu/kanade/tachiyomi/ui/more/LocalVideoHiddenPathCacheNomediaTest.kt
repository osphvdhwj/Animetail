package eu.kanade.tachiyomi.ui.more
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoHiddenPathCacheNomediaTest { @Test fun detectsMarkerInParentDirectory() { val cache = LocalVideoHiddenPathCache(File("/storage/emulated/0")) { it.path == "/storage/emulated/0/Movies/.nomedia" }; assertTrue(cache.isHidden("/storage/emulated/0/Movies/Season/a.mp4", null)) } }