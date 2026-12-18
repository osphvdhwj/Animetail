package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserMetadataPositiveSizeTest {
    @Test fun normalizesProviderMetadata() {
        assertEquals(987654321L, LocalMediaBrowserMetadataPolicy.normalizeSize(987654321L))
    }
}
