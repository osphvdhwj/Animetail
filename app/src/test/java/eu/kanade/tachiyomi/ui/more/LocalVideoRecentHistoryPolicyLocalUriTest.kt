package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVideoRecentHistoryPolicyLocalUriTest {

    @Test
    fun localContentAndFileUrisAreRecorded() {
        assertTrue(LocalVideoRecentHistoryPolicy.isLocalUri("content://media/external/video/42"))
        assertTrue(LocalVideoRecentHistoryPolicy.isLocalUri("file:///storage/emulated/0/video.mp4"))
    }

    @Test
    fun remoteAndNonLocalUrisAreNotRecorded() {
        assertFalse(LocalVideoRecentHistoryPolicy.isLocalUri("https://example.com/video.mp4"))
        assertFalse(LocalVideoRecentHistoryPolicy.isLocalUri("magnet:?xt=urn:btih:abc"))
    }
}
