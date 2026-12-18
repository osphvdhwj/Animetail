package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserMetadataMillisecondsTimeTest {
    @Test fun normalizesProviderMetadata() {
        assertEquals(1_700_000_000L, LocalMediaBrowserMetadataPolicy.normalizeModifiedTime(1_700_000_000_000L))
    }
}
