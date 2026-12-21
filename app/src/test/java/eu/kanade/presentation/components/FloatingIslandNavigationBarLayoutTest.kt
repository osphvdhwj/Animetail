package eu.kanade.presentation.components

import eu.kanade.domain.ui.model.NavPillDensity
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingIslandNavigationBarLayoutTest {

    @Test
    fun selectedNormalItemGetsRoomForItsLabel() {
        assertEquals(1.65f, navPillItemWeight(true, true, NavPillDensity.STANDARD), 0f)
    }

    @Test
    fun selectedCompactItemGetsRoomForItsLabel() {
        assertEquals(1.65f, navPillItemWeight(true, true, NavPillDensity.COMPACT), 0f)
    }

    @Test
    fun iconOnlyModeKeepsEqualItemWidths() {
        assertEquals(1f, navPillItemWeight(true, true, NavPillDensity.ICON_ONLY), 0f)
    }

    @Test
    fun allNormalItemsGetLabelSpaceWhenLabelsAreEnabled() {
        assertEquals(1.65f, navPillItemWeight(false, true, NavPillDensity.STANDARD), 0f)
    }

    @Test
    fun selectedItemKeepsItsLabelWhenAlwaysShowLabelsIsDisabled() {
        assertEquals(1.65f, navPillItemWeight(true, false, NavPillDensity.STANDARD), 0f)
    }

    @Test
    fun unselectedItemsStayCompactWhenAlwaysShowLabelsIsDisabled() {
        assertEquals(1f, navPillItemWeight(false, false, NavPillDensity.STANDARD), 0f)
    }
}
