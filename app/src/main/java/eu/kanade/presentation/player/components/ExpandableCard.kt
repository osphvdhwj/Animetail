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

package eu.kanade.presentation.player.components

import android.annotation.SuppressLint
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import eu.kanade.presentation.design.bouncyPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import tachiyomi.presentation.core.components.material.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.presentation.design.DS

@SuppressLint("UnrememberedMutableState")
@Composable
fun ExpandableCard(
    isExpanded: Boolean,
    title: @Composable (Boolean) -> Unit,
    onExpand: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
    shape: Shape = DS.radiusCard,
    border: BorderStroke? = null,
    elevation: CardElevation = CardDefaults.cardElevation(defaultElevation = DS.elevationNone),
    content: @Composable () -> Unit,
) {
    val rotationState by animateFloatAsState(
        targetValue = if (isExpanded) 0f else 180f,
        animationSpec = DS.Motion.pop(),
        label = "card_rotation",
    )
    val headerInteraction = remember { MutableInteractionSource() }
    Card(
        modifier = modifier.animateContentSize(animationSpec = DS.Motion.gentle()),
        colors = colors,
        shape = shape,
        border = border,
        elevation = elevation,
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .bouncyPress(interactionSource = headerInteraction)
                    .clickable(
                    interactionSource = headerInteraction,
                    indication = ripple(bounded = true),
                    onClick = { onExpand(!isExpanded) },
                )
                .padding(start = DS.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            title(isExpanded)
            Spacer(Modifier.weight(1f))
            AppIconButton(
                modifier = Modifier.rotate(rotationState),
                onClick = { onExpand(!isExpanded) },
            ) {
                Icon(Icons.Default.ArrowDropDown, null)
            }
        }
        Box(Modifier.animateContentSize(animationSpec = DS.Motion.gentle())) {
            if (isExpanded) content()
        }
    }
}

@Composable
@Preview
private fun PreviewExpandableCard() {
    var isExpanded by remember { mutableStateOf(true) }

    ExpandableCard(
        isExpanded,
        title = { Text("Hello World") },
        content = { Text("SPOjao;sjd") },
        onExpand = { isExpanded = it },
    )
}
