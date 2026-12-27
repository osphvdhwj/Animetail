package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class CustomColorSchemeTest {

    @Test
    fun `different seeds generate distinct light and dark palettes`() {
        val purple = CustomCompatColorScheme(seed = 0xFF6750A4.toInt(), style = PaletteStyle.Fidelity)
        val teal = CustomCompatColorScheme(seed = 0xFF006874.toInt(), style = PaletteStyle.Fidelity)

        purple.lightScheme.primary shouldNotBe teal.lightScheme.primary
        purple.darkScheme.primary shouldNotBe teal.darkScheme.primary
        purple.lightScheme.secondary shouldNotBe teal.lightScheme.secondary
        purple.darkScheme.secondary shouldNotBe teal.darkScheme.secondary
    }

    @Test
    fun `palette style changes generated roles for the same seed`() {
        val fidelity = CustomCompatColorScheme(seed = 0xFF6750A4.toInt(), style = PaletteStyle.Fidelity)
        val vibrant = CustomCompatColorScheme(seed = 0xFF6750A4.toInt(), style = PaletteStyle.Vibrant)

        listOf(
            fidelity.lightScheme.primary != vibrant.lightScheme.primary,
            fidelity.lightScheme.secondary != vibrant.lightScheme.secondary,
            fidelity.lightScheme.tertiary != vibrant.lightScheme.tertiary,
        ).any { it } shouldBe true
        listOf(
            fidelity.darkScheme.primary != vibrant.darkScheme.primary,
            fidelity.darkScheme.secondary != vibrant.darkScheme.secondary,
            fidelity.darkScheme.tertiary != vibrant.darkScheme.tertiary,
        ).any { it } shouldBe true
    }

    @Test
    fun `generated light and dark palettes use different tonal roles`() {
        val scheme = CustomCompatColorScheme(seed = 0xFF6750A4.toInt(), style = PaletteStyle.TonalSpot)

        scheme.lightScheme.primary shouldNotBe scheme.darkScheme.primary
        scheme.lightScheme.background shouldNotBe scheme.darkScheme.background
        scheme.lightScheme.surface shouldNotBe scheme.darkScheme.surface
    }
}

class BaseColorSchemeTest {

    @Test
    fun `light mode ignores amoled and dark surface overrides`() {
        val scheme = TestBaseColorScheme()

        scheme.getColorScheme(isDark = false, isAmoled = false, overrideDarkSurfaceContainers = true) shouldBe scheme.lightScheme
        scheme.getColorScheme(isDark = false, isAmoled = true, overrideDarkSurfaceContainers = true) shouldBe scheme.lightScheme
        scheme.getColorScheme(isDark = false, isAmoled = true, overrideDarkSurfaceContainers = false) shouldBe scheme.lightScheme
    }

    @Test
    fun `standard dark mode applies the neutral surface hierarchy`() {
        val scheme = TestBaseColorScheme()

        val result = scheme.getColorScheme(isDark = true, isAmoled = false, overrideDarkSurfaceContainers = true)

        result.background shouldBe Color(0xFF171717)
        result.surface shouldBe Color(0xFF171717)
        result.surfaceVariant shouldBe Color(0xFF202020)
        result.surfaceContainerLowest shouldBe Color(0xFF121212)
        result.surfaceContainerLow shouldBe Color(0xFF181818)
        result.surfaceContainer shouldBe Color(0xFF202020)
        result.surfaceContainerHigh shouldBe Color(0xFF282828)
        result.surfaceContainerHighest shouldBe Color(0xFF303030)
        result.onSurface shouldBe scheme.darkScheme.onSurface
        result.primary shouldBe scheme.darkScheme.primary
    }

    @Test
    fun `amoled dark mode makes core surfaces black without changing palette accents`() {
        val scheme = TestBaseColorScheme()

        val result = scheme.getColorScheme(isDark = true, isAmoled = true, overrideDarkSurfaceContainers = true)

        result.background shouldBe Color.Black
        result.onBackground shouldBe Color.White
        result.surface shouldBe Color.Black
        result.onSurface shouldBe Color.White
        result.primary shouldBe scheme.darkScheme.primary
        result.secondary shouldBe scheme.darkScheme.secondary
        result.tertiary shouldBe scheme.darkScheme.tertiary
        result.surfaceContainerLowest shouldBe Color(0xFF121212)
        result.surfaceContainerHighest shouldBe Color(0xFF303030)
    }

    @Test
    fun `dark mode preserves the original scheme when neutral override is disabled`() {
        val scheme = TestBaseColorScheme()

        scheme.getColorScheme(isDark = true, isAmoled = false, overrideDarkSurfaceContainers = false) shouldBe scheme.darkScheme
    }

    @Test
    fun `amoled mode without neutral override changes only core black and white roles`() {
        val scheme = TestBaseColorScheme()

        val result = scheme.getColorScheme(isDark = true, isAmoled = true, overrideDarkSurfaceContainers = false)

        result.background shouldBe Color.Black
        result.onBackground shouldBe Color.White
        result.surface shouldBe Color.Black
        result.onSurface shouldBe Color.White
        result.primary shouldBe scheme.darkScheme.primary
        result.secondary shouldBe scheme.darkScheme.secondary
        result.surfaceVariant shouldBe scheme.darkScheme.surfaceVariant
        result.surfaceContainer shouldBe scheme.darkScheme.surfaceContainer
    }

    private class TestBaseColorScheme : BaseColorScheme() {
        override val lightScheme = lightColorScheme(
            primary = Color(0xFF123456),
            secondary = Color(0xFF234567),
            background = Color(0xFFF7F7F7),
            surface = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black,
        )
        override val darkScheme = darkColorScheme(
            primary = Color(0xFFABCDEF),
            secondary = Color(0xFFBCDEFA),
            tertiary = Color(0xFFCCAA88),
            background = Color(0xFF101010),
            surface = Color(0xFF202020),
            onBackground = Color(0xFFEFEFEF),
            onSurface = Color(0xFFDDDDDD),
            surfaceVariant = Color(0xFF303030),
        )
    }
}
