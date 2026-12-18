package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserMetadataNegativeSizeTest {
    @Test fun normalizesProviderMetadata() {
        assertEquals(0L, LocalMediaBrowserMetadataPolicy.normalizeSize(-1L))
    }
}
