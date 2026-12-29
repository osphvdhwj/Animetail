package eu.kanade.presentation.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height of the tabs of the tab chrome around a page. Defaults to 0.dp when no overlay tabs are present. */
val LocalOverlayTabsHeight = compositionLocalOf { 0.dp }

/** Bottom spacing reserved below overlay tabs. */
val OverlayTabsBottomSpace = 12.dp
