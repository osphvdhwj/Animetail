package mihon.core.migration.migrations

import eu.kanade.tachiyomi.ui.player.Debanding
import eu.kanade.tachiyomi.ui.player.VideoAspect
import eu.kanade.tachiyomi.ui.player.settings.SubtitleAssOverride
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.TriState

class TriStateAndEnumReplayMigrationTest {

    @Test
    fun `legacy boolean tri-state conversion preserves true and false distinctly`() {
        assertEquals(1, legacyBooleanToTriState(true))
        assertEquals(0, legacyBooleanToTriState(false))
        assertNull(legacyBooleanToTriState(null))
        assertNull(legacyBooleanToTriState("true"))
    }

    @Test
    fun `legacy tri-state integers map to enum values and accept already serialized values`() {
        assertEquals(TriState.ENABLED_IS, legacyTriState(1))
        assertEquals(TriState.ENABLED_NOT, legacyTriState(2))
        assertEquals(TriState.DISABLED, legacyTriState(0))
        assertEquals(TriState.ENABLED_IS, legacyTriState("ENABLED_IS"))
        assertNull(legacyTriState(null))
        assertNull(legacyTriState("unknown"))
    }

    @Test
    fun `debanding ordinal conversion safely handles unknown values`() {
        assertEquals(Debanding.None, legacyDebanding(0))
        assertEquals(Debanding.CPU, legacyDebanding(1))
        assertEquals(Debanding.GPU, legacyDebanding(2))
        assertEquals(Debanding.None, legacyDebanding(99))
        assertNull(legacyDebanding(null))
    }

    @Test
    fun `video aspect ordinal conversion safely handles unknown values`() {
        assertEquals(VideoAspect.Crop, legacyVideoAspect(0))
        assertEquals(VideoAspect.Fit, legacyVideoAspect(1))
        assertEquals(VideoAspect.Stretch, legacyVideoAspect(2))
        assertEquals(VideoAspect.Fit, legacyVideoAspect(99))
        assertNull(legacyVideoAspect(null))
    }

    @Test
    fun `subtitle ASS boolean conversion preserves the historical default when absent`() {
        assertEquals(SubtitleAssOverride.Force, legacySubtitleAssOverride(true))
        assertEquals(SubtitleAssOverride.No, legacySubtitleAssOverride(false))
        assertNull(legacySubtitleAssOverride(null))
    }
}
