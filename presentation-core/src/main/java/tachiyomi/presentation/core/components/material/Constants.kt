package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.design.DS

val topSmallPaddingValues = PaddingValues(top = MaterialTheme.padding.small)

const val DISABLED_ALPHA = tachiyomi.presentation.core.design.DS.Opacity.disabled
const val SECONDARY_ALPHA = tachiyomi.presentation.core.design.DS.Opacity.secondary

class Padding {

    val extraLarge = DS.Spacing.xxxl

    val large = DS.Spacing.xxl

    val medium = DS.Spacing.lg

    val mediumSmall = DS.Spacing.md

    val small = DS.Spacing.sm

    val extraSmall = DS.Spacing.xs
}

val MaterialTheme.padding: Padding
    get() = Padding()
