package eu.kanade.presentation.theme

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.design.AppearanceBlurQuality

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
}
