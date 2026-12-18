package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterAudioFallbackTest {
    @Test fun recognizesFilenameWhenProviderMimeIsGeneric() {
        assertTrue(LocalMediaBrowserFilter.matches("audio", "application/octet-stream", false, "track.FLAC"))
    }
}
