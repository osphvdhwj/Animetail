package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserMetadataNegativeTimeTest {
    @Test fun normalizesProviderMetadata() {
        assertEquals(0L, LocalMediaBrowserMetadataPolicy.normalizeModifiedTime(-100L))
    }
}
