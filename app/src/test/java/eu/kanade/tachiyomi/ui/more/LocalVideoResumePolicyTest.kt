package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalVideoResumePolicyTest {
    @Test
    fun `restore requires enabled local uri and positive saved position`() {
        assertTrue(LocalVideoResumePolicy.shouldRestore(true, true, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(false, true, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(true, false, 42L))
        assertFalse(LocalVideoResumePolicy.shouldRestore(true, true, 0L))
    }

    @Test
    fun `persistence requires enabled local playback after it starts`() {
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, true, false, true, null, "content://video", 0L, 20L))
        assertFalse(LocalVideoResumePolicy.shouldPersist(false, true, true, true, null, "content://video", 0L, 20L))
        assertFalse(LocalVideoResumePolicy.shouldPersist(true, false, true, true, null, "https://video", 0L, 20L))
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://video", "content://video", 10L, 15L))
        assertTrue(LocalVideoResumePolicy.shouldPersist(true, true, true, false, "content://old", "content://video", 10L, 11L))
    }

    @Test
    fun `completed position is detected with one second buffer`() {
        assertTrue(LocalVideoResumePolicy.isAtEnd(99L, 100f))
        assertTrue(LocalVideoResumePolicy.isAtEnd(100L, 100f))
        assertFalse(LocalVideoResumePolicy.isAtEnd(98L, 100f))
        assertFalse(LocalVideoResumePolicy.isAtEnd(100L, 0f))
    }
}
