package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserQuickActionsPolicyTest {
    @Test fun acceptsSupportedStreamSchemes() {
        assertTrue(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("https://example.com/video.mp4"))
        assertTrue(LocalMediaBrowserQuickActionsPolicy.isPlayableLink(" http://example.com/live " ))
        assertTrue(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("rtsp://example.com/stream"))
        assertTrue(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("smb://server/share/file.mkv"))
    }

    @Test fun rejectsUnsupportedOrMalformedLinks() {
        assertFalse(LocalMediaBrowserQuickActionsPolicy.isPlayableLink(""))
        assertFalse(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("javascript:alert(1)"))
        assertFalse(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("file:///sdcard/video.mp4"))
        assertFalse(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("https://example.com/a b.mp4"))
        assertFalse(LocalMediaBrowserQuickActionsPolicy.isPlayableLink("not a url"))
    }

    @Test fun picksMostRecentlyPlayedVisibleVideoFirst() {
        assertEquals(
            "content://media/2",
            LocalMediaBrowserQuickActionsPolicy.playTarget(
                recentlyPlayedUris = listOf("content://media/3", "content://media/2"),
                visibleUris = listOf("content://media/1", "content://media/2"),
            ),
        )
    }

    @Test fun fallsBackToFirstVisibleVideo() {
        assertEquals(
            "content://media/1",
            LocalMediaBrowserQuickActionsPolicy.playTarget(
                recentlyPlayedUris = listOf("content://media/9"),
                visibleUris = listOf("content://media/1", "content://media/2"),
            ),
        )
    }

    @Test fun returnsNullWhenNothingIsVisible() {
        assertNull(LocalMediaBrowserQuickActionsPolicy.playTarget(listOf("content://media/1"), emptyList()))
    }
}
