package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp

val topSmallPaddingValues = PaddingValues(top = MaterialTheme.padding.small)

const val DISABLED_ALPHA = tachiyomi.presentation.core.design.DS.Opacity.disabled
const val SECONDARY_ALPHA = tachiyomi.presentation.core.design.DS.Opacity.secondary

class Padding {

    val extraLarge = 32.dp

    val large = 24.dp

    val medium = 16.dp

    val mediumSmall = 12.dp

    val small = 8.dp

    val extraSmall = 4.dp
}

val MaterialTheme.padding: Padding
    get() = Padding()
