package eu.kanade.presentation.components

import eu.kanade.domain.ui.model.NavPillStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingIslandNavigationBarLayoutTest {

    @Test
    fun expandingAndCompactStylesGiveSelectedItemExtraWidth() {
        assertEquals(1f, navPillItemWeight(NavPillStyle.EXPANDING_PILL, selected = false), 0f)
        assertEquals(2.4f, navPillItemWeight(NavPillStyle.EXPANDING_PILL, selected = true), 0f)
        assertEquals(1f, navPillItemWeight(NavPillStyle.COMPACT_INNER_PILL, selected = false), 0f)
        assertEquals(2.4f, navPillItemWeight(NavPillStyle.COMPACT_INNER_PILL, selected = true), 0f)
    }

    @Test
    fun glassStackedStyleKeepsEqualWidths() {
        assertEquals(1f, navPillItemWeight(NavPillStyle.GLASS_STACKED, selected = false), 0f)
        assertEquals(1f, navPillItemWeight(NavPillStyle.GLASS_STACKED, selected = true), 0f)
    }
}
