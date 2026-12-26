package eu.kanade.presentation.theme

import tachiyomi.presentation.core.design.AppearanceBlurQuality

internal fun effectiveAppearanceBlurIntensity(
    configuredIntensity: Int,
    quality: AppearanceBlurQuality,
    memoryClassMb: Int,
): Int = if (quality == AppearanceBlurQuality.AUTO && memoryClassMb < 192) {
    configuredIntensity.coerceAtMost(10)
} else {
    configuredIntensity
}
