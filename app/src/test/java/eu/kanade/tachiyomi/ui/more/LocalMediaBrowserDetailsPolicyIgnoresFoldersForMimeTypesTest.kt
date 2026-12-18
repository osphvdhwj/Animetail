package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyIgnoresFoldersForMimeTypesTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(
            LocalMediaBrowserDetailItem("folder", "vnd.android.document/directory", true, 0L, 0L, "content://folder"),
        ))
        assertEquals(emptyList<String>(), summary.mimeTypes)
    }
}
