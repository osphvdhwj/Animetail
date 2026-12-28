package eu.kanade.presentation.components

import eu.kanade.domain.ui.model.NavPillDensity
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingIslandNavigationBarLayoutTest {

    @Test
    fun itemsKeepEqualWidthsRegardlessOfSelection() {
        assertEquals(1f, navPillItemWeight(true, true, NavPillDensity.STANDARD), 0f)
        assertEquals(1f, navPillItemWeight(false, true, NavPillDensity.STANDARD), 0f)
        assertEquals(1f, navPillItemWeight(true, false, NavPillDensity.STANDARD), 0f)
        assertEquals(1f, navPillItemWeight(false, false, NavPillDensity.STANDARD), 0f)
    }

    @Test
    fun compactAndIconOnlyItemsKeepEqualWidths() {
        assertEquals(1f, navPillItemWeight(true, true, NavPillDensity.COMPACT), 0f)
        assertEquals(1f, navPillItemWeight(false, true, NavPillDensity.COMPACT), 0f)
        assertEquals(1f, navPillItemWeight(true, true, NavPillDensity.ICON_ONLY), 0f)
        assertEquals(1f, navPillItemWeight(false, false, NavPillDensity.ICON_ONLY), 0f)
    }
}
