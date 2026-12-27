package animetail.feature.mpvfiles

import org.junit.jupiter.api.Assertions.assertFalse
import java.lang.reflect.Modifier
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MpvConfigCopyPolicyTest {

    @Test
    fun `completed copy skips ordinary repeat calls`() {
        assertTrue(shouldSkipMpvConfigCopy(force = false, copiedThisSession = true, copyActive = false))
    }

    @Test
    fun `forced copy can replace a previously completed copy`() {
        assertFalse(shouldSkipMpvConfigCopy(force = true, copiedThisSession = true, copyActive = false))
    }

    @Test
    fun `active copy is never started a second time`() {
        assertTrue(shouldSkipMpvConfigCopy(force = true, copiedThisSession = false, copyActive = true))
    }

    @Test
    fun `forced refresh is queued behind an active copy`() {
        assertTrue(shouldQueueMpvConfigCopy(force = true, copyActive = true))
    }

    @Test
    fun `ordinary duplicate request does not queue another copy`() {
        assertFalse(shouldQueueMpvConfigCopy(force = false, copyActive = true))
    }


    @Test
    fun `copy scheduling entry point is synchronized across callers`() {
        val method = MpvConfig::class.java.getDeclaredMethod("copyFiles", Boolean::class.javaPrimitiveType!!)
        assertTrue(Modifier.isSynchronized(method.modifiers))
    }

    @Test
    fun `failed or not yet completed copy remains eligible for retry`() {
        assertFalse(shouldSkipMpvConfigCopy(force = false, copiedThisSession = false, copyActive = false))
    }
}
