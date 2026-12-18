package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserPathTest {
    @Test fun encodeDecodePreservesBreadcrumbs() {
        val path = listOf("primary:", "primary:Movies", "primary:Movies/Anime")
        assertEquals(path, LocalMediaBrowserPath.decode("primary:", LocalMediaBrowserPath.encode(path)))
    }

    @Test fun restoreDropsEntriesBeforeRootAndDuplicates() {
        assertEquals(
            listOf("root", "child", "grandchild"),
            LocalMediaBrowserPath.normalize("root", listOf("stale", "root", "child", "child", "grandchild")),
        )
    }

    @Test fun invalidSavedPathFallsBackToRoot() {
        assertEquals(listOf("root"), LocalMediaBrowserPath.decode("root", "old\nfolder"))
    }
}
