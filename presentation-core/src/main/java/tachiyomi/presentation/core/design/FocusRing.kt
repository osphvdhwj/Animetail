package tachiyomi.presentation.core.design

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.design.DS

fun Modifier.focusRing(
    color: Color? = null,
    width: androidx.compose.ui.unit.Dp = DS.strokeMedium,
): Modifier = composed {
    val resolvedColor = color ?: DS.Surface.activeOutline()
    var isFocused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { isFocused = it.isFocused }
        .focusable()
        .then(
            if (isFocused) Modifier.border(width, resolvedColor, DS.radiusSmall) else Modifier,
        )
}