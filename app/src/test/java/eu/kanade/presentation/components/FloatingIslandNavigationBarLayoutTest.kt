package eu.kanade.presentation.components

import eu.kanade.domain.ui.model.NavPillDensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import io.kotest.matchers.shouldBe
import androidx.compose.ui.unit.dp
import org.junit.Test

class FloatingIslandNavigationBarLayoutTest {

    @Test
    fun sixOrMoreItemsUseIconOnlyPresentation() {
        navPillPresentation(NavPillDensity.STANDARD, alwaysShowLabel = true, itemCount = 6) shouldBe
            NavPillPresentation(NavPillDensity.ICON_ONLY, alwaysShowLabel = false)
    }

    @Test
    fun fourOrFiveItemsKeepOnlyTheSelectedLabel() {
        navPillPresentation(NavPillDensity.STANDARD, alwaysShowLabel = true, itemCount = 5) shouldBe
            NavPillPresentation(NavPillDensity.STANDARD, alwaysShowLabel = false)
    }

    @Test
    fun threeItemsRespectAlwaysShowLabel() {
        navPillPresentation(NavPillDensity.COMPACT, alwaysShowLabel = true, itemCount = 3) shouldBe
            NavPillPresentation(NavPillDensity.COMPACT, alwaysShowLabel = true)
    }

    @Test
    fun eightIconOnlyItemsReserve48DpAndScrollWithinThe320DpViewport() {
        val contentWidth = navPillContentWidth(
            viewportWidth = 288.dp,
            itemCount = 8,
            unselectedWeight = 1f,
            selectedWeight = 1f,
            gap = 2.dp,
            minimumUnitWidth = 48.dp,
        )
        val unit = navPillUnitWidth(
            maxWidth = contentWidth,
            itemCount = 8,
            unselectedWeight = 1f,
            selectedWeight = 1f,
            gap = 2.dp,
        )

        contentWidth shouldBe 398.dp
        unit shouldBe 48.dp
        navPillScrollOffset(0.dp, 48.dp, 288.dp, contentWidth) shouldBe 0.dp
        navPillScrollOffset(350.dp, 48.dp, 288.dp, contentWidth) shouldBe 110.dp
    }

    @Test
    fun zeroItemsHaveNoIndicator() {
        navPillIndicatorWidth(100.dp, itemCount = 0, selectedWeight = 1.65f) shouldBe 0.dp
        navPillIndicatorOffset(100.dp, 2.dp, 1f, selectedIndex = 0, itemCount = 0) shouldBe 0.dp
    }

    @Test
    fun oneItemFillsTheAvailableIndicatorWidth() {
        val unit = navPillUnitWidth(
            maxWidth = 200.dp,
            itemCount = 1,
            unselectedWeight = 1f,
            selectedWeight = 1.65f,
            gap = 2.dp,
        )
        navPillIndicatorWidth(unit, itemCount = 1, selectedWeight = 1.65f) shouldBe 200.dp
        navPillIndicatorOffset(unit, 2.dp, 1f, selectedIndex = 0, itemCount = 1) shouldBe 0.dp
    }

    @Test
    fun lastSelectedIndicatorEndsAtThePillBoundary() {
        val count = 7
        val unit = 20.dp
        val gap = 2.dp
        val offset = navPillIndicatorOffset(unit, gap, 1f, selectedIndex = count - 1, itemCount = count)
        val width = navPillIndicatorWidth(unit, count, 1.65f)
        val contentWidth = unit * ((count - 1) + 1.65f) + gap * (count - 1)

        offset + width shouldBe contentWidth
    }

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
