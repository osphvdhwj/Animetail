package eu.kanade.tachiyomi.ui.player.controls

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HoldFor2xSpeedPolicyTest {
    @Test
    fun `hold target is exactly two times`() {
        assertEquals(2f, HOLD_FOR_2X_SPEED, 0f)
    }

    @Test
    fun `restore policy preserves the exact prior finite positive speed`() {
        assertEquals(1.375f, validHoldRestoreSpeed(1.375f) ?: Float.NaN, 0f)
        assertEquals(0.75f, validHoldRestoreSpeed(0.75f) ?: Float.NaN, 0f)
    }

    @Test
    fun `a second hold cannot replace the first restore speed`() {
        assertEquals(1.375f, holdRestoreSpeed(null, 1.375f) ?: Float.NaN, 0f)
        assertNull(holdRestoreSpeed(1.375f, 2f))
        assertNull(holdRestoreSpeed(null, Float.NaN))
    }

    @Test
    fun `restore policy rejects invalid prior speeds`() {
        assertNull(validHoldRestoreSpeed(0f))
        assertNull(validHoldRestoreSpeed(-1f))
        assertNull(validHoldRestoreSpeed(Float.NaN))
        assertNull(validHoldRestoreSpeed(Float.POSITIVE_INFINITY))
        assertNull(validHoldRestoreSpeed(Float.NEGATIVE_INFINITY))
    }
}
