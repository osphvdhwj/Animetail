package eu.kanade.presentation.theme

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.design.AppearanceBlurQuality
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.isAppearanceSurfaceCategoryEnabled
import tachiyomi.presentation.core.design.shouldApplyAppearanceBlur

class AppearanceBlurPolicyTest {

    @Test
    fun `auto quality caps blur on low memory devices`() {
        effectiveAppearanceBlurIntensity(24, AppearanceBlurQuality.AUTO, 191) shouldBe 10
    }

    @Test
    fun `auto quality does not cap at the memory threshold`() {
        effectiveAppearanceBlurIntensity(24, AppearanceBlurQuality.AUTO, 192) shouldBe 24
    }

    @Test
    fun `manual quality choices preserve configured blur intensity`() {
        effectiveAppearanceBlurIntensity(24, AppearanceBlurQuality.PERFORMANCE, 128) shouldBe 24
        effectiveAppearanceBlurIntensity(24, AppearanceBlurQuality.QUALITY, 128) shouldBe 24
    }

    @Test
    fun `auto quality preserves values already below the cap`() {
        effectiveAppearanceBlurIntensity(8, AppearanceBlurQuality.AUTO, 128) shouldBe 8
    }

    @Test
    fun `each surface category follows only its matching preference toggle`() {
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.NAVIGATION,
            navigationEnabled = true,
            topBarEnabled = false,
            cardsEnabled = false,
            controlsEnabled = false,
        ) shouldBe true
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.NAVIGATION,
            navigationEnabled = false,
            topBarEnabled = true,
            cardsEnabled = true,
            controlsEnabled = true,
        ) shouldBe false

        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.TOP_BAR,
            navigationEnabled = false,
            topBarEnabled = true,
            cardsEnabled = false,
            controlsEnabled = false,
        ) shouldBe true
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.CARD,
            navigationEnabled = false,
            topBarEnabled = false,
            cardsEnabled = true,
            controlsEnabled = false,
        ) shouldBe true
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.CONTROL,
            navigationEnabled = false,
            topBarEnabled = false,
            cardsEnabled = false,
            controlsEnabled = true,
        ) shouldBe true

        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.TOP_BAR,
            navigationEnabled = true,
            topBarEnabled = false,
            cardsEnabled = true,
            controlsEnabled = true,
        ) shouldBe false
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.CARD,
            navigationEnabled = true,
            topBarEnabled = true,
            cardsEnabled = false,
            controlsEnabled = true,
        ) shouldBe false
        isAppearanceSurfaceCategoryEnabled(
            AppearanceSurfaceCategory.CONTROL,
            navigationEnabled = true,
            topBarEnabled = true,
            cardsEnabled = true,
            controlsEnabled = false,
        ) shouldBe false
    }

    @Test
    fun `haze effect requires frosted style enabled category positive intensity and source`() {
        shouldApplyAppearanceBlur(AppearanceStyle.FROSTED_GLASS, true, 16, true) shouldBe true
        shouldApplyAppearanceBlur(AppearanceStyle.STANDARD, true, 16, true) shouldBe false
        shouldApplyAppearanceBlur(AppearanceStyle.FROSTED_GLASS, false, 16, true) shouldBe false
        shouldApplyAppearanceBlur(AppearanceStyle.FROSTED_GLASS, true, 0, true) shouldBe false
        shouldApplyAppearanceBlur(AppearanceStyle.FROSTED_GLASS, true, 16, false) shouldBe false
    }

}
