/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.controls.components.panels.AudioDelayPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.SubtitleDelayPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.SubtitleSettingsPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.VideoFiltersPanel
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import `is`.xyz.mpv.MPV
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun PlayerPanels(
    mpv: MPV,
    panelShown: Panels,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val reduceMotion by playerPreferences.reduceMotion().collectAsState()

    if (panelShown != Panels.None) {
        BackHandler(onBack = onDismissRequest)
    }

    AnimatedContent(
        targetState = panelShown,
        label = "panels",
        contentAlignment = Alignment.CenterEnd,
        contentKey = { it.name },
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(DS.Motion.fast()) togetherWith fadeOut(DS.Motion.fast())
            } else {
                fadeIn(DS.Motion.fast()) + slideInHorizontally(DS.Motion.emphasized()) { it / 3 } togetherWith
                    fadeOut(DS.Motion.fast()) + slideOutHorizontally(DS.Motion.emphasized()) { it / 2 }
            }
        },
        modifier = modifier,
    ) { currentPanel ->
        when (currentPanel) {
            Panels.None -> {
                Box(Modifier.fillMaxHeight())
            }

            Panels.SubtitleSettings -> {
                SubtitleSettingsPanel(mpv, onDismissRequest)
            }

            Panels.SubtitleDelay -> {
                SubtitleDelayPanel(mpv, onDismissRequest)
            }

            Panels.AudioDelay -> {
                AudioDelayPanel(mpv, onDismissRequest)
            }

            Panels.VideoFilters -> {
                VideoFiltersPanel(mpv, onDismissRequest)
            }
        }
    }
}

val CARDS_MAX_WIDTH = DS.Size.playerPanelMaxWidth
val panelCardsColors: @Composable () -> CardColors = {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val opacity by playerPreferences.panelOpacity().collectAsState()
    val alpha = (opacity / 100f).coerceIn(0.35f, 0.92f)

    val colors = CardDefaults.cardColors()
    colors.copy(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha),
        disabledContainerColor = MaterialTheme.colorScheme.surfaceDim.copy(alpha),
    )
}

@Composable
fun Modifier.playerPanelGlass(): Modifier {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val opacity by playerPreferences.panelOpacity().collectAsState()
    val alpha = (opacity / 100f).coerceIn(0.45f, 0.92f)
    return appearanceSurface(
        shape = DS.radiusBento,
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha),
        borderWidth = DS.strokeHairline,
        shadowElevation = DS.elevationSubtle,
        category = AppearanceSurfaceCategory.CONTROL,
    )
}
