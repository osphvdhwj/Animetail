package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalVideoResumePlaybackPolicyTest {
    @Test
    fun `restore requires enabled preference local URI and positive saved position`() {
        assertTrue(LocalVideoResumePolicy.shouldRestore(true, true, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(false, true, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(true, false, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(true, true, 0L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(true, true, -1L))
    }

    @Test
    fun `persist requires enabled local playback that has actually started`() {
        assertFalse(LocalVideoResumePolicy.shouldPersist(false, true, true, true, null, "content://a", 0L, 0L))
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, false, true, true, null, "https://a", 0L, 0L))
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, true, false, true, null, "content://a", 0L, 0L))
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://a", "content://a", 10L, 12L))
    }

    @Test
    fun `persist writes immediately for a new URI or forced lifecycle save`() {
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, false, null, "content://a", 0L, 0L))
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, true, "content://a", "content://a", 10L, 10L))
    }

    @Test
    fun `persist is throttled by progress delta but accepts backward seeks`() {
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://a", "content://a", 10L, 14L))
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://a", "content://a", 10L, 15L))
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://a", "content://a", 15L, 10L))
    }

    @Test
    fun `positions within one second of known duration are treated as complete`() {
        assertTrue(LocalVideoResumePolicy.isAtEnd(99L, 100f))
        assertTrue(LocalVideoResumePolicy.isAtEnd(100L, 100f))
        assertFalse(LocalVideoResumePolicy.isAtEnd(98L, 100f))
        assertFalse(LocalVideoResumePolicy.isAtEnd(100L, 0f))
        assertFalse(LocalVideoResumePolicy.isAtEnd(100L, Float.NaN))
    }
}
