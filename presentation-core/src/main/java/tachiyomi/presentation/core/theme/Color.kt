package tachiyomi.presentation.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import tachiyomi.presentation.core.design.DS

val ColorScheme.active: Color
    @Composable
    get() {
        return if (isSystemInDarkTheme()) DS.SemanticColor.activeDark else DS.SemanticColor.activeLight
    }
